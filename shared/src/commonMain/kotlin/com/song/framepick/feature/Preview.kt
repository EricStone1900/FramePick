package com.song.framepick.feature

import com.song.framepick.domain.Library

internal fun Library.preview(id: String): Int =
    photos[id]?.image?.removePrefix("sample")?.toIntOrNull() ?: -1
