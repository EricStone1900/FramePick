package com.song.framepick

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.song.framepick.core.platform.*
import kotlinx.coroutines.*
import java.io.File
import java.util.UUID

@Composable
internal fun rememberActions(): SystemActions {
    val context = LocalContext.current
    var permission by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission?.complete(it)
        permission = null
    }
    return remember(context) {
        AndroidActions(context) {
            if (permission != null) return@AndroidActions false
            val result = CompletableDeferred<Boolean>()
            permission = result
            launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            result.await()
        }
    }
}

private class AndroidActions(
    private val context: Context, private val request: suspend () -> Boolean
) : SystemActions {
    override fun copy(publicUrl: String) = runCatching {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        checkNotNull(clipboard).setPrimaryClip(ClipData.newPlainText("FramePick", publicUrl))
    }.isSuccess

    override fun openSettings() {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
    }

    @Suppress("DEPRECATION")
    override suspend fun save(bytes: ByteArray, name: String): SaveResult {
        val scoped = Build.VERSION.SDK_INT >= 29
        if (!scoped && context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED && !request()) return SaveResult.DENIED
        return withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val table = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val fileName = "FramePick-${UUID.randomUUID()}.${name.substringAfterLast('.')}"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, if (name.endsWith(".png")) "image/png" else "image/jpeg")
            }
            var pending: Uri? = null
            try {
                if (scoped) {
                    values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FramePick")
                    values.put(MediaStore.Images.Media.IS_PENDING, 1)
                } else {
                    val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "FramePick")
                    check(folder.isDirectory || folder.mkdirs())
                    values.put(MediaStore.Images.Media.DATA, File(folder, fileName).absolutePath)
                }
                val uri = checkNotNull(resolver.insert(table, values))
                pending = uri
                checkNotNull(resolver.openOutputStream(uri)).use { it.write(bytes) }
                ensureActive()
                if (scoped) {
                    val ready = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                    check(resolver.update(uri, ready, null, null) == 1)
                }
                pending = null
                SaveResult.ALBUM
            } catch (e: CancellationException) {
                throw e
            } catch (_: SecurityException) {
                SaveResult.DENIED
            } catch (e: Exception) {
                if (e is android.database.sqlite.SQLiteFullException ||
                    e.message?.contains("ENOSPC") == true) SaveResult.FULL else SaveResult.FAILED
            } finally {
                pending?.let {
                    try {
                        resolver.delete(it, null, null)
                    } catch (_: Exception) {
                        android.util.Log.w("FramePick", "Could not remove incomplete MediaStore entry")
                    }
                }
            }
        }
    }
}
