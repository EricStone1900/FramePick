package com.song.framepick.data.mock

import com.song.framepick.core.platform.SnapshotStore
import com.song.framepick.domain.*
import com.song.framepick.domain.Collection
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

internal data class Fault(
    val delayMs: Long = 0, val failure: Failure? = null, val empty: Boolean = false,
    val timeoutAfterCommit: Boolean = false, val cancel: Boolean = false
)

internal class MockStore(
    private val disk: SnapshotStore,
    private val seed: Seed = Seed(),
    private val io: CoroutineDispatcher = Dispatchers.Default
) : SessionRepository, PhotoRepository, CollectionRepository, ProfileRepository {
    private val lock = Mutex()
    private val state = MutableStateFlow<Library?>(null)
    override val library = state.asStateFlow()
    private var snapshot: Snapshot? = null
    private var generation = 0L
    private var revision = 0L
    val fault = MutableStateFlow(Fault())
    private val pendingFailure = MutableStateFlow<Session?>(null)

    fun failNextAppend(session: Session) {
        pendingFailure.value = session
    }

    private suspend fun <T> storage(block: () -> T): T = withContext(io) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw Problem(Failure.STORAGE)
        }
    }

    private suspend fun load(): Snapshot = snapshot ?: storage {
        disk.read()?.let { Json.decodeFromString<Snapshot>(it) }
            ?.also { require(it.version == 1 && it.accounts.keys == setOf("A", "B") &&
                (it.active == null || it.active in it.accounts)) } ?: seed.initial()
    }.also { snapshot = it }

    private fun publish(data: Snapshot, session: Session?) {
        if (state.value?.session != session) pendingFailure.value = null
        snapshot = data
        state.value = session?.let {
            val owner = it.user.id
            val account = data.accounts.getValue(owner)
            val photos = seed.photos.associate { photo ->
                val count = data.accounts.values.count { photo.id in it.likes }
                photo.id to photo.copy(stats = photo.stats.copy(likes = photo.stats.likes + count))
            }
            val albums = account.albums.map { a ->
                Collection(a.id, owner, a.name, a.description, a.private, a.ids)
            }
            Library(it, photos, albums, account.likes, ++revision)
        }
    }

    // Once replacement begins, publish the same revision even if the caller leaves.
    private suspend fun commit(data: Snapshot, session: Session?) = withContext(NonCancellable) {
        storage { disk.replace(Json.encodeToString(data)) }
        publish(data, session)
    }

    private fun session(id: String) = Session(User(id, "Demo $id"), ++generation)

    override suspend fun restore(): Session? = lock.withLock {
        val data = load()
        state.value?.session ?: data.active?.let { session(it).also { s -> publish(data, s) } }
    }

    private suspend fun checkFault(f: Fault) {
        if (f.cancel) throw CancellationException()
        f.failure?.let {
            if (it == Failure.EXPIRED) {
                generation++
                commit(load().copy(active = null), null)
            }
            throw Problem(it, if (it == Failure.LIMITED) 60 else null)
        }
    }

    override suspend fun authorize(callback: String): Session {
        val f = fault.value
        val before = lock.withLock { generation }
        delay(f.delayMs)
        return lock.withLock {
            if (generation != before) throw CancellationException()
            checkFault(f)
            val data = load()
            if (callback !in data.accounts) throw Problem(Failure.DENIED)
            session(callback).also { commit(data.copy(active = callback), it) }
        }
    }

    override suspend fun logout() = lock.withLock {
        generation++
        commit(load().copy(active = null), null)
    }

    suspend fun reset() = lock.withLock {
        generation++
        commit(seed.initial(), null)
        fault.value = Fault()
    }

    private fun current(s: Session) = state.value?.takeIf { it.session == s }
        ?: throw CancellationException("Session ended")

    private suspend fun <T> request(s: Session, action: suspend (Library, Fault) -> T): T {
        val f = fault.value
        delay(f.delayMs)
        return lock.withLock {
            val view = current(s)
            checkFault(f)
            action(view, f)
        }
    }

    private fun visible(view: Library): List<Collection> {
        val others = snapshot!!.accounts.filterKeys { it != view.session.user.id }.flatMap { (id, a) ->
            a.albums.filterNot { it.private }.map { Collection(it.id, id, it.name, it.description, false, it.ids) }
        }
        return seed.public + view.albums + others
    }

    private fun find(view: Library, id: String) = visible(view).find { it.id == id }
        ?: throw Problem(Failure.MISSING)

    private fun slice(ids: List<String>, offset: Int, empty: Boolean, limit: Int = 20): Page {
        require(offset >= 0)
        if (empty) return Page(emptyList(), null, 0)
        val items = ids.drop(offset).take(limit)
        return Page(items, (offset + items.size).takeIf { it < ids.size }, ids.size)
    }

    override suspend fun page(session: Session, query: Query, offset: Int) = request(session) { view, f ->
        if (offset > 0 && pendingFailure.compareAndSet(session, null)) throw Problem(Failure.OFFLINE)
        val ids = when (query) {
            Query.Popular -> seed.popular
            Query.Latest -> seed.latest
            Query.Wallpaper -> seed.popular.take(40)
            Query.Liked -> view.likes.toList()
            is Query.Album -> find(view, query.id).ids
            is Query.Author -> seed.photos.filter { it.author == query.id }.map { it.id }
            is Query.Topic -> seed.photos.filter { it.topic == query.slug }.map { it.id }
            is Query.Search -> seed.search(query.term)
        }
        slice(ids, offset, f.empty)
    }

    override suspend fun stats(session: Session, id: String) = request(session) { view, _ ->
        view.photos[id]?.stats ?: throw Problem(Failure.MISSING)
    }

    override suspend fun list(session: Session, catalog: Catalog, offset: Int) = request(session) { view, f ->
        val items = when (catalog) {
            Catalog.Mine -> view.albums
            Catalog.Public -> visible(view).filterNot { it.private }
            is Catalog.Search -> seed.public.filter { it.name.contains(catalog.term, true) }
        }
        slice(items.map { it.id }, offset, f.empty, if (catalog is Catalog.Search) 10 else 20)
    }

    override suspend fun get(session: Session, id: String) = request(session) { view, _ -> find(view, id) }

    override suspend fun profile(session: Session) = request(session) { view, _ ->
        val works = view.photos.values.filter { it.author == session.user.id }
        Profile(session.user, works.size, view.albums.size, view.likes.size, works.sumOf { it.stats.likes })
    }

    private suspend fun edit(s: Session, transform: (Account) -> Account) = request(s) { _, f ->
        val id = s.user.id
        val data = load()
        val old = data.accounts.getValue(id)
        val next = transform(old)
        if (old != next) {
            commit(data.copy(accounts = data.accounts + (id to next)), s)
            if (f.timeoutAfterCommit) throw Problem(Failure.UNKNOWN_WRITE)
        }
    }

    override suspend fun like(session: Session, id: String, target: Boolean) = edit(session) {
        if (id !in seed.popular) throw Problem(Failure.MISSING)
        if (target == (id in it.likes)) it else it.copy(likes = if (target) setOf(id) + it.likes else it.likes - id)
    }

    override suspend fun member(session: Session, album: String, photo: String, target: Boolean) = edit(session) {
        if (photo !in seed.popular) throw Problem(Failure.MISSING)
        if (it.albums.none { a -> a.id == album }) throw Problem(Failure.DENIED)
        it.copy(albums = it.albums.map { a ->
            if (a.id != album || target == (photo in a.ids)) a
            else a.copy(ids = if (target) listOf(photo) + a.ids else a.ids - photo)
        })
    }

    override suspend fun createdBy(session: Session, key: String) = request(session) { _, _ ->
        load().accounts.getValue(session.user.id).albums.firstOrNull { it.request == key }?.id
    }

    override suspend fun create(session: Session, key: String, name: String, description: String, private: Boolean): String {
        if (name.isBlank() || key.isBlank()) throw Problem(Failure.INVALID)
        var result = ""
        edit(session) {
            val existing = it.albums.find { a -> a.request == key }
            result = existing?.id ?: "${session.user.id}-${it.albums.size + 1}"
            val record = Record(result, name.trim(), description, private, request = key)
            if (existing == null) it.copy(albums = listOf(record) + it.albums)
            else if (existing.copy(ids = emptyList()) == record) it
            else throw Problem(Failure.INVALID)
        }
        return result
    }
}
