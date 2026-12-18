package com.song.framepick

import com.song.framepick.data.mock.*
import com.song.framepick.domain.*
import com.song.framepick.feature.collection.*
import com.song.framepick.feature.profile.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Stage07Test {
    private val disk = TestDisk()
    private fun TestScope.store() = MockStore(disk, io = StandardTestDispatcher(testScheduler))
    private fun TestScope.model(store: MockStore) =
        ProfileModel(store.library.value!!.session, store, store, store, backgroundScope)

    @Test
    fun delayedWorksCannotReplaceLikesOrCrossSession() = runTest {
        val store = store()
        val a = store.authorize("A")
        val profile = model(store)
        store.fault.value = Fault(delayMs = 200)
        profile.enter(Section.WORKS)
        runCurrent()
        store.fault.value = Fault()
        profile.enter(Section.LIKED)
        runCurrent()
        assertEquals(listOf("P1"), profile.state(Section.LIKED).value.ids)
        advanceTimeBy(201)
        assertEquals(listOf("P7", "P8", "P9", "P10"), profile.state(Section.WORKS).value.ids)
        assertEquals(listOf("P1"), profile.state(Section.LIKED).value.ids)
        val summary = store.profile(a)
        assertEquals(49394L, summary.views)
        assertEquals(496L, summary.downloads)
        store.like(a, "P7", true)
        store.member(a, "C2", "P7", true)
        runCurrent()
        assertEquals(summary.received + 1, store.profile(a).received)
        assertEquals(listOf("P7", "P1"), profile.state(Section.LIKED).value.ids)
        store.fault.value = Fault(delayMs = 300)
        profile.enter(Section.ALBUMS)
        runCurrent()
        store.fault.value = Fault()
        store.logout()
        store.authorize("B")
        val b = model(store)
        Section.entries.forEach(b::enter)
        advanceTimeBy(301)
        Section.entries.forEach { assertEquals(SectionState(next = null), b.state(it).value) }
        assertTrue(profile.state(Section.ALBUMS).value.ids.isEmpty())
        store.logout()
        store.authorize("A")
        val restored = store()
        restored.restore()
        assertEquals(setOf("P7", "P1"), restored.library.value!!.likes)
        assertEquals(listOf("P7"), restored.library.value!!.albums.single { it.private }.ids)
    }

    @Test
    fun independentPaginationOfflineRetryAndReconciliation() = runTest {
        val store = store()
        val a = store.authorize("A")
        repeat(22) {
            store.like(a, "P${it + 1}", true)
            store.create(a, "key$it", "Album $it", "", true)
        }
        val profile = model(store)
        val likes = profile.state(Section.LIKED)
        val albums = profile.state(Section.ALBUMS)
        profile.enter(Section.LIKED)
        profile.enter(Section.ALBUMS)
        runCurrent()
        assertEquals(20, likes.value.ids.size)
        assertEquals(20, albums.value.ids.size)
        store.fault.value = Fault(failure = Failure.OFFLINE)
        profile.load(Section.LIKED)
        runCurrent()
        assertEquals(Failure.OFFLINE, likes.value.error)
        assertEquals(20, likes.value.next)
        store.fault.value = Fault()
        repeat(3) { profile.load(Section.LIKED) }
        runCurrent()
        assertEquals(22, likes.value.ids.distinct().size)
        assertNull(likes.value.next)
        assertEquals(20, albums.value.ids.size)
        profile.load(Section.ALBUMS)
        runCurrent()
        store.like(a, "P1", false)
        runCurrent()
        assertEquals(21, likes.value.ids.size)
        assertFalse("P1" in likes.value.ids)
        assertEquals(24, albums.value.ids.size)
        store.fault.value = Fault(failure = Failure.OFFLINE)
        profile.load(Section.LIKED)
        profile.enter(Section.ALBUMS)
        runCurrent()
        assertNull(likes.value.error)
        assertNull(albums.value.error)
    }

    @Test
    fun emptyOwnerSeesConfirmedPrivateCreationAfterTimeout() = runTest {
        val store = store()
        val b = store.authorize("B")
        val profile = model(store)
        profile.enter(Section.ALBUMS)
        runCurrent()
        assertTrue(profile.state(Section.ALBUMS).value.ids.isEmpty())
        val picker = PickerModel(store, b, "P", this)
        store.fault.value = Fault(timeoutAfterCommit = true)
        picker.create(Draft("Mine", "", true))
        runCurrent()
        val id = assertNotNull(picker.state.value.created)
        picker.member(id, true)
        runCurrent()
        assertEquals(listOf(id), profile.state(Section.ALBUMS).value.ids)
        assertEquals(listOf("P"), store.get(b, id).ids)
        assertFalse(id in store.list(b, Catalog.Public).ids)
        store.logout()
        val a = store.authorize("A")
        assertFailsWith<Problem> { store.get(a, id) }
    }

    @Test
    fun articleAndAgreementChoicesClearOldResults() {
        assertEquals(7, Category.entries.size)
        assertEquals(2, Category.ALL.authors.size)
        assertEquals(Category.ARTICLES.authors, Category.ALL.authors)
        Category.entries.drop(2).forEach { assertTrue(it.authors.isEmpty()) }
        for (language in listOf("cn", "en")) {
            assertNull(Agreement.MANIFESTO.path(language))
            assertEquals(4, Agreement.entries.mapNotNull { it.path(language) }.distinct().size)
        }
    }
}
