package com.song.framepick.feature.discovery

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.song.framepick.core.designsystem.Photo
import com.song.framepick.core.designsystem.margin
import com.song.framepick.domain.*
import com.song.framepick.feature.collection.AlbumCard
import com.song.framepick.feature.home.PhotoGrid
import com.song.framepick.feature.home.Timeline
import com.song.framepick.feature.preview
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.*

@Composable
internal fun Wallpapers(feed: Timeline, data: Library, close: () -> Unit, open: (String) -> Unit) {
    val state by feed.state.collectAsState()
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf(stringResource(Res.string.show_all), "iPhone", "Android", "Mac", "4K",
        stringResource(Res.string.wall_lock), "iPad")
    val icons = listOf(Res.drawable.wallpaper_size_selection_all, Res.drawable.wallpaper_size_selection_iphone,
        Res.drawable.wallpaper_size_selection_android, Res.drawable.wallpaper_size_selection_mac,
        Res.drawable.wallpaper_size_selection_4k, Res.drawable.wallpaper_size_selection_lock,
        Res.drawable.wallpaper_size_selection_ipad)
    val ids = remember(state.ids, selectedIndex, data.photos) {
        val device = Device.entries[selectedIndex]
        state.ids.filter { id -> data.photos[id]?.let { device.matches(it.width, it.height) } == true }
    }
    LaunchedEffect(Unit) { if (state.query != Query.Wallpaper) feed.load(Query.Wallpaper) }
    Column(Modifier.safeDrawingPadding()) {
        Heading(Res.string.wallpaper, close)
        val strip = rememberLazyListState()
        LaunchedEffect(selectedIndex) {
            if (strip.layoutInfo.visibleItemsInfo.none { it.index == selectedIndex }) strip.scrollToItem(selectedIndex)
        }
        LazyRow(state = strip, contentPadding = PaddingValues(horizontal = margin)) {
            itemsIndexed(icons) { i, icon ->
                Image(painterResource(icon), labels[i], Modifier.size(76.dp).semantics { selected = selectedIndex == i }
                    .clickable { selectedIndex = i }.padding(4.dp)
                    .background(if (selectedIndex == i) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                    .padding(6.dp))
            }
        }
        Options(labels, selectedIndex) { selectedIndex = it }
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.error != null) {
            TextButton({ feed.load(Query.Wallpaper, state.retryFirstPage) }) {
                Text(stringResource(Res.string.failed) + " · " + stringResource(Res.string.retry))
            }
        }
        key(selectedIndex) {
            val grid = rememberLazyGridState()
            val tail by remember { derivedStateOf { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 } }
            LaunchedEffect(tail, grid.canScrollBackward, state.next, state.loading) {
                if (grid.canScrollBackward && tail >= ids.size - 2 && state.error == null && !state.loading && state.next != null) {
                    feed.load(Query.Wallpaper)
                }
            }
            if (ids.isNotEmpty() && !grid.canScrollForward && !grid.canScrollBackward &&
                state.next != null && !state.loading && state.error == null) {
                TextButton({ feed.load(Query.Wallpaper) }) { Text(stringResource(Res.string.load_more)) }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (ids.isNotEmpty()) PhotoGrid(ids.map(data::preview), grid, true, ids) { open(ids[it]) }
                else if (!state.loading && state.error == null) {
                    if (state.next != null) TextButton({ feed.load(Query.Wallpaper) }) {
                        Text(stringResource(Res.string.load_more))
                    } else Text(stringResource(Res.string.no_wall))
                }
            }
        }
    }
}

@Composable
internal fun PublicCollections(model: DiscoveryModel, data: Library, close: () -> Unit, open: (String) -> Unit) {
    val state by model.shelf(Catalog.Public).collectAsState()
    val list = rememberLazyListState()
    val tail by remember { derivedStateOf { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 } }
    LaunchedEffect(tail, state.next, state.loading) {
        if (state.failure == null && state.next != null && tail >= state.rows.size - 3) model.load(Catalog.Public)
    }
    Column(Modifier.safeDrawingPadding()) {
        Heading(Res.string.collections, close)
        Row(Modifier.padding(horizontal = margin), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.public_intro), Modifier.weight(1f))
            TextButton({ model.load(Catalog.Public, true) }, enabled = !state.loading) {
                Text(stringResource(Res.string.refresh_page))
            }
        }
        Feedback(state) { model.load(Catalog.Public, state.retryFirst) }
        LazyColumn(state = list, contentPadding = PaddingValues(margin)) {
            itemsIndexed(state.rows, key = { _, row -> row.id }) { i, row ->
                val latest = data.albums.find { it.id == row.id } ?: row
                if (!latest.private) AlbumCard(latest, data, i, open)
            }
        }
    }
}

@Composable
private fun Feedback(state: Shelf, retry: () -> Unit) {
    when {
        state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        state.failure != null -> TextButton(retry) {
            Text(stringResource(Res.string.load_collection_error) + " · " + stringResource(Res.string.retry))
        }
        state.rows.isEmpty() && state.next == null -> Text(stringResource(Res.string.nothing), Modifier.padding(margin))
    }
}

@Composable
internal fun Explore(model: DiscoveryModel, data: Library, close: () -> Unit) {
    var popular by rememberSaveable { mutableStateOf(false) }
    val localList = rememberLazyListState()
    val results = rememberLazyListState()
    Column(Modifier.safeDrawingPadding()) {
        Heading(if (popular) Res.string.collections else Res.string.explore, close)
        Options(listOf(stringResource(Res.string.explore), stringResource(Res.string.popular)),
            if (popular) 1 else 0) { popular = it == 1 }
        if (popular) {
            LaunchedEffect(Unit) {
                model.groups.forEach { group ->
                    val state = model.shelf(group).value
                    if (state.next == 0 && state.failure == null) model.load(group)
                }
            }
            val groups = model.groups.map { model.shelf(it).collectAsState().value }
            LazyColumn(state = results, contentPadding = PaddingValues(margin)) {
                groups.forEachIndexed { i, state ->
                    item {
                        Text(stringResource(if (i == 0) Res.string.celebration else Res.string.colors_group),
                            Modifier.padding(vertical = 14.dp), style = MaterialTheme.typography.headlineSmall)
                        Feedback(state) { model.load(model.groups[i]) }
                    }
                    itemsIndexed(state.rows) { index, row -> AlbumCard(row, data, index) }
                }
            }
        } else LazyColumn(state = localList, contentPadding = PaddingValues(margin)) {
            items(2) { i ->
                Column(Modifier.padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(if (i == 0) Res.string.business_images else Res.string.tech_images),
                        style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(if (i == 0) Res.string.business_intro else Res.string.tech_intro))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(2) { Photo((i * 2 + it + 2) % 4, Modifier.weight(1f).height(175.dp)) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(if (i == 0) Res.string.office_tags else Res.string.phone_tags))
                        Text(stringResource(Res.string.more_topics))
                    }
                }
            }
        }
    }
}
