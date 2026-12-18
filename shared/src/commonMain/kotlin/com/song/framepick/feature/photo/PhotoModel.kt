package com.song.framepick.feature.photo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.core.platform.*
import com.song.framepick.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal class PhotoModel(
    private val photos: PhotoRepository, private val sessions: SessionRepository,
    private val session: Session, private val id: String, scope: CoroutineScope? = null
) : ViewModel() {
    private val jobs = scope ?: viewModelScope
    private val pending = MutableStateFlow(false)
    val liking = pending.asStateFlow()
    private val writing = MutableStateFlow(false)
    val saving = writing.asStateFlow()

    fun like(target: Boolean, failed: () -> Unit) {
        if (!pending.compareAndSet(false, true)) return
        jobs.launch {
            try {
                photos.like(session, id, target)
            } catch (error: Problem) {
                val confirmed = sessions.library.value?.takeIf { it.session == session }
                    ?.likes?.contains(id) == target
                if (error.kind != Failure.UNKNOWN_WRITE || !confirmed) failed()
            } finally {
                pending.value = false
            }
        }
    }

    suspend fun stats(): Stats? = try {
        photos.stats(session, id)
    } catch (_: Problem) {
        null
    }

    fun save(actions: MediaLibrary, bytes: ByteArray, name: String, done: (SaveResult) -> Unit) {
        if (bytes.isNotEmpty()) saveOriginal(actions, name, { bytes }, done)
    }

    fun saveOriginal(actions: MediaLibrary, name: String, read: suspend () -> ByteArray, done: (SaveResult) -> Unit) {
        if (!writing.compareAndSet(false, true)) return
        jobs.launch {
            try {
                val bytes = read()
                if (sessions.library.value?.session != session) return@launch
                done(if (bytes.isEmpty()) SaveResult.FAILED else actions.save(bytes, name))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                done(SaveResult.UNKNOWN)
            } finally {
                writing.value = false
            }
        }
    }
}

// Only public, immutable image pages from the configured demo repository are shareable.
internal fun publicLink(value: String?): String? = value?.takeIf {
    Regex("https://github[.]com/EricStone1900/FramePick/blob/[0-9a-f]{40}/" +
        "shared/src/commonMain/composeResources/drawable/sample[0-9]+[.](png|jpg)").matches(it)
}

internal fun formatted(number: Number?): String =
    number?.toString()?.reversed()?.chunked(3)?.joinToString(",")?.reversed() ?: "—"
