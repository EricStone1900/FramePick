package com.song.framepick.core.platform

internal interface SnapshotStore {
    fun read(): String?
    fun replace(snapshot: String)
}
internal interface Authorization {
    suspend fun launch(url: String): String
}
internal interface Credentials {
    suspend fun read(): String?
    suspend fun replace(token: String?)
}
enum class SaveResult { ALBUM, LIBRARY, DENIED, CANCELLED, FULL, UNKNOWN, FAILED }
internal interface MediaLibrary {
    suspend fun save(bytes: ByteArray, name: String): SaveResult
}
internal interface SystemActions : MediaLibrary {
    fun copy(publicUrl: String): Boolean
    fun openSettings()
}
