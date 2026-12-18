package com.song.framepick

import androidx.compose.ui.window.ComposeUIViewController
import com.song.framepick.app.Mode
import com.song.framepick.app.App
import com.song.framepick.core.platform.SnapshotStore
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.*

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
internal class AppleSnapshot(private val path: String) : SnapshotStore {
    override fun read(): String? {
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return null
        return checkNotNull(NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null))
    }

    override fun replace(snapshot: String) {
        check(NSString.create(string = snapshot).writeToFile(path, true, NSUTF8StringEncoding, null))
    }
}

fun MainViewController(demo: Boolean, writer: PhotoWriter) = ComposeUIViewController {
    App(if (demo) Mode.Demo(AppleSnapshot(NSHomeDirectory() + "/Library/demo-v1.json")) else Mode.Live, AppleActions(writer))
}
