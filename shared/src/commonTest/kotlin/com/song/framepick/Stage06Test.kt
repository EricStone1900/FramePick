package com.song.framepick

import com.song.framepick.data.mock.*
import com.song.framepick.domain.*
import com.song.framepick.feature.collection.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Stage06Test {
    private val disk = TestDisk()
    private fun TestScope.store() = MockStore(disk, io = StandardTestDispatcher(testScheduler))

    @Test
    fun multipleMembershipAndFailedWrites() = runTest {
        val store = store()
        val user = store.authorize("A")
        var calls = 0
        val repo = object : CollectionRepository by store {
            override suspend fun member(session: Session, album: String, photo: String, target: Boolean) {
                calls++
                store.member(session, album, photo, target)
            }
        }
        val model = PickerModel(repo, user, "P", this)
        model.load()
        runCurrent()
        assertEquals(listOf("C1", "C2"), model.state.value.ids)
        store.fault.value = Fault(delayMs = 100, timeoutAfterCommit = true)
        repeat(3) { model.member("C2", true) }
        assertEquals("C2", model.state.value.writing)
        advanceUntilIdle()
        assertEquals(1, calls)
        assertNull(model.state.value.error)
        assertTrue(store.library.value!!.albums.all { "P" in it.ids })
        store.fault.value = Fault(failure = Failure.OFFLINE)
        model.member("C1", false)
        runCurrent()
        assertEquals(Failure.OFFLINE, model.state.value.error)
        assertNull(model.state.value.writing)
        assertTrue(store.library.value!!.albums.all { "P" in it.ids })
        store.fault.value = Fault()
        model.member("C1", false)
        runCurrent()
        val restored = store()
        val session = restored.restore()!!
        assertEquals(2, restored.get(session, "C1").ids.size)
        assertFalse("P" in restored.get(session, "C1").ids)
        assertEquals(listOf("P"), restored.get(session, "C2").ids)
    }

    @Test
    fun privateCreationFromEmptyAccountAndReadback() = runTest {
        val repo = store()
        val b = repo.authorize("B")
        val picker = PickerModel(repo, b, "P", this)
        picker.load()
        runCurrent()
        assertTrue(picker.state.value.ids.isEmpty())
        val draft = Draft("  Light  ", "  My\nphotos ", true)
        picker.create(draft.copy(name = "  "))
        runCurrent()
        assertTrue(repo.library.value!!.albums.isEmpty())
        disk.fail = true
        picker.create(draft)
        runCurrent()
        assertEquals(Failure.STORAGE, picker.state.value.error)
        assertTrue(repo.library.value!!.albums.isEmpty())
        disk.fail = false
        repo.fault.value = Fault(timeoutAfterCommit = true)
        repeat(2) { picker.create(draft) }
        runCurrent()
        val id = assertNotNull(picker.state.value.created)
        assertEquals(listOf(id), picker.state.value.ids)
        val album = repo.get(b, id)
        assertEquals("Light", album.name)
        assertEquals("My\nphotos", album.description)
        assertTrue(album.private)
        assertTrue(album.ids.isEmpty())
        picker.member(id, true)
        runCurrent()
        assertEquals(listOf("P"), repo.get(b, id).ids)
        assertFalse(id in repo.list(b, Catalog.Public).ids)
        val a = repo.authorize("A")
        assertFailsWith<Problem> { repo.get(a, id) }
        assertFailsWith<Problem> { repo.page(a, Query.Album(id), 0) }
        assertTrue(repo.library.value!!.albums.none { it.id == id })
    }

    @Test
    fun pickerPaginatesAndResetsAfterCreate() = runTest {
        val repo = store()
        val user = repo.authorize("B")
        repeat(21) { repo.create(user, "key$it", "Album $it", "", false) }
        val picker = PickerModel(repo, user, "P", this)
        picker.load()
        runCurrent()
        assertEquals(20, picker.state.value.ids.size)
        repo.fault.value = Fault(failure = Failure.OFFLINE)
        picker.load()
        runCurrent()
        assertEquals(20, picker.state.value.failedOffset)
        repo.fault.value = Fault()
        picker.load()
        runCurrent()
        assertEquals(21, picker.state.value.ids.distinct().size)
        assertNull(picker.state.value.next)
        picker.create(Draft("New", "", false))
        runCurrent()
        val first = picker.state.value.created
        picker.load(refresh = true)
        runCurrent()
        assertEquals(first, picker.state.value.ids.first())
        assertEquals(20, picker.state.value.ids.size)
    }

    @Test
    fun detailPaginatesAndReconcilesRemoval() = runTest {
        val repo = store()
        val user = repo.authorize("A")
        val model = AlbumModel("public0", user, repo, repo, repo, backgroundScope)
        runCurrent()
        assertEquals(20, model.state.value.ids.size)
        repo.failNextAppend(user)
        model.load()
        runCurrent()
        assertEquals(Failure.OFFLINE, model.state.value.error)
        assertEquals(20, model.state.value.ids.size)
        model.load()
        runCurrent()
        assertEquals(21, model.state.value.ids.distinct().size)
        assertEquals("P21", model.state.value.ids.last())
        assertNull(model.state.value.next)
        model.load(refresh = true)
        runCurrent()
        assertEquals(20, model.state.value.ids.size)
        val own = AlbumModel("C1", user, repo, repo, repo, backgroundScope)
        runCurrent()
        assertTrue("P" in own.state.value.ids)
        repo.member(user, "C1", "P", false)
        runCurrent()
        assertFalse("P" in own.state.value.ids)
        assertEquals(2, own.state.value.album!!.ids.size)
    }
}
