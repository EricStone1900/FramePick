package com.song.framepick

import com.song.framepick.core.platform.SnapshotStore

internal class TestDisk : SnapshotStore {
    var value: String? = null
    var fail = false
    override fun read() = value
    override fun replace(snapshot: String) {
        check(!fail)
        value = snapshot
    }
}
