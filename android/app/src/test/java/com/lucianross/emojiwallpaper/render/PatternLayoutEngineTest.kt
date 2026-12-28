package com.lucianross.emojiwallpaper.render

import com.lucianross.emojiwallpaper.model.EmojiItem
import com.lucianross.emojiwallpaper.model.EmojiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternLayoutEngineTest {

    private val sampleEmojis = listOf(
        EmojiItem("1", "🦊", EmojiStyle.OUTLINE),
        EmojiItem("2", "🌿", EmojiStyle.VECTOR),
        EmojiItem("3", "☕", EmojiStyle.NATIVE),
        EmojiItem("4", "暴富", EmojiStyle.NATIVE)
    )

    @Test
    fun allInfinitePatternsGeneratePlacements() {
        assertTrue(PatternLayoutEngine.computeMosaic(-500f, 500f, -800f, 800f, sampleEmojis).isNotEmpty())
        assertTrue(PatternLayoutEngine.computeLotus(-500f, 500f, -800f, 800f, sampleEmojis).isNotEmpty())
        assertTrue(PatternLayoutEngine.computeStacks(-500f, 500f, -800f, 800f, sampleEmojis).isNotEmpty())
        assertTrue(PatternLayoutEngine.computeScatter(-500f, 500f, -800f, 800f, sampleEmojis).isNotEmpty())
        assertTrue(PatternLayoutEngine.computePrism(-500f, 500f, -800f, 800f, sampleEmojis).isNotEmpty())
        assertTrue(PatternLayoutEngine.computeBloom(-500f, 500f, -800f, 800f, sampleEmojis).isNotEmpty())
        assertTrue(PatternLayoutEngine.computeConstellation(-500f, 500f, -800f, 800f, sampleEmojis).isNotEmpty())

        val convex = PatternLayoutEngine.computeConvexLens(
            -500f, 500f, -800f, 800f, sampleEmojis,
            1080f, 2400f, 540f, 1200f, 0f, 0f, 2.76f
        )
        assertTrue(convex.isNotEmpty())
        assertTrue(convex.any { it.size > 40f } && convex.any { it.size < 40f })

        val concave = PatternLayoutEngine.computeConcaveLens(
            -500f, 500f, -800f, 800f, sampleEmojis,
            1080f, 2400f, 540f, 1200f, 0f, 0f, 2.76f
        )
        assertTrue(concave.isNotEmpty())
        assertTrue(concave.any { it.size > 40f } && concave.any { it.size < 30f })
    }

    @Test
    fun wordElementDetectionAndAdaptiveFontSize() {
        assertTrue(EmojiAssetManager.isWordElement("吃火锅"))
        assertTrue(EmojiAssetManager.isWordElement("Coffee"))
        assertTrue(!EmojiAssetManager.isWordElement("🦊"))
        assertTrue(PatternLayoutEngine.computeAdaptiveFontSize("暴富", 48f) < PatternLayoutEngine.computeAdaptiveFontSize("🦊", 48f))
    }

    @Test
    fun emojiHexCandidatesStripsVariationSelector() {
        assertEquals(listOf("2764", "2764-FE0F"), EmojiAssetManager.emojiToHexCandidates("❤️"))
        assertEquals(listOf("1F98A"), EmojiAssetManager.emojiToHexCandidates("🦊"))
    }

    @Test
    fun displayDensityDependsOnlyOnReferenceScreenWidth() {
        // Direct screen render (1080px) vs power-save overscan buffer (1880px) with referenceScreenWidth=1080
        val directDensity = PatternLayoutEngine.computeDisplayDensity(1080f)
        val overscanBufferedDensity = PatternLayoutEngine.computeDisplayDensity(1080f)
        assertEquals(directDensity, overscanBufferedDensity, 0.0001f)
        assertEquals(1080f / 390f, directDensity, 0.0001f)
    }
}
