package com.song.framepick

import kotlin.test.Test
import kotlin.test.assertEquals
import platform.Foundation.*
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.assertIs

class SharedLogicIOSTest {

    @OptIn(ExperimentalForeignApi::class)
    @Test
    fun snapshotReload() {
        val path = NSTemporaryDirectory() + NSUUID().UUIDString
        try {
            AppleSnapshot(path).replace("A")
            AppleSnapshot(path).replace("收藏")
            assertEquals("收藏", AppleSnapshot(path).read())
        } finally {
            NSFileManager.defaultManager.removeItemAtPath(path, null)
        }
    }

    @Test
    fun resolvesIosPlatform() {
        assertIs<IOSPlatform>(getPlatform())
    }
}
