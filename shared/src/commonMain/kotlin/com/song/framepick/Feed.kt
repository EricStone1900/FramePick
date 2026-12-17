package com.song.framepick

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import framepick.shared.generated.resources.*
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

internal fun span(index: Int) = if (index % 4 in 1..2) 1 else 2

@Composable
internal fun PhotoGrid(
    photos: List<Int>, state: LazyGridState, stagger: Boolean, open: (Int) -> Unit
) {
    LazyVerticalGrid(GridCells.Fixed(2), state = state,
        contentPadding = PaddingValues(bottom = 100.dp), modifier = Modifier.fillMaxSize()) {
        items(photos.size, span = { GridItemSpan(if (stagger) 1 else span(it)) }) { index ->
            val shift = if (stagger && index % 2 == 1) 37.dp else 0.dp
            val id = photos[index]
            Photo(id, Modifier.offset(y = shift).fillMaxWidth().height(if (stagger) 296.dp else 300.dp)) {
                open(id)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Feed(state: LazyGridState, failed: Boolean, menu: () -> Unit, retry: () -> Unit,
                  refreshed: () -> Unit, open: (Int) -> Unit) {
    var segment by rememberSaveable { mutableIntStateOf(1) }
    var query by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var loading by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(failed) {
        if (failed) loading = true
        else if (loading) {
            delay(350)
            loading = false
        }
    }
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val threshold = with(LocalDensity.current) { 50.dp.roundToPx() }
    val collapsed by remember(state, threshold) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset >= threshold }
    }
    var focused by remember { mutableStateOf(false) }
    val compact = collapsed || search || focused || query.isNotEmpty()
    val labels = titles.map { stringResource(it) }
    val options = listOf(Res.string.popular, Res.string.latest, Res.string.business, Res.string.tech)
    val photos = when (segment) {
        0 -> listOf(1, 3, 0, 2)
        2 -> listOf(2, 3)
        3 -> listOf(0, 1)
        else -> samples.indices.filter { labels[it].contains(query, ignoreCase = true) }
    }
    fun select(index: Int, keyword: String = "") {
        segment = index
        draft = keyword
        query = keyword
        search = false
        focus.clearFocus()
        state.requestScrollToItem(0)
    }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(650)
            refreshing = false
            refreshed()
        }
    }
    Column {
        Column(Modifier.fillMaxWidth().animateContentSize(tween(if (reducedMotion.current) 0 else transitionMillis))) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Action(Symbol.MENU, Res.string.menu) { focus.clearFocus(); menu() }
                if (!compact) {
                    Spacer(Modifier.weight(1f))
                    Action(Symbol.SEARCH, Res.string.search) { search = true }
                } else {
                    TextField(draft, { draft = it }, singleLine = true,
                        modifier = Modifier.weight(1f).focusRequester(requester).onFocusChanged { focused = it.isFocused },
                        placeholder = { Text(stringResource(Res.string.search)) },
                        shape = RoundedCornerShape(6.dp),
                        colors = TextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            val term = draft.trim()
                            select(if (term.isEmpty()) 1 else -1, term)
                        }),
                        trailingIcon = { Action(Symbol.CLOSE, Res.string.clear) { select(1) } })
                    LaunchedEffect(search) { if (search) requester.requestFocus() }
                }
            }
            if (!compact) {
                Column(Modifier.padding(horizontal = margin, vertical = 20.dp)) {
                    Text(stringResource(Res.string.brand), style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(Res.string.intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp)) {
                options.take(if (compact || segment > 1) 4 else 2).forEachIndexed { i, title ->
                    val active = segment == i
                    Box(Modifier.selectable(active, role = Role.Tab, onClick = { select(i) })
                        .heightIn(min = touch).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(title), Modifier.padding(vertical = 14.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        if (active) HorizontalDivider(Modifier.align(Alignment.BottomCenter).width(28.dp),
                            thickness = 3.dp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        when {
            failed -> Notice(stringResource(Res.string.failed), stringResource(Res.string.retry), retry)
            loading -> Box(Modifier.fillMaxWidth().height(300.dp).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(stringResource(Res.string.loading))
                }
            }
            photos.isEmpty() -> Notice(stringResource(Res.string.empty), stringResource(Res.string.clear)) { select(1) }
            else -> PullToRefreshBox(refreshing, {
                if (!refreshing && !state.canScrollBackward) refreshing = true
            }, Modifier.fillMaxSize()) {
                PhotoGrid(List(16) { photos[it % photos.size] }, state, false, open)
            }
        }
    }
}

@Composable
private fun Notice(label: String, action: String, click: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label)
        TextButton(onClick = click) { Text(action) }
    }
}
