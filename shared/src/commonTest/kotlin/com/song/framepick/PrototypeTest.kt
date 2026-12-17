package com.song.framepick

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.*
import com.song.framepick.feature.home.span
import com.song.framepick.feature.photo.Zoom
import com.song.framepick.feature.collection.Panel
import com.song.framepick.data.mock.MockStore
import kotlinx.coroutines.test.runTest

class PrototypeTest {
    private val viewport = Size(200f, 200f)
    private val image = Size(200f, 100f)
    private val center = Offset(100f, 100f)

    @Test
    fun zoomClampsAndResets() {
        val zoom = Zoom().change(viewport, image, center, Offset(999f, -999f), 20f)
        assertEquals(Zoom(10f, Offset(900f, -400f)), zoom)
        assertEquals(Zoom(), zoom.change(viewport, image, center, Offset.Zero, .01f))
    }

    @Test
    fun zoomKeepsFocalPointAndCentersShortAxis() {
        val zoom = Zoom().change(viewport, image, Offset(75f, 88f), Offset.Zero, 2f)
        assertEquals(Offset(25f, 0f), zoom.offset)
    }

    @Test
    fun closeOnePanelAtATime() {
        assertEquals(Panel.PICK, Panel.CREATE.back())
        assertEquals(Panel.CLOSED, Panel.PICK.back())
    }

    @Test
    fun newAlbumIsEmptyUntilSelected() = runTest {
        val store = MockStore(TestDisk())
        val s = store.authorize("A")
        val id = store.create(s, "one", "Lake", "", true)
        val album = store.get(s, id)
        assertTrue(album.ids.isEmpty())
        store.member(s, id, "P", true)
        assertEquals(listOf("P"), store.get(s, id).ids)
        store.member(s, id, "P", false)
        assertEquals(album, store.get(s, id))
    }

    @Test
    fun mosaicRepeats() {
        assertEquals(listOf(2,1,1,2,2,1,1,2), (0..7).map(::span))
    }
}
