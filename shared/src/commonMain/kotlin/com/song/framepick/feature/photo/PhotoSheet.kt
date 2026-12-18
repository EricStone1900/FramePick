package com.song.framepick.feature.photo

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.song.framepick.core.designsystem.previews
import com.song.framepick.core.platform.SystemActions
import com.song.framepick.domain.Photo
import com.song.framepick.domain.Stats
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.*

internal enum class Sheet { INFO, SHARE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhotoSheet(
    sheet: Sheet, id: Int, photo: Photo, model: PhotoModel, actions: SystemActions, close: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
            .padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val info = sheet == Sheet.INFO
            val title = if (info) photo.description?.trim()?.split(Regex("\\s+"))?.take(2)?.joinToString(" ")
                ?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.photo_info)
                else stringResource(Res.string.share_photo)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = close) { Text(stringResource(Res.string.close)) }
            }
            if (info) {
                val date = photo.created?.split("-")
                Text(if (date?.size == 3) stringResource(Res.string.photo_date, date[1], date[2], date[0]) else "—")
            } else Text(photo.author)
            Image(painterResource(previews[id]), title, Modifier.fillMaxWidth().height(148.dp))
            if (info) {
                val stats by produceState<Stats?>(null, photo.id) { value = model.stats() }
                Row {
                    Spacer(Modifier.weight(1f))
                    Text(stringResource(Res.string.recent))
                }
                listOf(Triple(Res.string.views, stats?.views, stats?.recentViews),
                    Triple(Res.string.likes, stats?.likes, stats?.recentLikes),
                    Triple(Res.string.downloads, stats?.downloads, stats?.recentDownloads)).forEach { (name, total, recent) ->
                    Row {
                        Text(stringResource(name), Modifier.weight(1f))
                        Text(formatted(total), Modifier.weight(1f))
                        Text(formatted(recent))
                    }
                }
                HorizontalDivider()
                val capture = photo.capture
                val size = if (photo.width != null && photo.height != null) "${photo.width} × ${photo.height}" else null
                listOf(stringResource(Res.string.maker) to capture?.maker,
                    stringResource(Res.string.camera) to photo.camera, stringResource(Res.string.focal) to capture?.focalLength,
                    stringResource(Res.string.exposure) to capture?.exposure, stringResource(Res.string.aperture) to photo.exif,
                    "ISO" to capture?.iso?.toString(), stringResource(Res.string.dimensions) to size).forEach { (key, value) ->
                    Row { Text(key, Modifier.weight(1f)); Text(value ?: "—") }
                }
            } else {
                listOf("Pinterest", "Instagram", "Facebook", "Email", "Twitter").forEach { Text(it) }
                HorizontalDivider()
                val link = publicLink(photo.publicUrl)
                var copied by remember { mutableStateOf<Boolean?>(null) }
                Text(link ?: stringResource(Res.string.no_link), style = MaterialTheme.typography.bodySmall)
                Button(enabled = link != null, onClick = { copied = link?.let(actions::copy) }) {
                    Text(stringResource(Res.string.copy_link))
                }
                copied?.let { Text(stringResource(if (it) Res.string.copied else Res.string.copy_failed)) }
            }
        }
    }
}
