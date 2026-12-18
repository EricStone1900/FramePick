package com.song.framepick

import com.song.framepick.core.platform.*
import com.song.framepick.data.mock.*
import com.song.framepick.domain.*
import com.song.framepick.feature.photo.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Stage05Test {
    @Test
    fun onlyPublicImagePagesCanBeCopied() {
        val url = requireNotNull(Seed().photos.first().publicUrl)
        assertEquals(url, publicLink(url))
        assertNull(publicLink(Seed().photos[3].publicUrl))
        for (bad in listOf("", "file:///private", "http://example.invalid", "$url?token=abc",
            "$url#key", "$url%3Fsecret", "$url\n", url.replace("github.com", "user@github.com"),
            url.replace("github.com", "github.com.example.invalid"))) {
            assertNull(publicLink(bad))
        }
    }

    @Test
    fun metadataHandlesMissingValues() {
        val photo = Seed().photos[3]
        assertNull(photo.capture)
        assertNull(photo.stats.views)
        assertEquals("—", formatted(photo.stats.views))
        assertEquals("0", formatted(0L))
        assertEquals("1,234,567", formatted(1234567L))
    }

    @Test
    fun likeConfirmsOnceAndKeepsCollectionMembership() = runTest {
        val repo = MockStore(TestDisk(), io = StandardTestDispatcher(testScheduler))
        val session = repo.authorize("A")
        var calls = 0
        val photos = object : PhotoRepository by repo {
            override suspend fun like(session: Session, id: String, target: Boolean) {
                calls++
                repo.like(session, id, target)
            }
        }
        val model = PhotoModel(photos, repo, session, "P", this)
        var failures = 0
        repo.fault.value = Fault(delayMs = 100)
        repeat(3) { model.like(true) { failures++ } }
        runCurrent()
        assertEquals(7, repo.library.value!!.photos.getValue("P").stats.likes)
        advanceUntilIdle()
        assertEquals(1, calls)
        assertEquals(8, model.stats()?.likes)
        repo.fault.value = Fault(timeoutAfterCommit = true)
        model.like(false) { failures++ }
        advanceUntilIdle()
        assertEquals(0, failures)
        repo.fault.value = Fault(failure = Failure.OFFLINE)
        model.like(true) { failures++ }
        advanceUntilIdle()
        assertEquals(1, failures)
        assertNull(model.stats())
        repo.fault.value = Fault()
        assertEquals(7, model.stats()?.likes)
        assertTrue("P" in repo.get(session, "C1").ids)
    }

    @Test
    fun saveRequiresReadyBytesAndReportsActualResult() = runTest {
        val repo = MockStore(TestDisk(), io = StandardTestDispatcher(testScheduler))
        val model = PhotoModel(repo, repo, repo.authorize("A"), "P", this)
        val original = byteArrayOf(1, 2, 3, 4)
        for (outcome in SaveResult.entries) {
            var writes = 0
            var result: SaveResult? = null
            val library = object : MediaLibrary {
                override suspend fun save(bytes: ByteArray, name: String): SaveResult {
                    writes++
                    assertContentEquals(original, bytes)
                    delay(10)
                    return outcome
                }
            }
            model.save(library, byteArrayOf(), "x.png") { fail() }
            repeat(2) { model.save(library, original, "x.png") { result = it } }
            advanceUntilIdle()
            assertEquals(1, writes)
            assertEquals(outcome, result)
            assertFalse(model.saving.value)
        }
    }
}
