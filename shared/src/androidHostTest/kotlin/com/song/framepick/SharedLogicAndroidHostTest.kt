package com.song.framepick

import kotlin.test.Test
import kotlin.test.assertIs

class SharedLogicAndroidHostTest {

    @Test
    fun resolvesAndroidPlatform() {
        assertIs<AndroidPlatform>(getPlatform())
    }
}
