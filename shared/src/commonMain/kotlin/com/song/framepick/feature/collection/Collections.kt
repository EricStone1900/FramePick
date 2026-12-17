package com.song.framepick.feature.collection

import com.song.framepick.core.designsystem.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.*
import com.song.framepick.domain.Library
import com.song.framepick.feature.preview

internal enum class Panel {
    CLOSED, PICK, CREATE;
    fun back() = if (this == CREATE) PICK else CLOSED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Collections(
    panel: Panel, change: (Panel) -> Unit, data: Library, id: String, busy: Boolean,
    create: (String, Boolean, () -> Unit) -> Unit,
    member: (String, String, Boolean, () -> Unit) -> Unit
) {
    val albums = data.albums
    val creating = panel == Panel.CREATE
    var message by remember { mutableStateOf<StringResource?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var locked by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    fun back() {
        name = ""
        locked = false
        change(panel.back())
    }
    // Recreate a dismissed sheet for the parent step, keeping its scroll position.
    key(panel) {
        ModalBottomSheet(onDismissRequest = { back() }, sheetGesturesEnabled = !creating,
            sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().imePadding().verticalScroll(if (creating) rememberScrollState() else scroll)
                .padding(horizontal = margin).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(if (creating) Res.string.create else Res.string.collections),
                        Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    Action(if (creating) Symbol.BACK else Symbol.CLOSE,
                        if (creating) Res.string.back else Res.string.close) { back() }
                }
                if (creating) {
                    val duplicate = albums.any { it.name == name.trim() }
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(stringResource(Res.string.name)) }, isError = duplicate)
                    if (duplicate) Text(stringResource(Res.string.duplicate), color = MaterialTheme.colorScheme.error)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val privateLabel = stringResource(Res.string.private_label)
                        Checkbox(locked, { locked = it }, Modifier.semantics { contentDescription = privateLabel })
                        Text(stringResource(Res.string.private_label))
                    }
                    Button(onClick = {
                        create(name.trim(), locked) {
                            message = Res.string.saved
                            back()
                        }
                    }, enabled = !busy && name.isNotBlank() && !duplicate) { Text(stringResource(Res.string.add)) }
                } else {
                    Button(onClick = { change(Panel.CREATE) }) { Text(stringResource(Res.string.create)) }
                    message?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.tertiary) }
                    albums.forEach { album ->
                        val checked = id in album.ids
                        Row(Modifier.fillMaxWidth().heightIn(min = 94.dp).toggleable(checked, enabled = !busy, role = Role.Checkbox) {
                            member(album.id, id, !checked) {
                                message = if (checked) Res.string.removed else Res.string.added
                            }
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Cover(album.ids.map(data::preview), Modifier.size(84.dp, 64.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(album.name)
                                Text(stringResource(Res.string.count, album.ids.size))
                                if (album.private) Text(stringResource(Res.string.private_label))
                            }
                            Checkbox(checked, null)
                        }
                    }
                }
            }
        }
    }
}
