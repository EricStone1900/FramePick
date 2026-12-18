package com.song.framepick.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal enum class Section { WORKS, ALBUMS, LIKED }

internal data class SectionState(
    val ids: List<String> = emptyList(), val next: Int? = 0,
    val loading: Boolean = false, val error: Failure? = null, val retryFirst: Boolean = false
)

internal class ProfileModel(
    private val session: Session, private val sessions: SessionRepository,
    private val photos: PhotoRepository, private val albums: CollectionRepository,
    scope: CoroutineScope? = null
) : ViewModel() {
    private val jobs = scope ?: viewModelScope
    private val pages = Section.entries.associateWith { MutableStateFlow(SectionState()) }

    fun state(section: Section): StateFlow<SectionState> = pages.getValue(section)

    init {
        var previous = sessions.library.value
        jobs.launch {
            sessions.library.collect { data ->
                if (data?.session != session) return@collect
                val before = previous
                previous = data
                for (section in listOf(Section.ALBUMS, Section.LIKED)) {
                    if (section == Section.LIKED && before?.likes?.toList() == data.likes.toList()) continue
                    if (section == Section.ALBUMS && before?.albums == data.albums) continue
                    val flow = pages.getValue(section)
                    val old = flow.value
                    if (old.next != 0 && !old.loading) {
                        flow.value = window(data, section, old.next ?: old.ids.size)
                    }
                }
            }
        }
    }

    // Keep the opened pages when a detail screen changes membership or ordering.
    private fun window(data: Library, section: Section, size: Int): SectionState {
        val limit = maxOf(20, (size + 19) / 20 * 20)
        val ids = when (section) {
            Section.ALBUMS -> data.albums.map { it.id }
            Section.LIKED -> data.likes.toList()
            Section.WORKS -> error("Works are read from the author query")
        }
        return SectionState(ids.take(limit), limit.takeIf { it < ids.size })
    }

    fun enter(section: Section) {
        val current = state(section).value
        if (current.next == 0 && current.error == null) load(section)
    }

    fun load(section: Section, refresh: Boolean = false) {
        val flow = pages.getValue(section)
        val old = flow.value
        if (old.loading) return
        val offset = if (refresh) 0 else old.next ?: return
        val start = sessions.library.value?.takeIf { it.session == session } ?: return
        flow.value = old.copy(loading = true, error = null)
        jobs.launch {
            try {
                val page = when (section) {
                    Section.WORKS -> photos.page(session, Query.Author(session.user.id), offset)
                    Section.LIKED -> photos.page(session, Query.Liked, offset)
                    Section.ALBUMS -> albums.list(session, Catalog.Mine, offset)
                }
                val now = sessions.library.value?.takeIf { it.session == session } ?: return@launch
                flow.value = if (section != Section.WORKS && now.revision != start.revision) {
                    window(now, section, offset + 20)
                } else {
                    val ids = if (offset == 0) page.ids else old.ids + page.ids
                    SectionState(ids.distinct(), page.next)
                }
            } catch (e: Problem) {
                if (sessions.library.value?.session == session) {
                    flow.value = old.copy(error = e.kind, retryFirst = offset == 0)
                }
            } finally {
                flow.update { it.copy(loading = false) }
            }
        }
    }
}
