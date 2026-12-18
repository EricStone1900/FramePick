package com.song.framepick.app

import com.song.framepick.core.designsystem.*
import com.song.framepick.feature.auth.*
import com.song.framepick.feature.profile.*
import com.song.framepick.data.mock.DemoSignIn
import com.song.framepick.data.mock.MockStore
import androidx.navigation.compose.*
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import androidx.compose.animation.core.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.song.framepick.feature.photo.*
import com.song.framepick.core.platform.SystemActions
import com.song.framepick.feature.collection.*
import com.song.framepick.domain.*
import com.song.framepick.feature.home.*
import com.song.framepick.feature.preview
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import framepick.shared.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

internal enum class Scene {
    DAYLIGHT, DUSK;
    fun toggle() = if (this == DAYLIGHT) DUSK else DAYLIGHT
}

@Composable
internal fun App(mode: Mode, actions: SystemActions) {
    if (mode == Mode.Live) {
        FrameTheme(false) {
            Surface(Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) { Text(stringResource(Res.string.live_unavailable)) }
            }
        }
        return
    }
    val graph = viewModel<AppServices> { AppServices(mode) }.graph
    val auth = viewModel<SessionModel> {
        SessionModel(graph.koin.get(), graph.koin.get(), { DemoSignIn(graph.koin.get(), it) })
    }
    val gate by auth.gate.collectAsState()
    val ready = gate as? Gate.Ready
    FrameTheme(false) {
        Surface(Modifier.fillMaxSize()) {
            if (ready == null) Login(gate, auth)
            else key(ready.session) {
                val nav = rememberNavController()
                val repository = graph.koin.get<SessionRepository>()
                val data by repository.library.collectAsState()
                val current = data?.takeIf { it.session == ready.session }
                if (current != null) NavHost(nav, startDestination = Photos) {
                    composable<Photos> {
                        val model = viewModel<HomeModel> {
                            HomeModel(ready.session, repository, graph.koin.get())
                        }
                        Home(model.timeline, current, auth::logout,
                            { graph.koin.get<MockStore>().failNextAppend(ready.session) },
                            { nav.navigate(Picture(it)) }, { nav.navigate(Discover) },
                            { nav.navigate(SideRoute(it.name)) })
                    }
                    composable<SideRoute> { entry ->
                        val page = SidePage.valueOf(entry.toRoute<SideRoute>().page)
                        val close: () -> Unit = { nav.popBackStack() }
                        if (page == SidePage.PROFILE || page == SidePage.MINE) {
                            val model = viewModel<ProfileModel> {
                                ProfileModel(ready.session, repository, graph.koin.get(), graph.koin.get())
                            }
                            PersonalPage(model, current, page == SidePage.MINE, close,
                                { nav.navigate(Picture(it)) }, { nav.navigate(AlbumRoute(it)) })
                        } else SideContent(page, close)
                    }
                    composable<Picture> { entry ->
                        val id = entry.toRoute<Picture>().id
                        val model = viewModel<PickerModel> { PickerModel(graph.koin.get(), ready.session, id) }
                        val photoModel = viewModel<PhotoModel> { PhotoModel(graph.koin.get(), repository, ready.session, id) }
                        Detail(model, current, id, photoModel, actions) { nav.popBackStack() }
                    }
                    composable<AlbumRoute> { entry ->
                        val id = entry.toRoute<AlbumRoute>().id
                        val model = viewModel<AlbumModel> {
                            AlbumModel(id, ready.session, repository, graph.koin.get(), graph.koin.get())
                        }
                        AlbumDetail(model, current, { nav.popBackStack() }) { nav.navigate(Picture(it)) }
                    }
                    composable<Discover> {
                        Discovery({ nav.popBackStack() }) {
                            if (mode is Mode.Demo) {
                                TextButton(onClick = { nav.navigate(AlbumRoute("public0")) }) {
                                    Text(stringResource(Res.string.collection_preview))
                                }
                                current.albums.firstOrNull()?.let { album ->
                                    TextButton(onClick = { nav.navigate(AlbumRoute(album.id)) }) {
                                        Text(stringResource(Res.string.my_preview) + " · " + album.name)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Serializable private data object Photos
@Serializable private data class Picture(val id: String)
@Serializable private data class AlbumRoute(val id: String)
@Serializable private data class SideRoute(val page: String)
@Serializable private data object Discover

@Composable
private fun Detail(model: PickerModel, data: Library, detail: String, photoModel: PhotoModel,
                   actions: SystemActions, close: () -> Unit) {
    var panel by rememberSaveable { mutableStateOf(Panel.CLOSED) }
    Viewer(data.preview(detail), close, { panel = Panel.PICK }, data.photos[detail],
        detail in data.likes, photoModel, actions)
    if (panel != Panel.CLOSED) Collections(panel, { panel = it }, data, detail, model)
}

@Composable
private fun Home(feed: Timeline, data: Library, logout: (Boolean) -> Unit,
                 failNext: () -> Unit, open: (String) -> Unit, discover: () -> Unit,
                 side: (SidePage) -> Unit) {
    var reduced by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    val state = rememberLazyGridState()
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message = stringResource(Res.string.refreshed)
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), menu) { menu = false }
    FrameTheme(reduced) {
        Surface(Modifier.fillMaxSize()) {
            val progress by animateFloatAsState(if (menu) 1f else 0f, tween(if (reduced) 0 else transitionMillis))
            Box(Modifier.fillMaxSize().safeDrawingPadding().clipToBounds()) {
                if (menu || progress > 0) {
                    Sidebar(data, reduced, { reduced = it }, { menu = false }, logout, side) {
                        failNext()
                        menu = false
                    }
                }
                Box(Modifier.fillMaxSize().graphicsLayer {
                    translationX = size.width * .77f * progress
                    scaleX = 1 - .2f * progress
                    scaleY = scaleX
                }.shadow(if (menu) 12.dp else 0.dp, RoundedCornerShape((progress * 22).dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .then(if (menu) Modifier.clearAndSetSemantics {} else Modifier),
                    contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        Feed(feed, data, state, { menu = true }, {
                            scope.launch { snack.showSnackbar(message) }
                        }, open)
                        Box(Modifier.align(Alignment.BottomEnd).padding(24.dp)
                            .rotate(45f).background(MaterialTheme.colorScheme.primary)) {
                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimary) {
                                Box(Modifier.rotate(-45f)) {
                                    Action(Symbol.GRID, Res.string.open_tabs, run = discover)
                                }
                            }
                        }
                        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
                    }
                    if (menu) Box(Modifier.matchParentSize().clickable { menu = false })
                }
            }
        }
    }
}

@Composable
private fun Sidebar(data: Library, reduced: Boolean, motion: (Boolean) -> Unit, close: () -> Unit, logout: (Boolean) -> Unit,
                    side: (SidePage) -> Unit, fail: () -> Unit) {
    var likes by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(onDismissRequest = { confirm = false },
            title = { Text(stringResource(Res.string.confirm_logout)) },
            confirmButton = { TextButton(onClick = { logout(false) }) { Text(stringResource(Res.string.logout)) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(Res.string.cancel)) } })
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        Text("FRAMEPICK", Modifier.rotate(90f), color = MaterialTheme.colorScheme.onSurface.copy(alpha = .06f),
            style = MaterialTheme.typography.headlineLarge)
    }
    Column(Modifier.fillMaxSize().pointerInput(Unit) {
        var dx = 0f
        detectHorizontalDragGestures(onDragStart = { dx = 0f },
            onDragEnd = { if (dx < -40.dp.toPx()) close() }) { _, drag -> dx += drag }
    }.verticalScroll(rememberScrollState()).padding(margin), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(.85f), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.brand), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            Action(Symbol.CLOSE, Res.string.close, run = close)
        }
        Row(Modifier.fillMaxWidth(.82f), verticalAlignment = Alignment.CenterVertically) {
            Surface(Modifier.size(48.dp), shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primary) {
                Box(contentAlignment = Alignment.Center) { Text(data.session.user.id) }
            }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(data.session.user.name, style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { side(SidePage.PROFILE) }) { Text(stringResource(Res.string.profile)) }
            }
            TextButton(onClick = { confirm = true }) { Text(stringResource(Res.string.logout)) }
        }
        Row(Modifier.fillMaxWidth(.82f)) {
            listOf(Res.string.collections to data.albums.size, Res.string.likes to data.likes.size)
                .forEachIndexed { index, (title, count) ->
                    val active = likes == (index == 1)
                    TextButton(onClick = { likes = index == 1 },
                        modifier = Modifier.weight(1f).semantics { selected = active }) {
                        Text(stringResource(title) + " · " + count,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                    }
                }
        }
        val album = data.albums.firstOrNull()
        val photo = data.likes.firstOrNull()?.let(data.photos::get)
        Column(Modifier.fillMaxWidth(.8f).heightIn(min = 195.dp)) {
            if (!likes && album != null) {
                Cover(album.ids.map(data::preview), Modifier.fillMaxWidth().height(145.dp))
                Text(album.name, style = MaterialTheme.typography.titleLarge)
                Text(data.session.user.name + " · " + photoCount(album.ids.size))
            } else if (likes && photo != null) {
                com.song.framepick.core.designsystem.Photo(data.preview(photo.id), Modifier.fillMaxWidth().height(145.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(Modifier.size(32.dp), shape = androidx.compose.foundation.shape.CircleShape) {
                        Box(contentAlignment = Alignment.Center) { Text(photo.author.take(1).uppercase()) }
                    }
                    Text(photo.author + " · " + photoCount(
                        data.photos.values.count { it.author == photo.author }) + " · " + (photo.camera ?: "—"))
                }
            } else Text(stringResource(Res.string.nothing))
        }
        Column(Modifier.fillMaxWidth(.8f)) {
            SidePage.entries.filter { it != SidePage.PROFILE }.forEach { page ->
                Text(stringResource(page.title), Modifier.fillMaxWidth().clickable { side(page) }
                    .heightIn(min = touch).padding(vertical = 12.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
        Row(Modifier.fillMaxWidth(.8f), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.reduce), Modifier.weight(1f))
            val label = stringResource(Res.string.reduce)
            Switch(reduced, motion, Modifier.semantics { contentDescription = label })
        }
        TextButton(onClick = fail) { Text(stringResource(Res.string.append_demo)) }
        TextButton(onClick = { logout(true) }) { Text(stringResource(Res.string.expire_demo)) }
    }
}

@Composable
private fun Discovery(close: () -> Unit, preview: @Composable () -> Unit) {
    val pages = listOf(Res.string.shop, Res.string.wallpaper, Res.string.collections, Res.string.explore)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val holder = rememberSaveableStateHolder()
    Column(Modifier.safeDrawingPadding()) {
        Box(Modifier.weight(1f)) {
            holder.SaveableStateProvider(tab) {
                val grid = rememberLazyGridState()
                var photo by rememberSaveable { mutableIntStateOf(-1) }
                fun up() { if (photo >= 0) photo = -1 else close() }
                NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { up() }
                if (photo >= 0) Viewer(photo, { up() }, null)
                else Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Action(Symbol.CLOSE, Res.string.close, run = close)
                        Text(stringResource(pages[tab]), style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(stringResource(Res.string.preview), Modifier.padding(margin))
                    if (tab == 2) preview()
                    PhotoGrid(List(20) { (it + tab) % 4 }, grid, true) { photo = (it + tab) % 4 }
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            pages.forEachIndexed { i, title ->
                TextButton(onClick = { tab = i }, modifier = Modifier.heightIn(min = touch).semantics { selected = tab == i }) {
                    Text(stringResource(title), color = if (tab == i) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = if (tab == i) androidx.compose.ui.text.style.TextDecoration.Underline else null)
                }
            }
            Action(Symbol.ADD, Res.string.plus, false) {}
        }
    }
}
