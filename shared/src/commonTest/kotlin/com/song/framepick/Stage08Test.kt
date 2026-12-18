package com.song.framepick

import com.song.framepick.data.mock.*
import com.song.framepick.domain.*
import com.song.framepick.feature.discovery.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlin.random.Random
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Stage08Test {
    private fun TestScope.store() = MockStore(TestDisk(), io = StandardTestDispatcher(testScheduler))

    @Test
    fun shopBannersAndQuantity() {
        val shop = ShopCatalog(Random(10))
        assertEquals(listOf(3, 3, 2, 1), Department.entries.map { shop.items(it).size })
        assertEquals(setOf(Department.HOME, Department.ALL), shop.banners.keys)
        assertEquals(ShopCatalog(Random(10)).banners, shop.banners)
        assertEquals(listOf(95, 45, 95), shop.products.map { it.dollars })
        assertEquals(1, shop.products.count { it.soldOut })
        listOf("", "-3", "0", "1.2", "2147483648").forEach { assertNull(quantity(it)) }
        assertEquals(1, quantity("1"))
        assertEquals(42, quantity("42"))
    }

    @Test
    fun deviceBoundaries() {
        assertEquals(7, Device.entries.size)
        for (device in Device.entries) {
            assertEquals(device == Device.ALL, device.matches(null, 100))
            assertEquals(device == Device.ALL, device.matches(100, null))
        }
        assertTrue(Device.IPHONE.matches(1170, 2535))
        assertTrue(Device.LOCK.matches(1170, 2535))
        assertTrue(Device.ANDROID.matches(10, 16))
        assertFalse(Device.ANDROID.matches(101, 100))
        assertTrue(Device.MAC.matches(3840, 2160))
        assertTrue(Device.IPAD.matches(4, 3))
        assertTrue(Device.UHD.matches(3840, 2160))
        listOf(3839 to 2160, 3840 to 2159, 3840 to 6144, 4000 to 4000).forEach { (w, h) ->
            assertFalse(Device.UHD.matches(w, h))
        }
    }

    @Test
    fun originalWallpaperPagesAndPublicPrivacy() = runTest {
        val repo = store()
        val a = repo.authorize("A")
        val model = DiscoveryModel(a, repo, repo, repo, Random(1), backgroundScope)
        val feed = model.wallpapers
        feed.load(Query.Wallpaper)
        runCurrent()
        assertEquals(30, feed.state.value.ids.size)
        assertEquals(30, feed.state.value.next)
        feed.load()
        runCurrent()
        assertEquals(40, feed.state.value.ids.distinct().size)
        assertNull(feed.state.value.next)
        model.load(Catalog.Public)
        runCurrent()
        val shelf = model.shelf(Catalog.Public)
        assertEquals(20, shelf.value.rows.size)
        model.load(Catalog.Public)
        runCurrent()
        assertTrue(shelf.value.rows.none { it.private || it.id == "C2" })
        assertTrue(shelf.value.rows.any { it.id == "C1" })
        assertEquals(21, shelf.value.rows.first().ids.size)
        assertNull(shelf.value.next)
        model.load(Catalog.Public, true)
        runCurrent()
        assertEquals(20, shelf.value.rows.size)
    }

    @Test
    fun independentSearchFailureAndRetry() = runTest {
        val repo = store()
        val a = repo.authorize("A")
        var offline = true
        val albums = object : CollectionRepository by repo {
            override suspend fun list(session: Session, catalog: Catalog, offset: Int): Page {
                if (offline && catalog == Catalog.Search("celebration")) throw Problem(Failure.OFFLINE)
                return repo.list(session, catalog, offset)
            }
        }
        val model = DiscoveryModel(a, repo, repo, albums, Random(5), backgroundScope)
        model.groups.forEach { model.load(it) }
        runCurrent()
        val failed = model.shelf(model.groups.first())
        val colors = model.shelf(model.groups.last())
        assertEquals(Failure.OFFLINE, failed.value.failure)
        assertEquals(3, colors.value.rows.size)
        val original = colors.value.rows
        offline = false
        model.load(model.groups.first())
        runCurrent()
        assertEquals(5, failed.value.rows.distinctBy { it.id }.size)
        assertTrue(failed.value.rows.all { it.name.startsWith("celebration") })
        assertEquals(original, colors.value.rows)
    }
}
