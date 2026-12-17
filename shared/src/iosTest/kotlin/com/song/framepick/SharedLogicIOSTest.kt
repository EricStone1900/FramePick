package com.song.framepick

import kotlin.test.Test
import kotlin.test.assertIs

class SharedLogicIOSTest {

    @Test
    fun resolvesIosPlatform() {
        assertIs<IOSPlatform>(getPlatform())
    }
}
