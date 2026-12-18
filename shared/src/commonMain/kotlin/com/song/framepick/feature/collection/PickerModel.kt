package com.song.framepick.feature.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.random.Random

internal data class Draft(val name: String, val description: String, val private: Boolean)

internal data class PickerState(
    val ids: List<String> = emptyList(),
    val next: Int? = 0,
    val loading: Boolean = false,
    val failedOffset: Int? = null,
    val writing: String? = null,
    val error: Failure? = null,
    val created: String? = null
)

internal class PickerModel(
    private val repo: CollectionRepository, private val session: Session,
    private val photo: String, scope: CoroutineScope? = null
) : ViewModel() {
    private val jobs = scope ?: viewModelScope
    private val mutable = MutableStateFlow(PickerState())
    val state = mutable.asStateFlow()
    private var pending: Pair<Draft, String>? = null

    fun load(refresh: Boolean = false) {
        val old = state.value
        if (old.loading || old.writing != null) return
        val offset = if (refresh) 0 else old.failedOffset ?: old.next ?: return
        mutable.value = old.copy(loading = true, failedOffset = null, error = null)
        jobs.launch {
            try {
                val page = repo.list(session, Catalog.Mine, offset)
                val ids = if (offset == 0) page.ids else old.ids + page.ids
                mutable.update { it.copy(ids = ids.distinct(), next = page.next) }
            } catch (_: Problem) {
                mutable.update { it.copy(failedOffset = offset) }
            } finally {
                mutable.update { it.copy(loading = false) }
            }
        }
    }

    fun clearFeedback() {
        mutable.update { it.copy(created = null, error = null) }
    }

    private fun write(row: String, action: suspend () -> String?) {
        val old = state.value
        if (old.loading || old.writing != null) return
        mutable.value = old.copy(writing = row, error = null)
        jobs.launch {
            try {
                val created = action()
                if (created != null) {
                    mutable.update { it.copy(created = created, ids = listOf(created) + (it.ids - created)) }
                }
            } catch (e: Problem) {
                mutable.update { it.copy(error = e.kind) }
            } finally {
                mutable.update { it.copy(writing = null) }
            }
        }
    }

    fun member(album: String, target: Boolean) = write(album) {
        try {
            repo.member(session, album, photo, target)
        } catch (e: Problem) {
            if (e.kind != Failure.UNKNOWN_WRITE || (photo in repo.get(session, album).ids) != target) throw e
        }
        null
    }

    fun create(input: Draft) {
        val draft = input.copy(name = input.name.trim(), description = input.description.trim())
        if (draft.name.isEmpty()) return
        write("") {
            // A retry after a lost acknowledgement must use the same operation key.
            val key = pending?.takeIf { it.first == draft }?.second ?: Random.nextLong().toString()
            pending = draft to key
            val id = try {
                repo.create(session, key, draft.name, draft.description, draft.private)
            } catch (e: Problem) {
                if (e.kind != Failure.UNKNOWN_WRITE) throw e
                repo.createdBy(session, key) ?: throw e
            }
            pending = null
            id
        }
    }
}
