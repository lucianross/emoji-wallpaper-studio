package com.lucianross.emojiwallpaper.render

import com.lucianross.emojiwallpaper.data.Presets
import com.lucianross.emojiwallpaper.model.ThemeMode
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorResolverTest {

    @Test
    fun presetDayNightPairingResolvesCorrectly() {
        val sage = Presets.paletteById("sage-green")
        val resolvedNight = ThemeColorResolver.resolvePaletteForPolarity(sage, targetDark = true)
        assertEquals("deep-pine", resolvedNight.id)

        val resolvedDay = ThemeColorResolver.resolvePaletteForPolarity(resolvedNight, targetDark = false)
        assertEquals("sage-green", resolvedDay.id)
    }

    @Test
    fun luminanceAndDarkDetectionWorkAccurately() {
        assertFalse(ThemeColorResolver.isDarkColorHex("#FFFFFF"))
        assertFalse(ThemeColorResolver.isDarkColorHex("#B4CAB8"))
        assertTrue(ThemeColorResolver.isDarkColorHex("#1A1E29"))
        assertTrue(ThemeColorResolver.isDarkColorHex("#000000"))
    }

    @Test
    fun autoModeFollowsSystemDarkAndAppliesDarkBrightness() {
        val config = WallpaperConfig(
            palette = Presets.paletteById("lavender"),
            themeMode = ThemeMode.AUTO,
            darkBrightness = 0.65f
        )

        val dayRender = ThemeColorResolver.resolve(config, systemIsDark = false)
        assertFalse(dayRender.isDarkActive)
        assertEquals("lavender", dayRender.effectivePalette.id)
        assertEquals(1.0f, dayRender.brightnessFactor, 0.001f)

        val nightRender = ThemeColorResolver.resolve(config, systemIsDark = true)
        assertTrue(nightRender.isDarkActive)
        assertEquals("midnight", nightRender.effectivePalette.id)
        assertEquals(0.65f, nightRender.brightnessFactor, 0.001f)
    }
}
