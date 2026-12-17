package com.song.framepick.feature.photo

import com.song.framepick.core.designsystem.*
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

@Composable
internal fun Viewer(id: Int, close: () -> Unit, collect: (() -> Unit)?) {
    if (id !in samples.indices) {
        Button(onClick = close) { Text(stringResource(Res.string.close)) }
        return
    }
    val painter = painterResource(samples[id])
    var view by remember { mutableStateOf(Size.Zero) }
    var zoom by rememberSaveable(id, stateSaver = zoomSaver) { mutableStateOf(Zoom()) }
    fun step(factor: Float) {
        zoom = zoom.change(view, painter.intrinsicSize, Offset(view.width/2, view.height/2), Offset.Zero, factor)
    }
    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
        Column(Modifier.safeDrawingPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Action(Symbol.CLOSE, Res.string.close, run = close)
                Text(stringResource(titles[id]), Modifier.weight(1f), maxLines = 1)
                if (collect != null) TextButton(onClick = collect) { Text(stringResource(Res.string.collect), color = Color.White) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().onSizeChanged {
                view = it.toSize()
                zoom = zoom.change(view, painter.intrinsicSize, Offset.Zero, Offset.Zero, 1f)
            }
                .pointerInput(id, view) {
                    detectTransformGestures { center, pan, scale, _ ->
                        zoom = zoom.change(view, painter.intrinsicSize, center, pan, scale)
                    }
                }) {
                Image(painter, stringResource(titles[id]), Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom.scale
                    scaleY = zoom.scale
                    translationX = zoom.offset.x
                    translationY = zoom.offset.y
                })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Action(Symbol.MINUS, Res.string.zoom_out, zoom.scale > 1f) { step(.5f) }
                Text(stringResource(Res.string.zoom_value, (zoom.scale * 100).roundToInt()))
                Action(Symbol.ADD, Res.string.zoom_in, zoom.scale < 10f) { step(2f) }
                TextButton(onClick = { zoom = Zoom() }) { Text(stringResource(Res.string.reset), color = Color.White) }
            }
        }
    }
}
