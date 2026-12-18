package com.song.framepick.feature.collection

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.song.framepick.core.designsystem.*
import com.song.framepick.domain.*
import com.song.framepick.domain.Collection
import com.song.framepick.feature.preview
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.*

internal enum class Panel {
    CLOSED, PICK, CREATE;
    fun back() = if (this == CREATE) PICK else CLOSED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Collections(panel: Panel, change: (Panel) -> Unit, data: Library, id: String, model: PickerModel) {
    val state by model.state.collectAsState()
    val creating = panel == Panel.CREATE
    val busy = state.writing != null
    val scroll = rememberLazyListState()
    var message by remember { mutableStateOf(false) }
    LaunchedEffect(model) { model.load(refresh = true) }
    LaunchedEffect(state.created) {
        if (state.created != null) {
            change(Panel.PICK)
            message = true
            model.clearFeedback()
            model.load(refresh = true)
            scroll.scrollToItem(0)
        }
    }
    fun back() {
        if (!busy) {
            model.clearFeedback()
            change(panel.back())
        }
    }
    // System back may hide the sheet before the callback. Restore it only in that case.
    var dismissal by remember { mutableIntStateOf(0) }
    key(dismissal) {
        ModalBottomSheet(onDismissRequest = {
            if (creating || busy) dismissal++
            back()
        }, sheetGesturesEnabled = !creating && !busy,
            sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = margin).padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(if (creating) Res.string.create else Res.string.collections),
                        Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    Action(if (creating) Symbol.BACK else Symbol.CLOSE,
                        if (creating) Res.string.back else Res.string.close, !busy) { back() }
                }
                if (state.error != null) {
                    Text(stringResource(if (state.error == Failure.UNKNOWN_WRITE) Res.string.write_unknown
                        else Res.string.write_error), color = MaterialTheme.colorScheme.error)
                }
                if (creating) {
                    CreateForm(busy, model::create)
                } else {
                    if (message) Text(stringResource(Res.string.saved))
                    val albums = remember(data.albums, state.ids) {
                        val byId = data.albums.associateBy { it.id }
                        state.ids.mapNotNull(byId::get)
                    }
                    val tail by remember { derivedStateOf { scroll.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 } }
                    LaunchedEffect(tail, state.next, state.loading, busy) {
                        if (tail >= 0 && tail >= albums.size - 3 && state.failedOffset == null && !busy) model.load()
                    }
                    PullToRefreshBox(state.loading && albums.isNotEmpty() && scroll.firstVisibleItemIndex == 0,
                        { model.load(refresh = true) }, Modifier.weight(1f, fill = false).heightIn(min = 110.dp)) {
                        LazyColumn(Modifier.fillMaxWidth(), state = scroll) {
                            items(albums, key = { it.id }) { album ->
                                AlbumRow(album, data, id in album.ids, state.writing == album.id, !busy && !state.loading) {
                                    message = false
                                    model.member(album.id, it)
                                }
                            }
                            if (state.loading) item { CircularProgressIndicator(Modifier.padding(12.dp)) }
                            else if (state.failedOffset != null) item {
                                TextButton(onClick = { model.load() }) { Text(stringResource(Res.string.retry)) }
                            } else if (albums.isEmpty()) item { Text(stringResource(Res.string.nothing)) }
                        }
                    }
                    val outline = MaterialTheme.colorScheme.outline
                    TextButton(onClick = {
                        message = false
                        model.clearFeedback()
                        change(Panel.CREATE)
                    }, enabled = !busy && !state.loading, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .drawBehind {
                            drawRect(outline, style = Stroke(1.dp.toPx(), pathEffect =
                                PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
                        }) { Text("+  " + stringResource(Res.string.create)) }
                }
            }
        }
    }
}

@Composable
private fun CreateForm(busy: Boolean, submit: (Draft) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var locked by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), enabled = !busy,
            singleLine = true, label = { Text(stringResource(Res.string.name)) })
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), enabled = !busy,
            minLines = 2, maxLines = 5, label = { Text(stringResource(Res.string.description_optional)) })
        Row(Modifier.fillMaxWidth().toggleable(locked, enabled = !busy, role = Role.Checkbox) { locked = it }
            .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(locked, null)
            Text(stringResource(Res.string.private_collection), Modifier.padding(start = 12.dp))
        }
        Button(onClick = { submit(Draft(name, description, locked)) }, modifier = Modifier.fillMaxWidth(),
            enabled = !busy && name.isNotBlank()) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp)) else Text(stringResource(Res.string.add))
        }
    }
}

@Composable
private fun AlbumRow(album: Collection, data: Library, checked: Boolean, writing: Boolean,
                     enabled: Boolean, toggle: (Boolean) -> Unit) {
    val flash = remember { Animatable(0f) }
    var previous by remember { mutableStateOf(checked) }
    val reduced = reducedMotion.current
    LaunchedEffect(checked) {
        if (previous != checked) {
            previous = checked
            flash.snapTo(1f)
            if (reduced) {
                kotlinx.coroutines.delay(1500)
                flash.snapTo(0f)
            } else flash.animateTo(0f, tween(1500))
        }
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 94.dp)
        .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = toggle),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(84.dp, 64.dp)) {
            Cover(album.ids.take(3).map(data::preview), Modifier.fillMaxSize())
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .2f)))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(album.name, maxLines = 2)
            Text(photoCount(album.ids.size))
            if (album.private) Text("🔒 " + stringResource(Res.string.private_label))
            if (flash.value > 0f) Text(stringResource(if (checked) Res.string.added else Res.string.removed),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.primary.copy(alpha = flash.value))
        }
        if (writing) CircularProgressIndicator(Modifier.size(24.dp))
        else Text(if (checked) "✓" else "+", style = MaterialTheme.typography.headlineSmall)
    }
}
