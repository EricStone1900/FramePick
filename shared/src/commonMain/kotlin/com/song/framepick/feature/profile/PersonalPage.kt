package com.song.framepick.feature.profile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.song.framepick.core.designsystem.*
import com.song.framepick.domain.*
import com.song.framepick.feature.home.PhotoGrid
import com.song.framepick.feature.preview
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PersonalPage(model: ProfileModel, data: Library, mine: Boolean, close: () -> Unit,
                          photo: (String) -> Unit, album: (String) -> Unit) {
    var selection by rememberSaveable { mutableIntStateOf(Section.WORKS.ordinal) }
    val section = Section.entries[selection]
    val grids = listOf(rememberLazyGridState(), rememberLazyGridState(), rememberLazyGridState())
    val grid = grids[section.ordinal]
    val profile = remember(data) { data.profile() }
    // Consume the first 50 dp separately. A taller viewport can otherwise clamp the
    // grid offset back to zero and immediately reopen a short list's header.
    val travel = with(LocalDensity.current) { 50.dp.toPx() }
    val offsets = Section.entries.map { rememberSaveable { mutableFloatStateOf(0f) } }
    val offset = offsets[section.ordinal]
    val compact = offset.floatValue >= 1f
    val scroll = remember(grid, travel) {
        object : NestedScrollConnection {
            private fun consume(delta: Float): Offset {
                val old = offset.floatValue
                val next = (old - delta / travel).coerceIn(0f, 1f)
                offset.floatValue = next
                return Offset(0f, (old - next) * travel)
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                if (available.y < 0) consume(available.y) else Offset.Zero

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (available.y > 0) consume(available.y) else Offset.Zero
        }
    }
    val state by key(section) { model.state(section).collectAsState() }
    val tail by remember(grid) { derivedStateOf { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 } }
    LaunchedEffect(section) { model.enter(section) }
    LaunchedEffect(section, tail, state.next, state.loading) {
        if (tail >= 0 && tail >= state.ids.size - 3 && state.error == null) model.load(section)
    }
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val header = (maxHeight * if (compact) .25f else .5f).coerceIn(106.dp, 410.dp)
        Column {
            Column(if (mine) Modifier else Modifier.fillMaxWidth().heightIn(min = header),
                verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Action(Symbol.BACK, Res.string.back, run = close)
                    if (!mine && compact) Avatar(profile, true)
                    Text(if (mine) stringResource(Res.string.mine) else profile.user.name,
                        Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { model.load(section, true) }, enabled = !state.loading) {
                        Text(stringResource(Res.string.refresh_page))
                    }
                }
                if (!mine) {
                    if (!compact) {
                        if (this@BoxWithConstraints.maxHeight >= 480.dp) Avatar(profile, false)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            listOf(Res.string.views to profile.views, Res.string.likes to profile.received,
                                Res.string.downloads to profile.downloads).forEach { (label, value) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(value?.toString() ?: "—", style = MaterialTheme.typography.titleLarge)
                                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    Row {
                        val titles = listOf(Res.string.works, Res.string.collections, Res.string.likes)
                        val totals = listOf(profile.works, profile.collections, profile.liked)
                        Section.entries.forEachIndexed { i, item ->
                            val active = section == item
                            TextButton(onClick = { selection = i }, modifier = Modifier.weight(1f)
                                .semantics { selected = active }) {
                                val label = stringResource(titles[i])
                                Text(listOf("▦", "▣", "♡")[i] + " " + label + if (active) " · ${totals[i]}" else "",
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.error != null) {
                TextButton(onClick = { model.load(section, state.retryFirst) }) {
                    Text(stringResource(Res.string.page_error) + " · " + stringResource(Res.string.retry))
                }
            }
            key(section) {
                Box(Modifier.weight(1f).fillMaxWidth().then(if (mine) Modifier else Modifier.nestedScroll(scroll)),
                    contentAlignment = Alignment.Center) {
                    if (state.ids.isEmpty()) {
                        if (!state.loading && state.error == null) Text(stringResource(Res.string.nothing))
                    } else if (section == Section.ALBUMS) {
                        val rows = state.ids.mapNotNull { id -> data.albums.find { it.id == id } }
                        LazyVerticalGrid(GridCells.Fixed(1), state = grid, contentPadding = PaddingValues(margin)) {
                            items(rows, key = { it.id }) { row ->
                                Column(Modifier.clickable { album(row.id) }.padding(bottom = 20.dp)) {
                                    Cover(row.ids.map(data::preview), Modifier.fillMaxWidth().height(180.dp))
                                    Text((if (row.private) "🔒 " else "") + row.name,
                                        style = MaterialTheme.typography.titleLarge)
                                    Text(photoCount(row.ids.size))
                                }
                            }
                        }
                    } else {
                        PhotoGrid(state.ids.map(data::preview), grid, true, keys = state.ids) { photo(state.ids[it]) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Avatar(profile: Profile, compact: Boolean) {
    Surface(Modifier.size(if (compact) 36.dp else 80.dp), shape = RoundedCornerShape(if (compact) 50 else 25),
        color = MaterialTheme.colorScheme.primary) {
        Box(contentAlignment = Alignment.Center) {
            Text(profile.user.id, style = MaterialTheme.typography.headlineMedium)
        }
    }
}
