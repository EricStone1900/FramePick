package com.song.framepick.feature.home

import com.song.framepick.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal data class TimelineState(
    val query: Query = Query.Latest, val ids: List<String> = emptyList(), val next: Int? = 0,
    val loading: Boolean = false, val error: Failure? = null, val retryFirstPage: Boolean = false
)

// Confined to the page's main dispatcher. A new query supersedes even non-cooperative loads.
internal class Timeline(
    private val scope: CoroutineScope, private val sessions: SessionRepository,
    private val photos: PhotoRepository, private val session: Session
) {
    private val mutable = MutableStateFlow(TimelineState())
    val state = mutable.asStateFlow()
    private var ticket = 0L
    private var job: Job? = null

    fun load(query: Query = state.value.query, refresh: Boolean = false) {
        val old = state.value
        val changed = old.query != query
        if (!changed && old.loading && !refresh) return
        val base = if (changed) TimelineState(query) else old
        val offset = if (refresh) 0 else base.next ?: return
        val revision = sessions.library.value?.takeIf { it.session == session }?.revision ?: return
        val request = ++ticket
        job?.cancel()
        mutable.value = base.copy(loading = true, error = null)
        job = scope.launch {
            try {
                val page = photos.page(session, query, offset)
                val now = sessions.library.value
                if (request != ticket || now?.session != session || now.revision != revision) return@launch
                val ids = if (offset == 0) page.ids else base.ids + page.ids
                mutable.value = TimelineState(query, ids.distinct(), page.next)
            } catch (e: Problem) {
                if (request == ticket && sessions.library.value?.session == session) {
                    mutable.value = base.copy(loading = false, error = e.kind, retryFirstPage = offset == 0)
                }
            } finally {
                if (request == ticket) mutable.update { it.copy(loading = false) }
            }
        }
    }
}
