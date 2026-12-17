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
internal enum class SaveResult { SAVED, DENIED, CANCELLED, UNKNOWN, FAILED }
internal interface MediaLibrary {
    suspend fun save(bytes: ByteArray, name: String): SaveResult
}
internal interface SystemActions {
    fun copy(publicUrl: String)
    fun openSettings()
    fun share(publicUrl: String)
}
