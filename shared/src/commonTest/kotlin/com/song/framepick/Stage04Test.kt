package com.song.framepick

import com.song.framepick.core.platform.Authorization
import com.song.framepick.data.mock.*
import com.song.framepick.data.remote.ExternalSignIn
import com.song.framepick.domain.*
import com.song.framepick.feature.auth.*
import com.song.framepick.feature.home.Timeline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Stage04Test {
    private val disk = TestDisk()
    private fun TestScope.store() = MockStore(disk, io = StandardTestDispatcher(testScheduler))
    private fun TestScope.model(repo: MockStore, profile: ProfileRepository = repo) =
        SessionModel(repo, profile, { DemoSignIn(repo, it) }, backgroundScope)

    private fun SessionModel.login(id: String) {
        choose()
        complete(assertIs<Gate.Choose>(gate.value).attempt, id)
    }

    @Test
    fun cancelDuplicateRestartAndSwitch() = runTest {
        val repo = store()
        val gate = model(repo)
        runCurrent()
        assertIs<Gate.Login>(gate.gate.value)
        gate.choose()
        val first = assertIs<Gate.Choose>(gate.gate.value).attempt
        gate.complete(first, null)
        gate.complete(first, "A")
        assertIs<Gate.Login>(gate.gate.value)
        gate.login("A")
        gate.complete(first + 1, "B")
        runCurrent()
        assertEquals("A", assertIs<Gate.Ready>(gate.gate.value).session.user.id)
        val restarted = model(store())
        runCurrent()
        assertIs<Gate.Ready>(restarted.gate.value)
        gate.logout()
        runCurrent()
        assertNull(repo.library.value)
        gate.login("B")
        runCurrent()
        assertEquals("B", assertIs<Gate.Ready>(gate.gate.value).session.user.id)
        assertTrue(repo.library.value!!.albums.isEmpty())
        assertTrue(repo.library.value!!.likes.isEmpty())
    }

    @Test
    fun offlineThenProfileRetryAndExpiry() = runTest {
        val repo = store()
        var attempts = 0
        val gate = model(repo, object : ProfileRepository {
            override suspend fun profile(session: Session): Profile {
                if (++attempts == 1) throw Problem(Failure.OFFLINE)
                return repo.profile(session)
            }
        })
        runCurrent()
        gate.login("offline")
        runCurrent()
        assertIs<Gate.Retry>(gate.gate.value)
        gate.retry()
        runCurrent()
        assertIs<Gate.Retry>(gate.gate.value)
        val original = repo.library.value!!.session
        gate.retry()
        runCurrent()
        assertEquals(original, assertIs<Gate.Ready>(gate.gate.value).session)
        repo.fault.value = Fault(failure = Failure.EXPIRED)
        assertFailsWith<Problem> { repo.profile(original) }
        runCurrent()
        assertTrue(assertIs<Gate.Login>(gate.gate.value).expired)
        assertNull(store().restore())
    }

    @Test
    fun externalCallbackMustMatch() = runTest {
        var reply = "demo://login?state=wrong&code=ok"
        var exchanges = 0
        val adapter = ExternalSignIn(object : Authorization {
            override suspend fun launch(url: String) = reply
        }, { ExternalSignIn.Challenge("https://example.invalid", "demo://login", "match") }) { _, _ ->
            exchanges++
            Session(User("A", "Demo A"), 1)
        }
        assertFailsWith<Problem> { adapter.authorize() }
        reply = "demo://other?state=match&code=ok"
        assertFailsWith<Problem> { adapter.authorize() }
        reply = "demo://login?state=match&error=access_denied"
        assertFailsWith<CancellationException> { adapter.authorize() }
        reply = "demo://login?state=match&code=ok&code=duplicate"
        assertFailsWith<Problem> { adapter.authorize() }
        reply = "demo://login?state=match&code=ok"
        assertEquals("A", adapter.authorize().user.id)
        assertEquals(1, exchanges)
    }

    @Test
    fun refreshFailureRetriesFirstPageEvenAtEnd() = runTest {
        val repo = store()
        val feed = Timeline(this, repo, repo, repo.authorize("A"))
        repeat(3) {
            feed.load()
            runCurrent()
        }
        repo.fault.value = Fault(failure = Failure.OFFLINE)
        feed.load(refresh = true)
        runCurrent()
        assertEquals(41, feed.state.value.ids.size)
        assertTrue(feed.state.value.retryFirstPage)
        repo.fault.value = Fault()
        feed.load(refresh = feed.state.value.retryFirstPage)
        runCurrent()
        assertEquals(20, feed.state.value.ids.size)
        assertNull(feed.state.value.error)
    }

    @Test
    fun filtersAndFailedAppend() = runTest {
        val repo = store()
        val feed = Timeline(this, repo, repo, repo.authorize("A"))
        feed.load()
        runCurrent()
        assertEquals(Query.Latest, feed.state.value.query)
        feed.load(Query.Popular)
        runCurrent()
        assertEquals("P", feed.state.value.ids.first())
        feed.load(Query.Topic("nature"))
        runCurrent()
        assertTrue(feed.state.value.ids.all { repo.library.value!!.photos.getValue(it).topic == "nature" })
        feed.load(Query.Search("photo"))
        runCurrent()
        repo.failNextAppend(repo.library.value!!.session)
        feed.load()
        runCurrent()
        assertEquals(20, feed.state.value.ids.size)
        assertEquals(Failure.OFFLINE, feed.state.value.error)
        feed.load()
        runCurrent()
        assertEquals(40, feed.state.value.ids.size)
        feed.load(Query.Latest)
        runCurrent()
        assertEquals(20, feed.state.value.ids.size)
    }
}
