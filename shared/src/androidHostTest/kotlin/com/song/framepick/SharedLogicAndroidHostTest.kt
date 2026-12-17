package com.song.framepick

import kotlin.test.Test
import kotlin.test.assertIs

class SharedLogicAndroidHostTest {

    @Test
    fun snapshotReload() {
        val file = java.io.File.createTempFile("snapshot", ".json")
        try {
            AndroidSnapshot(file).replace("A")
            AndroidSnapshot(file).replace("收藏")
            kotlin.test.assertEquals("收藏", AndroidSnapshot(file).read())
        } finally {
            file.delete()
        }
    }

    @Test
    fun resolvesAndroidPlatform() {
        assertIs<AndroidPlatform>(getPlatform())
    }
}
