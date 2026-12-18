package com.song.framepick.app

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.toRoute
import com.song.framepick.domain.Library
import com.song.framepick.feature.discovery.*
import kotlinx.serialization.Serializable

@Serializable private data object TabRoot
@Serializable private data class ItemRoute(val id: String)
@Serializable private data class PublicAlbum(val id: String)
@Serializable private data class TabPhoto(val id: String)

@Composable
internal fun DiscoveryTabs(
    model: DiscoveryModel, data: Library, close: () -> Unit,
    album: @Composable (String, () -> Unit, (String) -> Unit) -> Unit,
    picture: @Composable (String, () -> Unit) -> Unit
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val holder = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            holder.SaveableStateProvider(selected) {
                val tab = selected
                val nav = rememberNavController()
                val up: () -> Unit = { nav.popBackStack() }
                val open: (String) -> Unit = { nav.navigate(TabPhoto(it)) }
                val reduced = com.song.framepick.core.designsystem.reducedMotion.current
                NavHost(nav, startDestination = TabRoot,
                    enterTransition = { fadeIn(androidx.compose.animation.core.tween(if (reduced) 0 else 200)) },
                    exitTransition = { fadeOut(androidx.compose.animation.core.tween(if (reduced) 0 else 160)) }) {
                    composable<TabRoot> {
                        when (tab) {
                            0 -> Shop(model.shop, close) { nav.navigate(ItemRoute(it)) }
                            1 -> Wallpapers(model.wallpapers, data, close, open)
                            2 -> PublicCollections(model, data, close) { nav.navigate(PublicAlbum(it)) }
                            3 -> Explore(model, data, close)
                        }
                    }
                    composable<ItemRoute> { entry ->
                        val id = entry.toRoute<ItemRoute>().id
                        ProductDetail(model.shop.products.first { it.id == id }, up)
                    }
                    composable<PublicAlbum> { album(it.toRoute<PublicAlbum>().id, up, open) }
                    composable<TabPhoto> { picture(it.toRoute<TabPhoto>().id, up) }
                }
            }
        }
        DiscoveryBar(selected) { selected = it }
    }
}
