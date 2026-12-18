package com.song.framepick.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.domain.*

internal class HomeModel(session: Session, sessions: SessionRepository, photos: PhotoRepository) : ViewModel() {
    val timeline = Timeline(viewModelScope, sessions, photos, session).also { it.load() }
}
