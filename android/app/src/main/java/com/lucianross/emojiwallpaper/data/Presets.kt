package com.lucianross.emojiwallpaper.data

import com.lucianross.emojiwallpaper.model.ColorPalette
import com.lucianross.emojiwallpaper.model.EmojiItem
import com.lucianross.emojiwallpaper.model.EmojiStyle
import com.lucianross.emojiwallpaper.model.PatternType

data class EmojiCategory(
    val name: String,
    val icon: String,
    val emojis: List<String>
)

data class PresetCombination(
    val name: String,
    val emojis: List<String>,
    val pattern: PatternType,
    val scale: Float,
    val paletteId: String
) {
    fun toEmojiItems(style: EmojiStyle = EmojiStyle.OUTLINE): List<EmojiItem> =
        emojis.mapIndexed { idx, ch -> EmojiItem("${ch}_$idx", ch, style) }
}

object Presets {
    val COLOR_PALETTES: List<ColorPalette> = listOf(
        ColorPalette("sage-green", "Sage Green", "#B4CAB8", "#76987F"),
        ColorPalette("lavender", "Lavender", "#E3DCF5", "#78609F"),
        ColorPalette("sand", "Sand", "#F0E5D8", "#8D745E"),
        ColorPalette("slate-blue", "Slate Blue", "#CDD7E5", "#4D6789"),
        ColorPalette("peach-coral", "Peach Coral", "#FBDCD2", "#BC5E47"),
        ColorPalette("butter-yellow", "Butter", "#FDF1CD", "#927725"),
        ColorPalette("mint-fresh", "Mint", "#CEEFE6", "#3B7E72"),
        ColorPalette("plum-berry", "Plum Berry", "#F0D5E7", "#8E4B7C"),
        ColorPalette("fog-charcoal", "Charcoal", "#E2E4EC", "#3A3D46"),
        ColorPalette("terracotta", "Terracotta", "#F3D2C4", "#9A4C32"),
        ColorPalette("rose-quartz", "Rose Quartz", "#F7D6E0", "#9E4B68"),
        ColorPalette("sky-blue", "Sky Blue", "#D3E7FA", "#3D6F9E"),
        // Dark mode pairs
        ColorPalette("midnight", "Midnight", "#1A1E29", "#8CA5D8"),
        ColorPalette("obsidian", "Obsidian", "#1F2024", "#CACBD6"),
        ColorPalette("deep-pine", "Deep Pine", "#17251D", "#88C096"),
        ColorPalette("espresso", "Espresso", "#271D18", "#D6A581")
    )

    val DARK_PALETTE_IDS: Set<String> = setOf("midnight", "obsidian", "deep-pine", "espresso")

    /**
     * Bidirectional Day <-> Night pairing map for all 16 presets.
     */
    val DAY_TO_NIGHT_PAIR: Map<String, String> = mapOf(
        "sage-green" to "deep-pine",
        "mint-fresh" to "deep-pine",
        "lavender" to "midnight",
        "slate-blue" to "midnight",
        "sky-blue" to "midnight",
        "sand" to "espresso",
        "peach-coral" to "espresso",
        "terracotta" to "espresso",
        "butter-yellow" to "espresso",
        "plum-berry" to "obsidian",
        "rose-quartz" to "obsidian",
        "fog-charcoal" to "obsidian"
    )

    val NIGHT_TO_DAY_PAIR: Map<String, String> = mapOf(
        "deep-pine" to "sage-green",
        "midnight" to "lavender",
        "espresso" to "sand",
        "obsidian" to "fog-charcoal"
    )

    val EMOJI_CATEGORIES: List<EmojiCategory> = listOf(
        EmojiCategory(
            name = "Smileys",
            icon = "😀",
            emojis = listOf("😀", "😎", "🥹", "🥳", "🤩", "😇", "🤠", "😴", "🤓", "🤖", "👻", "👽", "👾", "🎃")
        ),
        EmojiCategory(
            name = "Nature & Animals",
            icon = "🦊",
            emojis = listOf("🦊", "🌿", "🌸", "🐱", "🐶", "🐻", "🐼", "🦁", "🐸", "🦋", "🐝", "🍄", "🌻", "🌵")
        ),
        EmojiCategory(
            name = "Food & Drink",
            icon = "☕",
            emojis = listOf("☕", "🍕", "🥑", "🍣", "🍦", "🍩", "🍓", "🍒", "🥐", "🍔", "🌮", "🧋", "🍿", "🍇")
        ),
        EmojiCategory(
            name = "Activities & Vibe",
            icon = "✨",
            emojis = listOf("✨", "🚀", "⚡", "🎮", "🎨", "🎵", "📚", "💡", "🔮", "💎", "🧭", "🛸", "🎯", "🏆")
        ),
        EmojiCategory(
            name = "Symbols & Sky",
            icon = "❤️",
            emojis = listOf("❤️", "💫", "🌙", "☀️", "☁️", "🌊", "🔥", "🌈", "🍀", "🪐", "🕊️", "⚓", "🧿", "⭐")
        )
    )

    val ALL_EMOJIS: List<String> = EMOJI_CATEGORIES.flatMap { it.emojis }

    val PRESET_COMBINATIONS: List<PresetCombination> = listOf(
        PresetCombination("Pixel Botanic", listOf("🦊", "🌿", "☕", "✨"), PatternType.MOSAIC, 1.0f, "sage-green"),
        PresetCombination("Cozy Morning", listOf("☕", "🥐", "✨", "🌸"), PatternType.LOTUS, 1.0f, "sand"),
        PresetCombination("Cosmic Drift", listOf("🚀", "🪐", "🛸", "✨"), PatternType.BLOOM, 1.15f, "midnight"),
        PresetCombination("Lavender Dreams", listOf("🦋", "🌸", "✨", "🌙"), PatternType.PRISM, 1.0f, "lavender"),
        PresetCombination("Retro Arcade", listOf("👾", "🎮", "⚡", "🤖"), PatternType.STACKS, 1.0f, "slate-blue"),
        PresetCombination("Floating Meadow", listOf("🍄", "🌿", "🌼", "🐞"), PatternType.SCATTER, 1.0f, "sage-green"),
        PresetCombination("Starlight Galaxy", listOf("✨", "🪐", "🌙", "🚀"), PatternType.CONSTELLATION, 1.1f, "midnight"),
        PresetCombination("Convex Lens", listOf("🦊", "🌸", "☕", "✨"), PatternType.CONVEX, 1.0f, "rose-quartz"),
        PresetCombination("Concave Lens", listOf("🚀", "🌙", "⚡", "💎"), PatternType.CONCAVE, 1.0f, "midnight")
    )

    fun paletteById(id: String): ColorPalette =
        COLOR_PALETTES.firstOrNull { it.id == id } ?: COLOR_PALETTES.first()
}
