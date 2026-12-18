package com.song.framepick.feature.collection

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.song.framepick.core.designsystem.Photo
import com.song.framepick.core.designsystem.photoCount
import com.song.framepick.domain.Collection
import com.song.framepick.domain.Library
import com.song.framepick.feature.preview

@Composable
internal fun AlbumCard(row: Collection, data: Library, index: Int, open: ((String) -> Unit)? = null) {
    val owner = if (row.owner == data.session.user.id) data.session.user.name else row.owner
    val inset = if (open == null) 0.dp else 24.dp
    val left = index % 2 == 0
    Column(Modifier.fillMaxWidth().then(if (open == null) Modifier else Modifier.clickable { open(row.id) })
        .padding(start = if (left) 0.dp else inset, end = if (left) inset else 0.dp, bottom = 18.dp)) {
        Row(Modifier.fillMaxWidth().height(184.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(2) { i -> Tile(data, row.ids.getOrNull(i + 1), Modifier.weight(1f).fillMaxWidth()) }
            }
            Tile(data, row.ids.firstOrNull(), Modifier.weight(2f).fillMaxHeight())
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (open != null && !left) Text("→  ")
            Column(Modifier.weight(1f)) {
                Text((if (row.private) "🔒 " else "") + row.name, style = MaterialTheme.typography.titleLarge)
                Text(owner + " · " + photoCount(row.ids.size), style = MaterialTheme.typography.bodyMedium)
            }
            if (open != null && left) Text("→")
        }
    }
}

@Composable
private fun Tile(data: Library, id: String?, modifier: Modifier) {
    if (id == null) Spacer(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    else Photo(data.preview(id), modifier)
}
