package com.song.framepick

import com.song.framepick.core.platform.*
import kotlinx.cinterop.*
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.*
import platform.UIKit.*
import kotlin.coroutines.resume

interface PhotoWriter {
    fun write(data: NSData, completion: (SaveResult) -> Unit)
}

internal class AppleActions(private val writer: PhotoWriter) : SystemActions {
    override fun copy(publicUrl: String): Boolean {
        UIPasteboard.generalPasteboard.string = publicUrl
        return true
    }

    override fun openSettings() {
        NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
            UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
        }
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    override suspend fun save(bytes: ByteArray, name: String) = suspendCancellableCoroutine<SaveResult> { pending ->
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        writer.write(data) { if (pending.isActive) pending.resume(it) }
    }
}
