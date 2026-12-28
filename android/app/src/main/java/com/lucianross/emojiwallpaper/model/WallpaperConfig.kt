package com.lucianross.emojiwallpaper.model

import kotlinx.serialization.Serializable

@Serializable
enum class PatternType(val id: String, val displayName: String) {
    MOSAIC("mosaic", "Mosaic"),
    LOTUS("lotus", "Lotus"),
    BLOOM("bloom", "Bloom"),
    STACKS("stacks", "Stacks"),
    PRISM("prism", "Prism"),
    SCATTER("scatter", "Scatter"),
    CONSTELLATION("constellation", "Constellation"),
    CONVEX("convex", "Convex 凸镜"),
    CONCAVE("concave", "Concave 凹镜");

    companion object {
        fun fromId(id: String): PatternType =
            entries.firstOrNull { it.id == id } ?: MOSAIC
    }
}

@Serializable
enum class EmojiStyle(val id: String, val displayName: String) {
    OUTLINE("outline", "线条化"),
    VECTOR("vector", "半线条"),
    NATIVE("native", "原图")
}

@Serializable
data class EmojiItem(
    val id: String,
    val char: String,
    val style: EmojiStyle = EmojiStyle.OUTLINE
)

@Serializable
data class ViewportOffset(
    val x: Float = 0f,
    val y: Float = 0f
)

@Serializable
enum class DriftDirectionMode(val id: String, val displayName: String) {
    FIXED_ANGLE("fixed_angle", "定向巡航"),
    BREATHING("breathing", "自由呼吸")
}

@Serializable
enum class ThemeMode(val id: String, val displayName: String) {
    DAY("day", "白天"),
    NIGHT("night", "黑夜"),
    AUTO("auto", "自适应")
}

@Serializable
data class ColorPalette(
    val id: String,
    val name: String,
    val bg: String,
    val outline: String
)

@Serializable
data class WallpaperConfig(
    val emojis: List<EmojiItem> = listOf(
        EmojiItem("1", "🎈", EmojiStyle.VECTOR),
        EmojiItem("2", "🧁", EmojiStyle.VECTOR),
        EmojiItem("3", "🌲", EmojiStyle.VECTOR),
        EmojiItem("4", "🍦", EmojiStyle.VECTOR)
    ),
    val pattern: PatternType = PatternType.MOSAIC,
    val scale: Float = 1.0f,
    val viewportOffset: ViewportOffset = ViewportOffset(0f, 0f),
    val palette: ColorPalette = ColorPalette(
        id = "mint-fresh",
        name = "Mint",
        bg = "#CEEFE6",
        outline = "#3B7E72"
    ),
    val driftSpeed: Float = 0.25f,
    val driftAngleDeg: Float = 45f,
    val driftDirectionMode: DriftDirectionMode = DriftDirectionMode.FIXED_ANGLE,
    val parallaxEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val darkBrightness: Float = 0.75f, // 0.20f .. 1.00f
    val targetFps: Int = 24, // 12, 24, 30, 60
    val lowBatteryFreezeEnabled: Boolean = true,
    val lowBatteryThreshold: Int = 20, // 15, 20, 30
    val thermalThrottleEnabled: Boolean = true,
    val renderPowerSaveEnabled: Boolean = true,
    val lockscreenLowFpsEnabled: Boolean = true,
    val amoledPureBlackEnabled: Boolean = false,
    val uiScale: Float = 1.00f, // 0.70f .. 1.15f
    val language: String = "" // "" = auto-detect system locale; EN/ZH-S/ZH-T/ES/JA/KO/FR
)
