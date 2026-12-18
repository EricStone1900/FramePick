package com.song.framepick.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal sealed interface Gate {
    data object Loading : Gate
    data class Login(val expired: Boolean = false) : Gate
    data class Choose(val attempt: Long) : Gate
    data class Retry(val failure: Failure) : Gate
    data class Ready(val session: Session, val profile: Profile) : Gate
}

internal class SessionModel(
    private val sessions: SessionRepository,
    private val profiles: ProfileRepository,
    private val signIn: (String) -> SignIn,
    private val scope: CoroutineScope? = null
) : ViewModel() {
    private val jobs = scope ?: viewModelScope
    private val mutable = MutableStateFlow<Gate>(Gate.Loading)
    val gate = mutable.asStateFlow()
    private var attempt = 0L
    private var retryAction: suspend () -> Unit = ::restore

    init {
        run(::restore)
        jobs.launch {
            sessions.library.collect { library ->
                val current = mutable.value as? Gate.Ready ?: return@collect
                if (library?.session != current.session) mutable.value = Gate.Login(expired = true)
            }
        }
    }

    private fun run(action: suspend () -> Unit) {
        mutable.value = Gate.Loading
        retryAction = action
        jobs.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                if (isActive) mutable.value = Gate.Login() else throw cancelled
            } catch (error: Problem) {
                if (error.kind == Failure.EXPIRED) {
                    retryAction = ::restore
                    mutable.value = Gate.Login(expired = true)
                } else mutable.value = Gate.Retry(error.kind)
            }
        }
    }

    private suspend fun restore() {
        val session = sessions.restore()
        if (session == null) mutable.value = Gate.Login() else verify(session)
    }

    private suspend fun verify(session: Session) {
        retryAction = ::restore
        val profile = profiles.profile(session)
        if (sessions.library.value?.session != session || profile.user.id != session.user.id) {
            throw Problem(Failure.EXPIRED)
        }
        mutable.value = Gate.Ready(session, profile)
    }

    fun choose() {
        if (mutable.value is Gate.Login) mutable.value = Gate.Choose(++attempt)
    }

    fun complete(id: Long, account: String?) {
        if (mutable.value != Gate.Choose(id)) return
        if (account == null) mutable.value = Gate.Login()
        else {
            val adapter = signIn(account)
            run { verify(adapter.authorize()) }
        }
    }

    fun retry() {
        if (mutable.value is Gate.Retry) run(retryAction)
    }

    fun logout(expired: Boolean = false) {
        if (mutable.value !is Gate.Ready && mutable.value !is Gate.Retry) return
        run {
            sessions.logout()
            retryAction = ::restore
            mutable.value = Gate.Login(expired)
        }
    }
}
