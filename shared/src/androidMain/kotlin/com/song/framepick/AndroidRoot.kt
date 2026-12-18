package com.song.framepick

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.song.framepick.app.Mode
import com.song.framepick.app.App
import com.song.framepick.core.platform.SnapshotStore
import java.io.File

internal class AndroidSnapshot(private val file: File) : SnapshotStore {
    override fun read(): String? = if (file.exists()) file.readText() else null

    override fun replace(snapshot: String) {
        // Same directory keeps the rename on one filesystem.
        val pending = File.createTempFile("demo", ".pending", file.parentFile)
        try {
            pending.outputStream().use {
                it.write(snapshot.encodeToByteArray())
                it.fd.sync()
            }
            check(pending.renameTo(file))
        } finally {
            pending.delete()
        }
    }
}

@Composable
fun AndroidRoot(demo: Boolean) {
    val context = LocalContext.current.applicationContext
    App(remember(demo) {
        if (demo) Mode.Demo(AndroidSnapshot(File(context.noBackupFilesDir, "demo-v1.json"))) else Mode.Live
    }, rememberActions())
}
