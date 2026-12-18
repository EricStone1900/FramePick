package com.song.framepick.data.mock

import com.song.framepick.domain.*

internal class DemoSignIn(private val sessions: SessionRepository, private val account: String) : SignIn {
    private var offline = account == "offline"
    override suspend fun authorize(): Session {
        if (offline) {
            offline = false
            throw Problem(Failure.OFFLINE)
        }
        return sessions.authorize(if (account == "offline") "A" else account)
    }
}
