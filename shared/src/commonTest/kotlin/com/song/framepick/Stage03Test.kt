package com.song.framepick

import com.song.framepick.app.*
import com.song.framepick.core.network.Clients
import com.song.framepick.data.mock.*
import com.song.framepick.domain.*
import com.song.framepick.feature.home.Timeline
import io.ktor.client.engine.mock.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Stage03Test {
    private val disk = TestDisk()
    private fun TestScope.store() = MockStore(disk, io = StandardTestDispatcher(testScheduler))

    @Test
    fun pagesMergeStopRetryAndRefresh() = runTest {
        val repo = store()
        val user = repo.authorize("A")
        var calls = 0
        val proxy = object : PhotoRepository by repo {
            override suspend fun page(session: Session, query: Query, offset: Int): Page {
                calls++
                return repo.page(session, query, offset)
            }
        }
        val feed = Timeline(this, repo, proxy, user)
        feed.load()
        feed.load()
        advanceUntilIdle()
        assertEquals(1, calls)
        assertEquals(20, feed.state.value.ids.size)
        repo.fault.value = Fault(failure = Failure.OFFLINE)
        feed.load()
        advanceUntilIdle()
        assertEquals(20, feed.state.value.next)
        assertEquals(Failure.OFFLINE, feed.state.value.error)
        repo.fault.value = Fault()
        feed.load()
        advanceUntilIdle()
        assertEquals(40, feed.state.value.ids.size)
        feed.load()
        advanceUntilIdle()
        assertEquals(41, feed.state.value.ids.distinct().size)
        assertNull(feed.state.value.next)
        feed.load()
        advanceUntilIdle()
        assertEquals(4, calls)
        feed.load(refresh = true)
        advanceUntilIdle()
        assertEquals(20, feed.state.value.ids.size)
    }

    @Test
    fun oldQueryAndPriorRevisionCannotPublish() = runTest {
        val repo = store()
        val s = repo.authorize("A")
        val feed = Timeline(this, repo, repo, s)
        repo.fault.value = Fault(delayMs = 100)
        feed.load(Query.Popular)
        runCurrent()
        repo.fault.value = Fault()
        feed.load(Query.Search("zzzz"))
        advanceUntilIdle()
        assertEquals(Query.Search("zzzz"), feed.state.value.query)
        assertTrue(feed.state.value.ids.isEmpty())
        repo.fault.value = Fault(delayMs = 100)
        feed.load(Query.Liked)
        runCurrent()
        repo.fault.value = Fault()
        repo.like(s, "P", true)
        advanceUntilIdle()
        assertTrue(feed.state.value.ids.isEmpty())
        assertFalse(feed.state.value.loading)
    }

    @Test
    fun accountIsolationAndReload() = runTest {
        val repo = store()
        val a = repo.authorize("A")
        assertEquals(7, repo.stats(a, "P").likes)
        repo.like(a, "P", true)
        repo.like(a, "P", true)
        assertEquals(8, repo.stats(a, "P").likes)
        repo.member(a, "C2", "P", true)
        repo.member(a, "C1", "P", false)
        val b = repo.authorize("B")
        assertEquals(0, repo.profile(b).works)
        assertTrue(repo.list(b, Catalog.Mine).ids.isEmpty())
        assertTrue(repo.page(b, Query.Liked, 0).ids.isEmpty())
        assertFailsWith<Problem> { repo.get(b, "C2") }
        assertFailsWith<Problem> { repo.member(b, "C1", "P", true) }
        assertFailsWith<CancellationException> { repo.like(a, "P", false) }
        repo.authorize("A")
        val next = store()
        val restored = assertNotNull(next.restore())
        assertEquals(listOf("P"), next.get(restored, "C2").ids)
        assertFalse("P" in next.get(restored, "C1").ids)
        assertTrue("P" in next.library.value!!.likes)
        next.reset()
        assertNull(store().restore())
        assertEquals(7, next.stats(next.authorize("A"), "P").likes)
    }

    @Test
    fun timeoutReadbackAndFailedDisk() = runTest {
        val repo = store()
        val s = repo.authorize("A")
        repo.fault.value = Fault(timeoutAfterCommit = true)
        assertEquals(Failure.UNKNOWN_WRITE, assertFailsWith<Problem> {
            repo.create(s, "request", " Lake ", "description", true)
        }.kind)
        val next = store()
        val user = next.restore()!!
        val id = next.list(user, Catalog.Mine).ids.first()
        assertEquals("Lake", next.get(user, id).name)
        assertEquals(id, next.create(user, "request", "Lake", "description", true))
        assertEquals(3, next.profile(user).collections)
        disk.fail = true
        assertEquals(Failure.STORAGE, assertFailsWith<Problem> { next.like(user, "P", true) }.kind)
        assertEquals(7, next.stats(user, "P").likes)
    }

    @Test
    fun fixtureBoundariesAndFaults() = runTest {
        val repo = store()
        val a = repo.authorize("A")
        fun photos() = repo.library.value!!.photos
        assertEquals(41, photos().size)
        assertEquals(3840, photos()["P1"]!!.width)
        assertNull(photos()["P3"]!!.height)
        assertNotEquals("P", repo.page(a, Query.Latest, 0).ids.first())
        assertEquals(41, repo.page(a, Query.Search("photo"), 0).total)
        assertEquals(20, repo.page(a, Query.Wallpaper, 20).ids.size)
        assertEquals(1, repo.page(a, Query.Album("public0"), 20).ids.size)
        assertEquals(10, repo.list(a, Catalog.Search("celebration")).ids.size)
        assertEquals(3, repo.list(a, Catalog.Search("colors")).ids.size)
        repo.fault.value = Fault(empty = true)
        assertNull(repo.page(a, Query.Popular, 0).next)
        repo.fault.value = Fault(cancel = true)
        assertFailsWith<CancellationException> { repo.authorize("B") }
        for (fault in listOf(Failure.DENIED, Failure.LIMITED, Failure.EXPIRED)) {
            repo.fault.value = Fault(failure = fault)
            assertEquals(fault, assertFailsWith<Problem> { repo.profile(a) }.kind)
        }
        assertNull(store().restore())
    }

    @Test
    fun switchingWhileWritingDiscardsOldCommand() = runTest {
        val repo = store()
        val a = repo.authorize("A")
        repo.fault.value = Fault(delayMs = 500)
        val pending = async { repo.member(a, "C2", "P", true) }
        runCurrent()
        repo.fault.value = Fault()
        repo.authorize("B")
        advanceUntilIdle()
        assertTrue(pending.isCancelled)
        val again = repo.authorize("A")
        assertTrue(repo.get(again, "C2").ids.isEmpty())
        repo.logout()
        assertNull(store().restore())
    }

    @Test
    fun resettingOneSpaceDoesNotAffectAnother() = runTest {
        val repo = store()
        val a = repo.authorize("A")
        repo.like(a, "P", true)
        MockStore(TestDisk(), io = StandardTestDispatcher(testScheduler)).reset()
        assertEquals(8, repo.stats(a, "P").likes)
        assertTrue(repo.page(a, Query.Search("耳机"), 0).ids.isNotEmpty())
        assertTrue(repo.page(a, Query.Search("tablet"), 0).ids.isNotEmpty())
    }

    @Test
    fun liveNeverResolvesMock() {
        val live = services(Mode.Live)
        assertNull(live.koin.getOrNull<SessionRepository>())
        assertNull(live.koin.getOrNull<MockStore>())
        live.close()
        val graph = services(Mode.Demo(disk))
        val store = graph.koin.get<MockStore>()
        assertSame<SessionRepository>(store, graph.koin.get<SessionRepository>())
        assertSame<PhotoRepository>(store, graph.koin.get<PhotoRepository>())
        assertSame<CollectionRepository>(store, graph.koin.get<CollectionRepository>())
        assertSame<ProfileRepository>(store, graph.koin.get<ProfileRepository>())
        graph.close()
    }

    @Test
    fun responseDoesNotLeakSecrets() = runTest {
        val engine = MockEngine { respond("secret", HttpStatusCode.TooManyRequests, headersOf("Retry-After", "21")) }
        val clients = Clients(engine)
        try {
            val problem = assertFailsWith<Problem> {
                clients.api.get("https://example.invalid/?key=secret") { bearerAuth("secret") }
            }
            assertEquals(Failure.LIMITED, problem.kind)
            assertEquals(21L, problem.retrySeconds)
            assertFalse("secret" in problem.toString())
        } finally {
            clients.close()
            engine.close()
        }
    }
}
