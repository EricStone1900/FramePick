package com.song.framepick.feature.photo

import com.song.framepick.core.designsystem.*
import com.song.framepick.domain.Photo
import com.song.framepick.core.platform.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import framepick.shared.generated.resources.*
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.*

internal data class Zoom(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    fun change(view: Size, image: Size, center: Offset, pan: Offset, factor: Float): Zoom {
        if (view.isEmpty() || image.isEmpty()) return this
        val next = (scale * factor).coerceIn(1f, 10f)
        if (next == 1f) return Zoom()
        val fit = minOf(view.width / image.width, view.height / image.height)
        val pivot = center - Offset(view.width / 2, view.height / 2)
        val target = (offset - pivot) * (next / scale) + pivot + pan
        fun bound(value: Float, length: Float, viewport: Float): Float {
            val limit = ((length * fit * next - viewport) / 2).coerceAtLeast(0f)
            if (limit == 0f) return 0f
            return value.coerceIn(-limit, limit)
        }
        return Zoom(next, Offset(bound(target.x, image.width, view.width), bound(target.y, image.height, view.height)))
    }
}

private val zoomSaver = listSaver<Zoom, Float>(
    save = { listOf(it.scale, it.offset.x, it.offset.y) },
    restore = { Zoom(it[0], Offset(it[1], it[2])) }
)

private val files = listOf("sample3.png", "sample2.png", "sample1.jpg", "sample0.png")

@Composable
internal fun Viewer(
    id: Int, close: () -> Unit, collect: (() -> Unit)?, photo: Photo? = null,
    liked: Boolean = false, model: PhotoModel? = null, actions: SystemActions? = null
) {
    if (id !in samples.indices) {
        Button(onClick = close) { Text(stringResource(Res.string.close)) }
        return
    }
    var view by remember { mutableStateOf(Size.Zero) }
    var zoom by rememberSaveable(id, stateSaver = zoomSaver) { mutableStateOf(Zoom()) }
    var fill by rememberSaveable(id) { mutableStateOf(false) }
    // Use the same aspect ratio for both levels so a pinch keeps its focal point.
    val fullResolution by remember { derivedStateOf { fill || zoom.scale > 1f } }
    val painter = painterResource(if (fullResolution) samples[id] else previews[id])
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var result by remember { mutableStateOf<SaveResult?>(null) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val failure = stringResource(Res.string.like_error)
    fun step(factor: Float) {
        zoom = zoom.change(view, painter.intrinsicSize, Offset(view.width / 2, view.height / 2), Offset.Zero, factor)
    }
    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
        Box(Modifier.fillMaxSize()) {
            if (fill) {
                Image(painter, stringResource(titles[id]), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .7f))
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                    verticalAlignment = Alignment.CenterVertically) {
                    Action(Symbol.CLOSE, Res.string.close, run = close)
                    Text(stringResource(titles[id]), Modifier.weight(1f), maxLines = 1)
                    TextButton(onClick = { zoom = Zoom(); fill = !fill }) {
                        Text(stringResource(if (fill) Res.string.fit else Res.string.expand), color = Color.White)
                    }
                }
                if (!fill) {
                    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().onSizeChanged {
                        view = it.toSize()
                        zoom = zoom.change(view, painter.intrinsicSize, Offset.Zero, Offset.Zero, 1f)
                    }.pointerInput(id, view) {
                        detectTransformGestures { center, pan, scale, _ ->
                            zoom = zoom.change(view, painter.intrinsicSize, center, pan, scale)
                        }
                    }) {
                        Image(painter, stringResource(titles[id]), Modifier.fillMaxSize().graphicsLayer {
                            scaleX = zoom.scale
                            scaleY = zoom.scale
                            translationX = zoom.offset.x
                            translationY = zoom.offset.y
                        }, contentScale = ContentScale.Fit)
                    }
                    val maxControls = with(androidx.compose.ui.platform.LocalDensity.current) {
                        (androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height * .38f).toDp()
                    }
                    Column(Modifier.fillMaxWidth().heightIn(max = minOf(220.dp, maxControls)).background(Color.Black.copy(alpha = .78f))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .verticalScroll(rememberScrollState())) {
                        if (photo != null && model != null && actions != null) {
                            val liking by model.liking.collectAsState()
                            val saving by model.saving.collectAsState()
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                val sponsor = if (photo.sponsored) stringResource(Res.string.sponsor) + " · " else ""
                                Text(sponsor + photo.author + " · " + stringResource(Res.string.demo_data), Modifier.weight(1f))
                                val label = stringResource(if (liked) Res.string.unlike_photo else Res.string.like_photo)
                                TextButton(onClick = {
                                    model.like(!liked) { scope.launch { snack.showSnackbar(failure) } }
                                }, enabled = !liking, modifier = Modifier.semantics {
                                    contentDescription = label
                                    selected = liked
                                }) {
                                    Text((if (liked) "♥ " else "♡ ") + formatted(photo.stats.likes),
                                        color = if (liked) Color(0xffff9096) else Color.White)
                                }
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.SpaceEvenly) {
                                TextButton(onClick = { sheet = Sheet.INFO }) { WhiteLabel(Res.string.info) }
                                TextButton(onClick = { sheet = Sheet.SHARE }) { WhiteLabel(Res.string.share_photo) }
                                if (collect != null) TextButton(onClick = collect) { WhiteLabel(Res.string.collect) }
                                TextButton(enabled = !saving, onClick = {
                                    model.saveOriginal(actions, files[id], {
                                        withContext(Dispatchers.Default) { Res.readBytes("drawable/${files[id]}") }
                                    }) { outcome -> result = outcome }
                                }) {
                                    if (saving) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White)
                                    else Text(stringResource(Res.string.save_photo), color = Color.White)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Action(Symbol.MINUS, Res.string.zoom_out, zoom.scale > 1f) { step(.5f) }
                            Text(stringResource(Res.string.zoom_value, (zoom.scale * 100).roundToInt()))
                            Action(Symbol.ADD, Res.string.zoom_in, zoom.scale < 10f) { step(2f) }
                            TextButton(onClick = { zoom = Zoom() }) { WhiteLabel(Res.string.reset) }
                        }
                    }
                }
            }
            SnackbarHost(snack, Modifier.align(Alignment.Center))
        }
    }
    if (photo != null && model != null && actions != null) {
        sheet?.let { PhotoSheet(it, id, photo, model, actions) { sheet = null } }
        val outcome = result
        if (outcome == SaveResult.DENIED) {
            AlertDialog(onDismissRequest = { result = null }, text = { Text(stringResource(Res.string.permission)) },
                dismissButton = { TextButton(onClick = { result = null }) { Text(stringResource(Res.string.close)) } },
                confirmButton = { TextButton(onClick = { result = null; actions.openSettings() }) {
                    Text(stringResource(Res.string.settings))
                } })
        } else if (outcome != null && outcome != SaveResult.CANCELLED) {
            val message = stringResource(when (outcome) {
                SaveResult.ALBUM -> Res.string.saved_album
                SaveResult.LIBRARY -> Res.string.saved_library
                SaveResult.FULL -> Res.string.full
                SaveResult.UNKNOWN -> Res.string.uncertain
                else -> Res.string.save_failed
            })
            LaunchedEffect(outcome) {
                snack.showSnackbar(message)
                result = null
            }
        }
    }
}

@Composable
private fun WhiteLabel(label: StringResource) = Text(stringResource(label), color = Color.White)
