package com.song.framepick

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal enum class Scene {
    DAYLIGHT, DUSK;

    fun toggle(): Scene = when (this) {
        DAYLIGHT -> DUSK
        DUSK -> DAYLIGHT
    }
}

@Composable
@Preview
fun App() {
    var scene by remember { mutableStateOf(Scene.DAYLIGHT) }
    val daylight = scene == Scene.DAYLIGHT
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFFFFC5A2), onPrimary = Color(0xFF192331), background = Color(0xFF192331))
    } else {
        lightColorScheme(primary = Color(0xFF175A60), background = Color(0xFFF2F7F5))
    }
    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            Column(
                modifier = Modifier.safeContentPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            ) {
                Text("FramePick", style = MaterialTheme.typography.headlineLarge)
                Image(
                    painter = painterResource(Res.drawable.lake),
                    contentDescription = stringResource(Res.string.lake),
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().aspectRatio(320f / 220f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (daylight) Color(0xFFABDBEF) else Color(0xFFCC806E)),
                    contentScale = ContentScale.FillBounds,
                )
                Text(stringResource(if (daylight) Res.string.daylight else Res.string.dusk))
                Button(onClick = { scene = scene.toggle() }) {
                    Text(stringResource(if (daylight) Res.string.show_dusk else Res.string.show_daylight))
                }
            }
        }
    }
}
