package com.lucianross.emojiwallpaper.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import com.caverock.androidsvg.SVG
import com.lucianross.emojiwallpaper.model.EmojiItem
import com.lucianross.emojiwallpaper.model.EmojiStyle
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Manages OpenMoji monochrome (outline) & color (vector) SVG fetching,
 * local/disk caching, and outline recoloring.
 */
class EmojiAssetManager(private val context: Context) {

    private val monoCacheDir = File(context.cacheDir, "openmoji_svg").apply { mkdirs() }
    private val colorCacheDir = File(context.cacheDir, "openmoji_color_svg").apply { mkdirs() }
    private val rawSvgMemoryCache = ConcurrentHashMap<String, String>()
    private val pendingFetches = ConcurrentHashMap<String, Boolean>()

    // Cache rendered bitmaps: key = "${style}_${hex}_${outlineHex}_${bucketSize}"
    private val bitmapCache = object : LruCache<String, Bitmap>(160) {}

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    private val executor: ExecutorService = Executors.newFixedThreadPool(4)

    fun getBitmapForItem(
        item: EmojiItem,
        outlineHex: String,
        targetSizePx: Int,
        onAssetReady: (() -> Unit)? = null
    ): Bitmap? {
        if (item.style == EmojiStyle.NATIVE || isWordElement(item.char)) {
            return null
        }

        val candidates = emojiToHexCandidates(item.char)
        if (candidates.isEmpty()) return null

        val primaryKey = candidates[0]
        val bucketSize = ((targetSizePx.coerceIn(24, 512) + 31) / 32) * 32
        val isColor = item.style == EmojiStyle.VECTOR
        val cacheKey = if (isColor) {
            "color_${primaryKey}_$bucketSize"
        } else {
            "mono_${primaryKey}_${outlineHex.lowercase()}_$bucketSize"
        }

        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        val rawSvg = getRawSvgSync(primaryKey, candidates, isColor, onAssetReady) ?: return null
        return try {
            val svgText = if (isColor) rawSvg else recolorSvgString(rawSvg, outlineHex)
            val svg = SVG.getFromString(svgText)
            svg.setDocumentWidth("100%")
            svg.setDocumentHeight("100%")

            val bmp = Bitmap.createBitmap(bucketSize, bucketSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            svg.renderToCanvas(canvas)
            bitmapCache.put(cacheKey, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun precacheEmojis(emojis: List<EmojiItem>, outlineHex: String, onAssetReady: () -> Unit) {
        emojis.forEach { item ->
            if (item.style == EmojiStyle.NATIVE || isWordElement(item.char)) return@forEach
            val candidates = emojiToHexCandidates(item.char)
            if (candidates.isEmpty()) return@forEach

            val primaryKey = candidates[0]
            val isColor = item.style == EmojiStyle.VECTOR
            val memKey = if (isColor) "color_$primaryKey" else "mono_$primaryKey"
            if (rawSvgMemoryCache.containsKey(memKey)) return@forEach

            val diskFile = File(if (isColor) colorCacheDir else monoCacheDir, "$primaryKey.svg")
            if (diskFile.exists()) {
                rawSvgMemoryCache[memKey] = diskFile.readText()
                onAssetReady()
                return@forEach
            }

            if (pendingFetches.putIfAbsent(memKey, true) == null) {
                executor.execute {
                    try {
                        val fetched = fetchFromAssetsOrNetwork(candidates, isColor)
                        if (fetched != null) {
                            rawSvgMemoryCache[memKey] = fetched
                            diskFile.writeText(fetched)
                            onAssetReady()
                        }
                    } finally {
                        pendingFetches.remove(memKey)
                    }
                }
            }
        }
    }

    private fun getRawSvgSync(
        primaryKey: String,
        candidates: List<String>,
        isColor: Boolean,
        onAssetReady: (() -> Unit)?
    ): String? {
        val memKey = if (isColor) "color_$primaryKey" else "mono_$primaryKey"
        rawSvgMemoryCache[memKey]?.let { return it }

        if (!isColor) {
            for (hex in candidates) {
                try {
                    context.assets.open("openmoji/$hex.svg").use { input ->
                        val svg = input.bufferedReader().readText()
                        rawSvgMemoryCache[memKey] = svg
                        return svg
                    }
                } catch (_: Exception) {
                }
            }
        }

        val diskFile = File(if (isColor) colorCacheDir else monoCacheDir, "$primaryKey.svg")
        if (diskFile.exists()) {
            val svg = diskFile.readText()
            rawSvgMemoryCache[memKey] = svg
            return svg
        }

        if (pendingFetches.putIfAbsent(memKey, true) == null) {
            executor.execute {
                try {
                    val fetched = fetchFromNetwork(candidates, isColor)
                    if (fetched != null) {
                        rawSvgMemoryCache[memKey] = fetched
                        diskFile.writeText(fetched)
                        onAssetReady?.invoke()
                    }
                } finally {
                    pendingFetches.remove(memKey)
                }
            }
        }
        return null
    }

    private fun fetchFromAssetsOrNetwork(candidates: List<String>, isColor: Boolean): String? {
        if (!isColor) {
            for (hex in candidates) {
                try {
                    context.assets.open("openmoji/$hex.svg").use { input ->
                        return input.bufferedReader().readText()
                    }
                } catch (_: Exception) {
                }
            }
        }
        return fetchFromNetwork(candidates, isColor)
    }

    private fun fetchFromNetwork(candidates: List<String>, isColor: Boolean): String? {
        val folder = if (isColor) "color" else "black"
        for (hex in candidates) {
            try {
                val url = "https://cdn.jsdelivr.net/gh/hfg-gmuend/openmoji@master/$folder/svg/$hex.svg"
                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()
                        if (!body.isNullOrBlank()) return body
                    }
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    companion object {
        fun isWordElement(text: String): Boolean {
            return text.any { ch ->
                Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN ||
                    ch.isLetterOrDigit()
            }
        }

        fun emojiToHexCandidates(emoji: String): List<String> {
            if (emoji.isEmpty()) return emptyList()
            val codePoints = mutableListOf<Int>()
            var i = 0
            while (i < emoji.length) {
                val cp = emoji.codePointAt(i)
                codePoints.add(cp)
                i += Character.charCount(cp)
            }
            val filtered = codePoints.filter { it != 0xFE0F && it != 0xFE0E }
            val candNoVs = filtered.joinToString("-") { it.toString(16).uppercase() }
            val candFull = codePoints.joinToString("-") { it.toString(16).uppercase() }
            return if (candNoVs == candFull) listOf(candNoVs) else listOf(candNoVs, candFull)
        }

        fun recolorSvgString(rawSvg: String, outlineColor: String): String {
            var recolored = rawSvg
                .replace(Regex("#000000", RegexOption.IGNORE_CASE), outlineColor)
                .replace(Regex("#000\\b", RegexOption.IGNORE_CASE), outlineColor)
                .replace(Regex("""stroke="black"""", RegexOption.IGNORE_CASE), """stroke="$outlineColor"""")
                .replace(Regex("""fill="black"""", RegexOption.IGNORE_CASE), """fill="$outlineColor"""")
                .replace("""stroke-width="2"""", """stroke-width="2.6"""")

            if (!recolored.contains("xmlns=")) {
                recolored = recolored.replace("<svg", """<svg xmlns="http://www.w3.org/2000/svg"""")
            }
            return recolored
        }
    }
}
