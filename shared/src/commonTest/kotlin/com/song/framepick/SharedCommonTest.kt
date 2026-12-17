package com.song.framepick

import kotlin.test.Test
import kotlin.test.assertEquals

class SharedCommonTest {

    @Test
    fun daylightSwitchesToDusk() {
        assertEquals(Scene.DUSK, Scene.DAYLIGHT.toggle())
    }

    @Test
    fun secondTapRestoresDaylight() {
        assertEquals(Scene.DAYLIGHT, Scene.DAYLIGHT.toggle().toggle())
    }
}
