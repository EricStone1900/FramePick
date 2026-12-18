package com.song.framepick.core.designsystem

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.*

internal val margin = 18.dp
internal val touch = 48.dp
internal val reducedMotion = compositionLocalOf { false }
internal const val transitionMillis = 380
internal val samples = listOf(Res.drawable.sample3, Res.drawable.sample2, Res.drawable.sample1, Res.drawable.sample0)
// The feed only needs a thumbnail. Keep the full resolution for zoom and export.
internal val previews = samples.map { if (it == Res.drawable.sample1) Res.drawable.notebook_preview else it }
internal val titles = listOf(Res.string.tablet, Res.string.audio, Res.string.paper, Res.string.desk)

@Composable
internal fun FrameTheme(reduced: Boolean, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ink = if (dark) Color.White else Color.Black
    val page = if (dark) Color.Black else Color.White
    val colors = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = ink, onPrimary = page, background = page, onBackground = ink,
        surface = page, onSurface = ink, surfaceTint = page,
        surfaceContainerLow = if (dark) Color(0xff101010) else Color.White,
        surfaceContainer = if (dark) page else Color(0xfff7f7f7),
        surfaceVariant = if (dark) Color(0xff242424) else Color(0xffededed),
        onSurfaceVariant = if (dark) Color(0xffb8b8b8) else Color(0xff616161),
        secondaryContainer = ink, onSecondaryContainer = page,
        tertiary = if (dark) Color(0xff65d6b7) else Color(0xff13765e),
        error = if (dark) Color(0xffff90b7) else Color(0xffa30644)
    )
    fun style(size: Int, height: Int, weight: FontWeight = FontWeight.Normal) =
        TextStyle(fontSize = size.sp, lineHeight = height.sp, fontWeight = weight)
    val type = Typography(
        headlineLarge = style(36, 44, FontWeight.Bold),
        headlineMedium = style(26, 34, FontWeight.Bold),
        headlineSmall = style(24, 32, FontWeight.Bold),
        bodyLarge = style(16, 24), labelLarge = style(14, 20, FontWeight.Medium),
        bodySmall = style(12, 18)
    )
    CompositionLocalProvider(reducedMotion provides reduced) {
        MaterialTheme(colors, typography = type, content = content)
    }
}

internal enum class Symbol { MENU, SEARCH, CLOSE, GRID, ADD, MINUS, BACK }

@Composable
internal fun Action(symbol: Symbol, label: StringResource, enabled: Boolean = true, run: () -> Unit) {
    val description = stringResource(label)
    val ink = LocalContentColor.current.copy(alpha = if (enabled) 1f else .38f)
    IconButton(onClick = run, enabled = enabled,
        modifier = Modifier.size(touch).semantics { contentDescription = description }) {
        Canvas(Modifier.size(24.dp)) {
            val u = size.width / 24
            fun line(x: Int, y: Int, a: Int, b: Int) =
                drawLine(ink, Offset(x*u,y*u), Offset(a*u,b*u), 2*u, StrokeCap.Round)
            when (symbol) {
                Symbol.MENU -> { line(2,7,22,7); line(2,14,16,14) }
                Symbol.SEARCH -> { drawCircle(ink,7*u,Offset(10*u,10*u),style=Stroke(2*u)); line(15,15,22,22) }
                Symbol.CLOSE -> { line(5,5,19,19); line(5,19,19,5) }
                Symbol.GRID -> for (x in listOf(7,17)) for (y in listOf(7,17))
                    drawCircle(ink,3*u,Offset(x*u,y*u))
                Symbol.ADD -> { line(3,12,21,12); line(12,3,12,21) }
                Symbol.MINUS -> line(3,12,21,12)
                Symbol.BACK -> { line(5,12,13,4); line(5,12,13,20) }
            }
        }
    }
}

@Composable
internal fun Photo(id: Int, modifier: Modifier, open: (() -> Unit)? = null) {
    val interaction = if (open == null) Modifier else Modifier.clickable(role = Role.Button, onClick = open)
    if (id !in samples.indices) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.failed))
        }
        return
    }
    Image(painterResource(previews[id]), if (open == null) null else stringResource(titles[id]),
        modifier.background(MaterialTheme.colorScheme.surfaceVariant).then(interaction),
        contentScale = ContentScale.Crop)
}

@Composable
internal fun Cover(ids: List<Int>, modifier: Modifier) {
    Row(modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        ids.firstOrNull()?.let { Photo(it, Modifier.weight(2f).fillMaxHeight()) }
        Column(Modifier.weight(1f)) {
            ids.drop(1).take(2).forEach { Photo(it, Modifier.weight(1f).fillMaxWidth()) }
        }
    }
}

@Composable
internal fun photoCount(count: Int) = pluralStringResource(Res.plurals.photo_count, count, count)
