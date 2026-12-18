package com.song.framepick.domain

internal fun interface SignIn {
    suspend fun authorize(): Session
}
