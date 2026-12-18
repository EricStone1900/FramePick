package com.song.framepick.feature.collection

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.song.framepick.core.designsystem.*
import com.song.framepick.domain.*
import com.song.framepick.domain.Collection
import com.song.framepick.feature.home.PhotoGrid
import com.song.framepick.feature.preview
import framepick.shared.generated.resources.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.jetbrains.compose.resources.stringResource

internal data class AlbumState(
    val album: Collection? = null, val ids: List<String> = emptyList(), val next: Int? = 0,
    val loading: Boolean = false, val error: Failure? = null, val retryFirst: Boolean = false
)

internal class AlbumModel(
    private val id: String, private val session: Session, private val sessions: SessionRepository,
    private val albums: CollectionRepository, private val photos: PhotoRepository,
    scope: CoroutineScope? = null
) : ViewModel() {
    private val jobs = scope ?: viewModelScope
    private val mutable = MutableStateFlow(AlbumState())
    val state = mutable.asStateFlow()

    init {
        load()
        jobs.launch {
            sessions.library.map { library ->
                library?.takeIf { it.session == session }?.albums?.find { it.id == id }
            }.distinctUntilChanged().collect { own ->
                val current = state.value
                if (own != null && current.album != null && own != current.album) {
                    // Preserve the number of pages already opened when returning from a photo.
                    val limit = current.next ?: maxOf(20, current.ids.size)
                    mutable.value = current.copy(album = own, ids = own.ids.take(limit),
                        next = limit.takeIf { it < own.ids.size })
                }
            }
        }
    }

    fun load(refresh: Boolean = false) {
        val old = state.value
        if (old.loading) return
        val offset = if (refresh) 0 else old.next ?: return
        mutable.value = old.copy(loading = true, error = null)
        jobs.launch {
            try {
                val album = if (offset == 0) albums.get(session, id) else checkNotNull(old.album)
                val page = photos.page(session, Query.Album(id), offset)
                val library = sessions.library.value
                if (library?.session != session) return@launch
                val latest = library.albums.find { it.id == id } ?: album
                val ids = if (offset == 0) page.ids else old.ids + page.ids
                mutable.value = if (album != latest) {
                    val limit = offset + 20
                    AlbumState(latest, latest.ids.take(limit), limit.takeIf { it < latest.ids.size })
                } else AlbumState(album, ids.distinct(), page.next)
            } catch (error: Problem) {
                mutable.update { it.copy(error = error.kind, retryFirst = offset == 0) }
            } finally {
                mutable.update { it.copy(loading = false) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlbumDetail(model: AlbumModel, data: Library, close: () -> Unit, open: (String) -> Unit) {
    val state by model.state.collectAsState()
    val grid = rememberLazyGridState()
    val tail by remember { derivedStateOf { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 } }
    LaunchedEffect(tail, state.next, state.loading) {
        if (tail >= 0 && tail >= state.ids.size - 3 && state.error == null) model.load()
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = margin), verticalAlignment = Alignment.CenterVertically) {
            Action(Symbol.BACK, Res.string.back, run = close)
            Text(state.album?.name.orEmpty(), Modifier.weight(1f), maxLines = 2,
                style = MaterialTheme.typography.headlineSmall)
        }
        state.album?.let { album ->
            val author = if (album.owner == data.session.user.id) data.session.user.name else album.owner
            Row(Modifier.padding(horizontal = margin, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(Modifier.size(38.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    Box(contentAlignment = Alignment.Center) { Text(if (album.owner == data.session.user.id) album.owner.take(1).uppercase() else author.take(1).uppercase()) }
                }
                Text(author, Modifier.padding(horizontal = 12.dp).weight(1f))
                Text(photoCount(album.ids.size))
            }
            if (album.description.isNotBlank()) Text(album.description, Modifier.padding(horizontal = margin)
                .padding(bottom = 14.dp), maxLines = 3)
        }
        if (state.error != null) {
            TextButton(onClick = { model.load(refresh = state.retryFirst) }) {
                Text(stringResource(Res.string.load_collection_error) + " · " + stringResource(Res.string.retry))
            }
        }
        PullToRefreshBox(state.loading && grid.firstVisibleItemIndex == 0,
            { model.load(refresh = true) }, Modifier.fillMaxSize()) {
            PhotoGrid(state.ids.map(data::preview), grid, true, keys = state.ids) { index ->
                open(state.ids[index])
            }
            if (state.ids.isEmpty() && !state.loading && state.error == null) {
                Text(stringResource(Res.string.empty_collection), Modifier.align(Alignment.Center))
            }
        }
    }
}
