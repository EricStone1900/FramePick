package com.song.framepick.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.domain.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

internal class HomeModel(
    private val sessions: SessionRepository,
    private val photos: PhotoRepository,
    private val collections: CollectionRepository
) : ViewModel() {
    val library = sessions.library
    private val _timeline = MutableStateFlow<Timeline?>(null)
    private val _failure = MutableStateFlow<Failure?>(null)
    private val _busy = MutableStateFlow(false)

    val failure = _failure.asStateFlow()
    val timeline = _timeline.asStateFlow()
    val busy = _busy.asStateFlow()

    fun dismissError() {
        _failure.value = null
    }

    init {
        start()
    }

    fun start() {
        _failure.value = null
        viewModelScope.launch {
            try {
                val session = sessions.restore() ?: sessions.authorize("A")
                _timeline.value = Timeline(viewModelScope, sessions, photos, session).also { it.load() }
            } catch (e: Problem) {
                _failure.value = e.kind
            }
        }
    }

    // Use the confirmed snapshot to reconcile a lost acknowledgement.
    private suspend fun confirm(action: suspend () -> Unit, confirmed: () -> Boolean) {
        try {
            action()
        } catch (error: Problem) {
            if (error.kind != Failure.UNKNOWN_WRITE || !confirmed()) throw error
        }
    }

    private fun write(done: () -> Unit, action: suspend (Session) -> Unit) {
        val session = library.value?.session ?: return
        if (!_busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                action(session)
                if (library.value?.session == session) done()
            } catch (e: Problem) {
                _failure.value = e.kind
            } finally {
                _busy.value = false
            }
        }
    }

    fun create(name: String, private: Boolean, done: () -> Unit) = write(done) {
        val key = Random.nextLong().toString()
        val user = it
        confirm({ collections.create(user, key, name, "", private) }) {
            library.value?.session == user && library.value?.confirmedRequest == key
        }
    }

    fun member(album: String, photo: String, selected: Boolean, done: () -> Unit) = write(done) {
        val user = it
        confirm({ collections.member(user, album, photo, selected) }) {
            library.value?.takeIf { it.session == user }?.albums?.find { it.id == album }
                ?.ids?.contains(photo) == selected
        }
    }
}
