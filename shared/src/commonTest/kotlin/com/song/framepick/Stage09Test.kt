package com.song.framepick

import com.song.framepick.core.platform.*
import com.song.framepick.data.mock.MockStore
import com.song.framepick.feature.photo.PhotoModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Stage09Test {
    @Test
    fun delayedOriginalCannotBeSavedByAnotherSession() = runTest {
        val repo = MockStore(TestDisk(), io = StandardTestDispatcher(testScheduler))
        val model = PhotoModel(repo, repo, repo.authorize("A"), "P", this)
        val bytes = CompletableDeferred<ByteArray>()
        var reads = 0
        val library = object : MediaLibrary {
            override suspend fun save(bytes: ByteArray, name: String): SaveResult = fail("Stale write")
        }
        repeat(3) {
            model.saveOriginal(library, "image.jpg", {
                reads++
                bytes.await()
            }) { fail("Stale result") }
        }
        runCurrent()
        assertEquals(1, reads)
        repo.logout()
        repo.authorize("B")
        bytes.complete(byteArrayOf(1))
        advanceUntilIdle()
        assertFalse(model.saving.value)
    }
}
