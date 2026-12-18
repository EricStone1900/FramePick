package com.song.framepick.data.remote

import com.song.framepick.core.platform.Authorization
import com.song.framepick.domain.*
import io.ktor.http.Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex

// Provider constructs a fresh PKCE request and retains the verifier for exchange.
internal class ExternalSignIn(
    private val browser: Authorization,
    private val request: () -> Challenge,
    private val exchange: suspend (Challenge, String) -> Session
) : SignIn {
    internal class Challenge(val url: String, val redirect: String, val state: String)
    private val active = Mutex()

    override suspend fun authorize(): Session {
        if (!active.tryLock()) throw CancellationException()
        try {
            val challenge = request()
            if (!challenge.url.startsWith("https://") || challenge.state.isBlank() ||
                challenge.redirect.isBlank() || '?' in challenge.redirect || '#' in challenge.redirect
            ) throw Problem(Failure.INVALID)
            val callback = browser.launch(challenge.url)
            if (callback.substringBefore('?') != challenge.redirect || '#' in callback) throw Problem(Failure.INVALID)
            val params = try {
                Url(callback).parameters
            } catch (_: IllegalArgumentException) {
                throw Problem(Failure.INVALID)
            }
            if (params.getAll("state") != listOf(challenge.state)) throw Problem(Failure.INVALID)
            if (params["error"] == "access_denied") throw CancellationException()
            if ("error" in params) throw Problem(Failure.DENIED)
            val code = params.getAll("code")?.singleOrNull()?.takeIf { it.isNotBlank() }
                ?: throw Problem(Failure.INVALID)
            return exchange(challenge, code)
        } finally {
            active.unlock()
        }
    }
}
