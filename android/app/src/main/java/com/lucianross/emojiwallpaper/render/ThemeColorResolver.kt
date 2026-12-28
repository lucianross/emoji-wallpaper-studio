package com.lucianross.emojiwallpaper.render

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import com.lucianross.emojiwallpaper.data.Presets
import com.lucianross.emojiwallpaper.model.ColorPalette
import com.lucianross.emojiwallpaper.model.ThemeMode
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import kotlin.math.max
import kotlin.math.min

data class ResolvedThemeRender(
    val effectivePalette: ColorPalette,
    val isDarkActive: Boolean,
    val brightnessFactor: Float
)

/**
 * Resolves Day / Night / Auto theme polarity, pairs preset or custom palettes
 * using perceived relative luminance (0.299R + 0.587G + 0.114B), and computes
 * the effective brightness factor.
 */
object ThemeColorResolver {

    fun isSystemDarkMode(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun resolve(config: WallpaperConfig, systemIsDark: Boolean): ResolvedThemeRender {
        val isDarkActive = when (config.themeMode) {
            ThemeMode.DAY -> false
            ThemeMode.NIGHT -> true
            ThemeMode.AUTO -> systemIsDark
        }
        var effectivePalette = resolvePaletteForPolarity(config.palette, isDarkActive)
        if (isDarkActive && config.amoledPureBlackEnabled) {
            effectivePalette = effectivePalette.copy(bg = "#000000")
        }
        val brightness = if (isDarkActive) config.darkBrightness.coerceIn(0.20f, 1.0f) else 1.0f
        return ResolvedThemeRender(
            effectivePalette = effectivePalette,
            isDarkActive = isDarkActive,
            brightnessFactor = brightness
        )
    }

    fun resolvePaletteForPolarity(palette: ColorPalette, targetDark: Boolean): ColorPalette {
        // 1. Check preset bidirectional pairing first
        val isKnownPreset = Presets.COLOR_PALETTES.any { it.id == palette.id }
        if (isKnownPreset) {
            val presetIsDark = palette.id in Presets.DARK_PALETTE_IDS
            if (presetIsDark == targetDark) {
                return palette
            }
            val pairedId = if (targetDark) {
                Presets.DAY_TO_NIGHT_PAIR[palette.id] ?: "midnight"
            } else {
                Presets.NIGHT_TO_DAY_PAIR[palette.id] ?: "sage-green"
            }
            return Presets.paletteById(pairedId)
        }

        // 2. Custom palette: detect polarity via perceived luminance
        val currentIsDark = isDarkColorHex(palette.bg)
        if (currentIsDark == targetDark) {
            return palette
        }

        return if (targetDark) {
            deriveDarkPalette(palette)
        } else {
            deriveLightPalette(palette)
        }
    }

    /**
     * Perceived luminance in [0.0, 1.0]: 0.299*R + 0.587*G + 0.114*B
     */
    fun computeLuminance(r: Int, g: Int, b: Int): Double {
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
    }

    fun isDarkColorHex(hex: String): Boolean {
        val rgb = parseHexRgb(hex) ?: return false
        return computeLuminance(rgb[0], rgb[1], rgb[2]) < 0.5
    }

    fun computeContrastRatio(bgHex: String, fgHex: String): Double {
        val bg = parseHexRgb(bgHex) ?: return 1.0
        val fg = parseHexRgb(fgHex) ?: return 1.0
        val l1 = relativeSrgbLuminance(bg[0], bg[1], bg[2])
        val l2 = relativeSrgbLuminance(fg[0], fg[1], fg[2])
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }

    fun deriveDarkPalette(source: ColorPalette): ColorPalette {
        val bgHsv = hexToHsv(source.bg, floatArrayOf(140f, 0.2f, 0.14f))
        val outHsv = hexToHsv(source.outline, floatArrayOf(140f, 0.3f, 0.78f))

        val darkBg = hsvToHex(bgHsv[0], (bgHsv[1] * 0.9f).coerceIn(0.08f, 0.45f), 0.14f)
        val brightOutline = hsvToHex(outHsv[0], (outHsv[1] * 0.75f).coerceIn(0.15f, 0.65f), 0.82f)
        return source.copy(bg = darkBg, outline = brightOutline)
    }

    fun deriveLightPalette(source: ColorPalette): ColorPalette {
        val bgHsv = hexToHsv(source.bg, floatArrayOf(140f, 0.15f, 0.88f))
        val outHsv = hexToHsv(source.outline, floatArrayOf(140f, 0.35f, 0.48f))

        val lightBg = hsvToHex(bgHsv[0], (bgHsv[1] * 0.65f).coerceIn(0.06f, 0.32f), 0.90f)
        val deepOutline = hsvToHex(outHsv[0], (outHsv[1] * 1.1f).coerceIn(0.25f, 0.70f), 0.46f)
        return source.copy(bg = lightBg, outline = deepOutline)
    }

    fun parseHexRgb(hex: String): IntArray? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return null
        return try {
            val r = clean.substring(0, 2).toInt(16)
            val g = clean.substring(2, 4).toInt(16)
            val b = clean.substring(4, 6).toInt(16)
            intArrayOf(r, g, b)
        } catch (_: Exception) {
            null
        }
    }

    fun rgbToHex(r: Int, g: Int, b: Int): String =
        String.format("#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    fun hexToHsv(hex: String, fallback: FloatArray = floatArrayOf(0f, 0f, 1f)): FloatArray {
        val rgb = parseHexRgb(hex) ?: return fallback
        val hsv = FloatArray(3)
        Color.RGBToHSV(rgb[0], rgb[1], rgb[2], hsv)
        return hsv
    }

    fun hsvToHex(hue: Float, sat: Float, value: Float): String {
        val argb = Color.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))
        return rgbToHex(Color.red(argb), Color.green(argb), Color.blue(argb))
    }

    private fun relativeSrgbLuminance(r: Int, g: Int, b: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }
}
