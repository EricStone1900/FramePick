package com.song.framepick

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
