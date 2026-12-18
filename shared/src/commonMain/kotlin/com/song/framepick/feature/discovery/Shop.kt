package com.song.framepick.feature.discovery

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.song.framepick.core.designsystem.*
import com.song.framepick.domain.*
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.*

@Composable
internal fun DiscoveryBar(active: Int, select: (Int) -> Unit) {
    val icons = listOf(Res.drawable.tabbar_shop, Res.drawable.tabbar_wallpaper,
        Res.drawable.tabbar_collection, Res.drawable.tabbar_explore)
    val filled = listOf(Res.drawable.tabbar_shop_selected, Res.drawable.tabbar_wallpaper_selected,
        Res.drawable.tabbar_collection_selected, Res.drawable.tabbar_explore_selected)
    val labels = listOf(Res.string.shop, Res.string.wallpaper, Res.string.collections, Res.string.explore)
    Row(Modifier.navigationBarsPadding().fillMaxWidth().height(78.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.fillMaxWidth(.75f)) {
            labels.forEachIndexed { i, label ->
                IconButton({ select(i) }, Modifier.weight(1f).semantics { role = Role.Tab; selected = active == i }) {
                    Icon(painterResource(if (active == i) filled[i] else icons[i]), stringResource(label),
                        Modifier.size(25.dp), tint = if (active == i) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline)
                }
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.size(58.dp).rotate(45f).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center) {
                Box(Modifier.size(50.dp).background(MaterialTheme.colorScheme.primary).rotate(-45f)) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimary) {
                        Action(Symbol.ADD, Res.string.plus, false) {}
                    }
                }
            }
        }
    }
}

@Composable
internal fun Heading(title: StringResource, close: () -> Unit, back: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Action(if (back) Symbol.BACK else Symbol.CLOSE, if (back) Res.string.back else Res.string.close, run = close)
        Text(stringResource(title), style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
internal fun Options(labels: List<String>, active: Int, select: (Int) -> Unit) {
    val strip = rememberLazyListState()
    LaunchedEffect(active) {
        val layout = strip.layoutInfo
        val item = layout.visibleItemsInfo.find { it.index == active }
        if (item == null || item.offset < 0 || item.offset + item.size > layout.viewportEndOffset) {
            strip.scrollToItem(active)
        }
    }
    LazyRow(state = strip, contentPadding = PaddingValues(horizontal = 6.dp)) {
        itemsIndexed(labels) { i, label ->
            TextButton({ select(i) }, Modifier.semantics { selected = active == i }) {
                Text(label, color = if (active == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            }
        }
    }
}

private val Product.cover get() = when (id) {
    "sweatshirt" -> Res.drawable.store_home_list_item_a
    "inspish" -> Res.drawable.store_home_list_item_b
    else -> Res.drawable.store_home_banner_item
}
private val Product.price get() = "$" + dollars + ".00"

@Composable
internal fun Shop(catalog: ShopCatalog, close: () -> Unit, open: (String) -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val department = Department.entries[index]
    Column(Modifier.safeDrawingPadding()) {
        Heading(Res.string.shop, close)
        Options(listOf(Res.string.shop_home, Res.string.shop_all, Res.string.official, Res.string.community)
            .map { stringResource(it) }, index) { index = it }
        key(index) {
            LazyColumn(contentPadding = PaddingValues(margin), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                catalog.banners[department]?.let { product ->
                    item {
                        Column(Modifier.clickable { open(product.id) }) {
                            Image(painterResource(product.cover), null, Modifier.fillMaxWidth().height(210.dp),
                                contentScale = ContentScale.Crop)
                            Text(stringResource(if (product.soldOut) Res.string.sold_out else Res.string.available),
                                Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.tertiary)
                            Text(product.title + "  " + product.price, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                item { Text(stringResource(Res.string.featured), style = MaterialTheme.typography.headlineSmall) }
                itemsIndexed(catalog.items(department)) { i, product ->
                    Row(Modifier.fillMaxWidth().clickable { open(product.id) },
                        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        val art: @Composable () -> Unit = {
                            Image(painterResource(product.cover), null, Modifier.weight(1f).height(186.dp),
                                contentScale = ContentScale.Crop)
                        }
                        if (i % 2 == 0) art()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(product.title, style = MaterialTheme.typography.titleLarge)
                            Text(product.author, style = MaterialTheme.typography.bodySmall)
                            Text(product.price)
                            if (product.soldOut) Text(stringResource(Res.string.sold_out))
                        }
                        if (i % 2 == 1) art()
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProductDetail(product: Product, up: () -> Unit) {
    var size by rememberSaveable { mutableIntStateOf(0) }
    var count by rememberSaveable { mutableIntStateOf(1) }
    var draft by rememberSaveable { mutableStateOf("1") }
    fun setCount(value: Int) {
        count = value
        draft = value.toString()
    }
    val images = listOf(Res.drawable.store_details_item_a_image_1, Res.drawable.store_details_item_a_image_2,
        Res.drawable.store_details_item_a_image_3, Res.drawable.store_details_item_a_image_4)
    Column(Modifier.safeDrawingPadding()) {
        Heading(Res.string.shop, up, true)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(margin),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(product.title, style = MaterialTheme.typography.headlineMedium)
            Text(product.author)
            Image(painterResource(images.first()), null, Modifier.fillMaxWidth().height(260.dp), contentScale = ContentScale.Crop)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                images.drop(1).forEach {
                    Image(painterResource(it), null, Modifier.weight(1f).aspectRatio(1f), contentScale = ContentScale.Crop)
                }
            }
            Text(product.name, style = MaterialTheme.typography.titleLarge)
            Text(product.price)
            Text(stringResource(Res.string.shop_desc))
            Text(stringResource(Res.string.size_label))
            Options(listOf("XS", "S", "M", "L", "XL"), size) { size = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Action(Symbol.MINUS, Res.string.decrease_quantity, count > 1) { setCount(count - 1) }
                OutlinedTextField(draft, { input ->
                    if (input.isEmpty()) draft = "" else quantity(input)?.let { setCount(it) }
                }, Modifier.weight(1f).onFocusChanged { if (!it.isFocused) draft = count.toString() },
                    singleLine = true, label = { Text(stringResource(Res.string.quantity)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Action(Symbol.ADD, Res.string.increase_quantity, count < Int.MAX_VALUE) { setCount(count + 1) }
            }
            Button({}, Modifier.fillMaxWidth(), enabled = false) {
                Text(stringResource(if (product.soldOut) Res.string.sold_out else Res.string.cart_demo))
            }
        }
    }
}
