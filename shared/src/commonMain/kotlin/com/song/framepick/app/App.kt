package com.song.framepick.app

import com.song.framepick.core.designsystem.*
import androidx.compose.animation.core.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.song.framepick.feature.photo.Viewer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import framepick.shared.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal enum class Scene {
    DAYLIGHT, DUSK;
    fun toggle() = if (this == DAYLIGHT) DUSK else DAYLIGHT
}

@Composable
internal fun App(mode: Mode) {
    if (mode == Mode.Live) {
        FrameTheme(false) {
            Surface(Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) { Text(stringResource(Res.string.live_unavailable)) }
            }
        }
        return
    }
    val graph = viewModel<AppServices> { AppServices(mode) }.graph
    val model = viewModel<HomeModel> { HomeModel(graph.koin.get(), graph.koin.get(), graph.koin.get()) }
    val library by model.library.collectAsState()
    val timeline by model.timeline.collectAsState()
    val failure by model.failure.collectAsState()
    val data = library
    val feed = timeline
    if (data == null || feed == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (failure == null) CircularProgressIndicator()
            else Button(onClick = model::start) { Text(stringResource(Res.string.retry)) }
        }
        return
    }
    key(data.session) { Home(model, feed, data) }
}

@Composable
private fun Home(model: HomeModel, feed: Timeline, data: Library) {
    var reduced by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    var tabs by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf("") }
    var panel by remember { mutableStateOf(Panel.CLOSED) }
    val error by model.failure.collectAsState()
    val busy by model.busy.collectAsState()
    val state = rememberLazyGridState()
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message = stringResource(Res.string.refreshed)
    val holder = rememberSaveableStateHolder()
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), menu || detail.isNotEmpty()) {
        when {
            panel != Panel.CLOSED -> panel = panel.back()
            menu -> menu = false
            else -> detail = ""
        }
    }
    FrameTheme(reduced) {
        Surface(Modifier.fillMaxSize()) {
            when {
                tabs -> Discovery { tabs = false }
                detail.isNotEmpty() -> Viewer(data.preview(detail), { detail = "" }, { panel = Panel.PICK })
                else -> holder.SaveableStateProvider("home") {
                    val progress by animateFloatAsState(if (menu) 1f else 0f, tween(if (reduced) 0 else transitionMillis))
                    Box(Modifier.fillMaxSize().safeDrawingPadding().clipToBounds()) {
                        if (menu || progress > 0) {
                            Sidebar(data, reduced, { reduced = it }, { menu = false }) {
                                menu = false
                                failed = true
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
                                Feed(feed, data, state, failed, { menu = true }, { failed = false }, {
                                    scope.launch { snack.showSnackbar(message) }
                                }) { detail = it }
                                Box(Modifier.align(Alignment.BottomEnd).padding(24.dp)
                                    .rotate(45f).background(MaterialTheme.colorScheme.primary)) {
                                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimary) {
                                        Box(Modifier.rotate(-45f)) {
                                            Action(Symbol.GRID, Res.string.open_tabs) { tabs = true }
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
            if (panel != Panel.CLOSED) Collections(panel, { panel = it }, data, detail, busy, model::create, model::member)
            if (error != null) {
                AlertDialog(onDismissRequest = { model.dismissError() },
                    text = { Text(stringResource(Res.string.failed)) },
                    confirmButton = { TextButton(onClick = { model.dismissError() }) {
                        Text(stringResource(Res.string.close))
                    } })
            }
        }
    }
}

@Composable
private fun Sidebar(data: Library, reduced: Boolean, motion: (Boolean) -> Unit, close: () -> Unit, fail: () -> Unit) {
    var scene by remember { mutableStateOf(Scene.DAYLIGHT) }
    Column(Modifier.fillMaxSize().pointerInput(Unit) {
        var dx = 0f
        detectHorizontalDragGestures(onDragStart = { dx = 0f },
            onDragEnd = { if (dx < -40.dp.toPx()) close() }) { _, drag -> dx += drag }
    }.verticalScroll(rememberScrollState()).padding(margin), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(.85f), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.brand), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            Action(Symbol.CLOSE, Res.string.close, run = close)
        }
        Text(stringResource(Res.string.preview), color = MaterialTheme.colorScheme.onSurfaceVariant)
        data.albums.firstOrNull()?.let { album ->
            Cover(album.ids.map(data::preview), Modifier.fillMaxWidth(.8f).height(130.dp))
            Text(album.name)
        }
        Row(Modifier.fillMaxWidth(.8f), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.reduce), Modifier.weight(1f))
            val label = stringResource(Res.string.reduce)
            Switch(reduced, motion, Modifier.semantics { contentDescription = label })
        }
        TextButton(onClick = fail) { Text(stringResource(Res.string.sample_error)) }
        Box(Modifier.size(96.dp, 66.dp).background(if (scene == Scene.DAYLIGHT)
            Color(0xffabdbef) else Color(0xffcc806e))) {
            Image(painterResource(Res.drawable.lake), stringResource(Res.string.lake))
        }
        TextButton(onClick = { scene = scene.toggle() }) {
            Text(stringResource(if (scene == Scene.DAYLIGHT) Res.string.show_dusk else Res.string.show_daylight))
        }
    }
}

@Composable
private fun Discovery(close: () -> Unit) {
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
