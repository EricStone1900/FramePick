package com.song.framepick.feature.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.domain.*
import com.song.framepick.domain.Collection
import com.song.framepick.feature.home.Timeline
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.random.Random

internal data class Shelf(
    val rows: List<Collection> = emptyList(), val next: Int? = 0,
    val loading: Boolean = false, val failure: Failure? = null, val retryFirst: Boolean = false
)

internal class DiscoveryModel(
    private val session: Session, private val sessions: SessionRepository,
    photos: PhotoRepository, private val albums: CollectionRepository,
    private val random: Random = Random.Default, scope: CoroutineScope? = null
) : ViewModel() {
    private val jobs = scope ?: viewModelScope
    val shop = ShopCatalog(random)
    val wallpapers = Timeline(jobs, sessions, photos, session)
    val groups = listOf(Catalog.Search("celebration"), Catalog.Search("colors"))
    private val shelves = (groups + Catalog.Public).associateWith { MutableStateFlow(Shelf()) }

    fun shelf(key: Catalog): StateFlow<Shelf> = shelves.getValue(key)

    fun load(key: Catalog, refresh: Boolean = false) {
        val flow = shelves.getValue(key)
        val old = flow.value
        if (old.loading || sessions.library.value?.session != session) return
        val offset = if (refresh) 0 else old.next ?: return
        flow.value = old.copy(loading = true, failure = null)
        jobs.launch {
            try {
                val page = albums.list(session, key, offset)
                val ids = if (key is Catalog.Search) page.ids.distinct().shuffled(random).take(5) else page.ids
                val rows = ids.map { albums.get(session, it) }.filterNot { it.private }
                if (sessions.library.value?.session != session) return@launch
                val combined = if (offset == 0) rows else old.rows + rows
                flow.value = Shelf(combined.distinctBy { it.id }, if (key is Catalog.Search) null else page.next)
            } catch (e: Problem) {
                if (sessions.library.value?.session == session) {
                    flow.value = old.copy(failure = e.kind, retryFirst = offset == 0)
                }
            } finally {
                flow.update { it.copy(loading = false) }
            }
        }
    }
}
