package com.lucianross.emojiwallpaper.render

import com.lucianross.emojiwallpaper.model.DriftDirectionMode
import com.lucianross.emojiwallpaper.model.PatternType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DriftMotionControllerTest {

    @Test
    fun fixedAngleZeroMovesRightAndNinetyMovesDown() {
        val controller = DriftMotionController()
        val right = controller.step(1.0, 0.5f, 0f, DriftDirectionMode.FIXED_ANGLE, PatternType.MOSAIC, false)
        assertTrue(right.x > 0f)
        assertEquals(0f, right.y, 0.01f)

        controller.reset()
        val down = controller.step(1.0, 0.5f, 90f, DriftDirectionMode.FIXED_ANGLE, PatternType.MOSAIC, false)
        assertEquals(0f, down.x, 0.01f)
        assertTrue(down.y > 0f)
    }

    @Test
    fun breathingModeStaysWithinBoundedRange() {
        val controller = DriftMotionController()
        for (i in 0..300) {
            val offset = controller.step(0.05, 0.8f, 0f, DriftDirectionMode.BREATHING, PatternType.LOTUS, false)
            assertTrue(offset.x in -165f..165f)
            assertTrue(offset.y in -165f..165f)
        }
    }
}
