package com.lucianross.emojiwallpaper.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.lucianross.emojiwallpaper.model.EmojiItem
import com.lucianross.emojiwallpaper.model.EmojiStyle
import com.lucianross.emojiwallpaper.model.PatternType
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class PlacedEmoji(
    val item: EmojiItem,
    val x: Float,
    val y: Float,
    val size: Float,
    val rotationRad: Float = 0f,
    val needsBackingMask: Boolean = false
)

/**
 * Exact Kotlin port of v2.0 canvasRenderer.ts:
 * - True infinite world-space tiling with frustum culling
 * - Continuous zoom scale (0.2x .. 5.0x) and pan offset
 * - 9 patterns including Convex & Concave dynamic screen-space depth lenses
 * - 3 emoji styles (outline, vector, native) + adaptive multi-char word sizing
 */
object PatternLayoutEngine {

    private const val REFERENCE_WIDTH_DP = 390f

    class Mulberry32(seed: Int) {
        private var s: Int = seed

        fun nextDouble(): Double {
            s += 0x6d2b79f5
            var t = (s xor (s ushr 15)) * (1 or s)
            t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
            val res = t xor (t ushr 14)
            return (res.toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
        }
    }

    fun computeAdaptiveFontSize(text: String, boxSize: Float): Float {
        val charCount = text.codePointCount(0, text.length)
        val factor = when {
            charCount >= 4 -> 0.28f
            charCount == 3 -> 0.35f
            charCount == 2 -> 0.48f
            else -> 0.82f
        }
        return max(boxSize * factor, 11f)
    }

    fun computeDisplayDensity(referenceScreenWidth: Float): Float {
        return referenceScreenWidth.coerceAtLeast(1f) / REFERENCE_WIDTH_DP
    }

    data class PeriodicTileSpec(
        val tileWorldW: Float,
        val tileWorldH: Float,
        val tilePxW: Int,
        val tilePxH: Int,
        val wrapCols: Int,
        val wrapRows: Int
    )

    private fun floorMod(value: Int, mod: Int): Int {
        if (mod <= 0) return value
        val r = value % mod
        return if (r < 0) r + mod else r
    }

    fun computePeriodicTileSpec(
        pattern: PatternType,
        screenWidth: Float,
        screenHeight: Float,
        userScale: Float
    ): PeriodicTileSpec {
        val displayDensity = computeDisplayDensity(screenWidth)
        val effectiveScale = userScale.coerceIn(0.2f, 5.0f) * displayDensity
        val minWorldW = screenWidth / effectiveScale
        val minWorldH = screenHeight / effectiveScale

        val tileWorldW: Float
        val tileWorldH: Float
        val cols: Int
        val rows: Int
        when (pattern) {
            PatternType.MOSAIC -> {
                val cell = 576f
                cols = ceil(minWorldW / cell).toInt().coerceAtLeast(1)
                rows = ceil(minWorldH / cell).toInt().coerceAtLeast(1)
                tileWorldW = cols * cell
                tileWorldH = rows * cell
            }
            PatternType.STACKS -> {
                val cellW = 72f
                val cellH = 72f * 0.94f * 0.86f
                val rawC = ceil(minWorldW / cellW).toInt().coerceAtLeast(2)
                cols = if (rawC % 2 != 0) rawC + 1 else rawC
                rows = ceil(minWorldH / cellH).toInt().coerceAtLeast(2)
                tileWorldW = cols * cellW
                tileWorldH = rows * cellH
            }
            PatternType.SCATTER -> {
                val cell = 64f
                cols = ceil(minWorldW / cell).toInt().coerceAtLeast(2)
                rows = ceil(minWorldH / cell).toInt().coerceAtLeast(2)
                tileWorldW = cols * cell
                tileWorldH = rows * cell
            }
            PatternType.CONSTELLATION -> {
                val cell = 96f
                cols = ceil(minWorldW / cell).toInt().coerceAtLeast(2)
                rows = ceil(minWorldH / cell).toInt().coerceAtLeast(2)
                tileWorldW = cols * cell
                tileWorldH = rows * cell
            }
            else -> {
                cols = 0
                rows = 0
                tileWorldW = max(minWorldW, 900f)
                tileWorldH = max(minWorldH, 900f)
            }
        }

        return PeriodicTileSpec(
            tileWorldW = tileWorldW,
            tileWorldH = tileWorldH,
            tilePxW = (tileWorldW * effectiveScale).roundToInt().coerceAtLeast(1),
            tilePxH = (tileWorldH * effectiveScale).roundToInt().coerceAtLeast(1),
            wrapCols = cols,
            wrapRows = rows
        )
    }

    fun renderPeriodicTileToCanvas(
        canvas: Canvas,
        spec: PeriodicTileSpec,
        config: WallpaperConfig,
        assetManager: EmojiAssetManager,
        systemIsDark: Boolean = false,
        referenceScreenWidth: Float,
        onAssetReady: (() -> Unit)? = null
    ) {
        renderToCanvasInternal(
            canvas = canvas,
            width = spec.tilePxW.toFloat(),
            height = spec.tilePxH.toFloat(),
            config = config,
            driftOffsetDp = DriftMotionController.DriftOffsetDp(0f, 0f),
            assetManager = assetManager,
            systemIsDark = systemIsDark,
            referenceScreenWidth = referenceScreenWidth,
            periodicSpec = spec,
            onAssetReady = onAssetReady
        )
    }

    fun renderToCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: WallpaperConfig,
        driftOffsetDp: DriftMotionController.DriftOffsetDp,
        assetManager: EmojiAssetManager,
        systemIsDark: Boolean = false,
        referenceScreenWidth: Float = width,
        onAssetReady: (() -> Unit)? = null
    ) {
        renderToCanvasInternal(
            canvas = canvas,
            width = width,
            height = height,
            config = config,
            driftOffsetDp = driftOffsetDp,
            assetManager = assetManager,
            systemIsDark = systemIsDark,
            referenceScreenWidth = referenceScreenWidth,
            periodicSpec = null,
            onAssetReady = onAssetReady
        )
    }

    private fun renderToCanvasInternal(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: WallpaperConfig,
        driftOffsetDp: DriftMotionController.DriftOffsetDp,
        assetManager: EmojiAssetManager,
        systemIsDark: Boolean = false,
        referenceScreenWidth: Float = width,
        periodicSpec: PeriodicTileSpec? = null,
        onAssetReady: (() -> Unit)? = null
    ) {
        if (width <= 0f || height <= 0f) return

        val resolvedTheme = ThemeColorResolver.resolve(config, systemIsDark)
        val activePalette = resolvedTheme.effectivePalette

        val bgColor = parseColorSafe(activePalette.bg, Color.parseColor("#B4CAB8"))
        val outlineColor = parseColorSafe(activePalette.outline, Color.parseColor("#76987F"))

        canvas.drawColor(bgColor)
        if (config.emojis.isEmpty()) {
            applyBrightnessDimming(canvas, resolvedTheme.brightnessFactor)
            return
        }

        val displayDensity = computeDisplayDensity(referenceScreenWidth)
        val userScale = config.scale.coerceIn(0.2f, 5.0f)
        val effectiveScale = userScale * displayDensity

        val panX = if (periodicSpec != null) 0f else (config.viewportOffset.x + driftOffsetDp.x) * displayDensity
        val panY = if (periodicSpec != null) 0f else (config.viewportOffset.y + driftOffsetDp.y) * displayDensity

        val centerX = if (periodicSpec != null) 0f else width / 2f
        val centerY = if (periodicSpec != null) 0f else height / 2f

        val buffer = max(140f, 240f / userScale)
        val startX = if (periodicSpec != null) -buffer else (-centerX - panX) / effectiveScale - buffer
        val endX = if (periodicSpec != null) periodicSpec.tileWorldW + buffer else (width - centerX - panX) / effectiveScale + buffer
        val startY = if (periodicSpec != null) -buffer else (-centerY - panY) / effectiveScale - buffer
        val endY = if (periodicSpec != null) periodicSpec.tileWorldH + buffer else (height - centerY - panY) / effectiveScale + buffer

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            alpha = (0.28f * 255).roundToInt()
            strokeWidth = 1.0f
            style = Paint.Style.STROKE
        }
        val dstRect = RectF()

        fun drawItem(
            item: EmojiItem,
            x: Float,
            y: Float,
            size: Float,
            rotationRad: Float = 0f,
            withMask: Boolean = false
        ) {
            if (size <= 0f || item.char.isEmpty()) return
            canvas.save()
            canvas.translate(x, y)
            if (rotationRad != 0f) {
                canvas.rotate((rotationRad * 180.0 / PI).toFloat())
            }
            if (withMask) {
                canvas.drawCircle(0f, 0f, (size / 2f) * 0.95f, maskPaint)
            }

            val targetPx = (size * effectiveScale).roundToInt()
            val bmp = assetManager.getBitmapForItem(
                item = item,
                outlineHex = activePalette.outline,
                targetSizePx = targetPx,
                onAssetReady = onAssetReady
            )
            if (bmp != null) {
                val half = size / 2f
                dstRect.set(-half, -half, half, half)
                canvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
            } else {
                val fontSize = computeAdaptiveFontSize(item.char, size)
                textPaint.textSize = fontSize
                val fm = textPaint.fontMetrics
                val baselineY = -(fm.ascent + fm.descent) / 2f
                canvas.drawText(item.char, 0f, baselineY, textPaint)
            }
            canvas.restore()
        }

        canvas.save()
        canvas.translate(centerX + panX, centerY + panY)
        canvas.scale(effectiveScale, effectiveScale)

        val wrapCols = periodicSpec?.wrapCols ?: 0
        val wrapRows = periodicSpec?.wrapRows ?: 0

        when (config.pattern) {
            PatternType.MOSAIC -> {
                for (p in computeMosaic(startX, endX, startY, endY, config.emojis, wrapCols, wrapRows)) {
                    drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
            PatternType.LOTUS -> {
                val placements = computeLotus(startX, endX, startY, endY, config.emojis)
                if (periodicSpec != null) {
                    for (ox in listOf(0f, periodicSpec.tileWorldW)) {
                        for (oy in listOf(0f, periodicSpec.tileWorldH)) {
                            for (p in placements) drawItem(p.item, p.x + ox, p.y + oy, p.size, p.rotationRad)
                        }
                    }
                } else {
                    for (p in placements) drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
            PatternType.STACKS -> {
                for (p in computeStacks(startX, endX, startY, endY, config.emojis, wrapCols, wrapRows)) {
                    drawItem(p.item, p.x, p.y, p.size, p.rotationRad, withMask = true)
                }
            }
            PatternType.SCATTER -> {
                for (p in computeScatter(startX, endX, startY, endY, config.emojis, wrapCols, wrapRows)) {
                    drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
            PatternType.PRISM -> {
                val placements = computePrism(startX, endX, startY, endY, config.emojis)
                if (periodicSpec != null) {
                    for (ox in listOf(0f, periodicSpec.tileWorldW)) {
                        for (oy in listOf(0f, periodicSpec.tileWorldH)) {
                            for (p in placements) drawItem(p.item, p.x + ox, p.y + oy, p.size, p.rotationRad)
                        }
                    }
                } else {
                    for (p in placements) drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
            PatternType.BLOOM -> {
                val placements = computeBloom(startX, endX, startY, endY, config.emojis)
                if (periodicSpec != null) {
                    for (ox in listOf(0f, periodicSpec.tileWorldW)) {
                        for (oy in listOf(0f, periodicSpec.tileWorldH)) {
                            for (p in placements) drawItem(p.item, p.x + ox, p.y + oy, p.size, p.rotationRad)
                        }
                    }
                } else {
                    for (p in placements) drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
            PatternType.CONSTELLATION -> {
                val nodes = computeConstellation(startX, endX, startY, endY, config.emojis, wrapCols, wrapRows)
                val maxConnectDistSq = 110f * 110f
                for (i in nodes.indices) {
                    val na = nodes[i]
                    val limit = min(nodes.size, i + 8)
                    for (j in (i + 1) until limit) {
                        val nb = nodes[j]
                        val dx = na.x - nb.x
                        val dy = na.y - nb.y
                        val dsq = dx * dx + dy * dy
                        if (dsq < maxConnectDistSq && dsq > 25f * 25f) {
                            canvas.drawLine(na.x, na.y, nb.x, nb.y, linePaint)
                        }
                    }
                }
                for (p in nodes) {
                    drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
            PatternType.CONVEX -> {
                val placements = computeConvexLens(
                    startX, endX, startY, endY, config.emojis,
                    width, height, centerX, centerY, panX, panY, effectiveScale
                )
                for (p in placements) {
                    drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
            PatternType.CONCAVE -> {
                val placements = computeConcaveLens(
                    startX, endX, startY, endY, config.emojis,
                    width, height, centerX, centerY, panX, panY, effectiveScale
                )
                for (p in placements) {
                    drawItem(p.item, p.x, p.y, p.size, p.rotationRad)
                }
            }
        }

        canvas.restore()
        applyBrightnessDimming(canvas, resolvedTheme.brightnessFactor)
    }

    private fun applyBrightnessDimming(canvas: Canvas, brightnessFactor: Float) {
        val factor = brightnessFactor.coerceIn(0.20f, 1.0f)
        if (factor < 0.995f) {
            val dimAlpha = ((1f - factor) * 255f).roundToInt().coerceIn(0, 220)
            canvas.drawColor(Color.argb(dimAlpha, 0, 0, 0))
        }
    }

    fun computeMosaic(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>,
        wrapCols: Int = 0,
        wrapRows: Int = 0
    ): List<PlacedEmoji> {
        val unitSize = 48f
        val blockSize = 12
        val blockPx = blockSize * unitSize

        val minBlockX = floor(startX / blockPx).toInt()
        val maxBlockX = ceil(endX / blockPx).toInt()
        val minBlockY = floor(startY / blockPx).toInt()
        val maxBlockY = ceil(endY / blockPx).toInt()

        var baseSeed = 54321
        for (e in emojis) {
            if (e.char.isNotEmpty()) baseSeed = baseSeed * 37 + e.char[0].code
        }

        val result = mutableListOf<PlacedEmoji>()
        for (bx in minBlockX..maxBlockX) {
            for (by in minBlockY..maxBlockY) {
                val wbx = floorMod(bx, wrapCols)
                val wby = floorMod(by, wrapRows)
                val blockHash = (wbx * 1597334677) xor (wby * -482951495) xor baseSeed
                val rand = Mulberry32(blockHash)
                val occupied = Array(blockSize) { BooleanArray(blockSize) }

                data class Square(val r: Int, val c: Int, val span: Int)
                val blockPlaced = mutableListOf<Square>()

                fun canFit(r: Int, c: Int, span: Int): Boolean {
                    if (r + span > blockSize || c + span > blockSize) return false
                    for (dr in 0 until span) {
                        for (dc in 0 until span) {
                            if (occupied[r + dr][c + dc]) return false
                        }
                    }
                    return true
                }

                fun markOccupied(r: Int, c: Int, span: Int) {
                    for (dr in 0 until span) {
                        for (dc in 0 until span) {
                            occupied[r + dr][c + dc] = true
                        }
                    }
                }

                data class Cand(val r: Int, val c: Int, val score: Double)
                val cands = mutableListOf<Cand>()
                for (r in 0..(blockSize - 3)) {
                    for (c in 0..(blockSize - 3)) {
                        val stagger = if (((r % 2) xor (c % 2)) != 0) 0.35 else 0.0
                        cands.add(Cand(r, c, stagger + rand.nextDouble()))
                    }
                }
                cands.sortByDescending { it.score }

                var largeCount = 0
                for (pos in cands) {
                    if (largeCount >= 4) break
                    var tooClose = false
                    for (p in blockPlaced) {
                        if (p.span == 3 && hypot((p.r - pos.r).toDouble(), (p.c - pos.c).toDouble()) < 3.2) {
                            tooClose = true
                            break
                        }
                    }
                    if (tooClose) continue
                    if (canFit(pos.r, pos.c, 3)) {
                        markOccupied(pos.r, pos.c, 3)
                        blockPlaced.add(Square(pos.r, pos.c, 3))
                        largeCount++
                    }
                }

                for (r in 0 until blockSize) {
                    for (c in 0 until blockSize) {
                        if (occupied[r][c]) continue
                        if (canFit(r, c, 2) && rand.nextDouble() < 0.62) {
                            markOccupied(r, c, 2)
                            blockPlaced.add(Square(r, c, 2))
                        } else {
                            markOccupied(r, c, 1)
                            blockPlaced.add(Square(r, c, 1))
                        }
                    }
                }

                for (p in blockPlaced) {
                    val gridX = bx * blockSize + p.c
                    val gridY = by * blockSize + p.r
                    val x = (gridX + p.span * 0.5f) * unitSize
                    val y = (gridY + p.span * 0.5f) * unitSize
                    val size = p.span * unitSize * 0.92f
                    val idx = ((gridX + gridY * 31) % emojis.size + emojis.size) % emojis.size
                    result.add(PlacedEmoji(emojis[idx], x, y, size))
                }
            }
        }
        return result
    }

    fun computeLotus(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>
    ): List<PlacedEmoji> {
        val result = mutableListOf<PlacedEmoji>()
        if (0f >= startX - 60f && 0f <= endX + 60f && 0f >= startY - 60f && 0f <= endY + 60f) {
            result.add(PlacedEmoji(emojis[0], 0f, 0f, 44f))
        }

        val maxRadius = hypot(
            max(abs(startX), abs(endX)).toDouble(),
            max(abs(startY), abs(endY)).toDouble()
        ) + 80.0

        val pitchPerArm = 96.0
        val b = pitchPerArm / (2.0 * PI)
        val stepArc = 48.0

        for (arm in 0 until 2) {
            val armOffset = arm * PI
            var theta = 2.8
            var r = b * theta
            var stepCount = 0
            while (r <= maxRadius) {
                val angle = theta + armOffset
                val x = (r * cos(angle)).toFloat()
                val y = (r * sin(angle)).toFloat()
                if (x >= startX - 50f && x <= endX + 50f && y >= startY - 50f && y <= endY + 50f) {
                    val tangentAngle = angle + atan2(b, r)
                    val rot = (tangentAngle + PI / 2.0).toFloat()
                    val idx = ((arm * 7 + stepCount) % emojis.size + emojis.size) % emojis.size
                    result.add(PlacedEmoji(emojis[idx], x, y, 30f, rot))
                }
                val dTheta = stepArc / sqrt(r * r + b * b)
                theta += dTheta
                r = b * theta
                stepCount++
            }
        }
        return result
    }

    fun computeStacks(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>,
        wrapCols: Int = 0,
        wrapRows: Int = 0
    ): List<PlacedEmoji> {
        val colWidth = 72f
        val iconSize = colWidth * 0.94f
        val stepY = iconSize * 0.86f
        val minCol = floor(startX / colWidth).toInt() - 1
        val maxCol = ceil(endX / colWidth).toInt() + 1
        val minRow = floor(startY / stepY).toInt() - 1
        val maxRow = ceil(endY / stepY).toInt() + 1

        val result = mutableListOf<PlacedEmoji>()
        for (c in minCol..maxCol) {
            val wc = floorMod(c, wrapCols)
            val colOffsetY = if (abs(c) % 2 == 1) stepY * 0.5f else 0f
            val x = (c + 0.5f) * colWidth
            for (r in minRow..maxRow) {
                val wr = floorMod(r, wrapRows)
                val y = r * stepY + colOffsetY
                val waveAngle = (sin(wr * 0.75 + wc * 1.2) * (8.0 * PI / 180.0)).toFloat()
                val idx = ((wc + wr * 31) % emojis.size + emojis.size) % emojis.size
                result.add(PlacedEmoji(emojis[idx], x, y, iconSize, waveAngle, needsBackingMask = true))
            }
        }
        return result
    }

    fun computeScatter(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>,
        wrapCols: Int = 0,
        wrapRows: Int = 0
    ): List<PlacedEmoji> {
        val cellSize = 64f
        val minCellX = floor(startX / cellSize).toInt() - 1
        val maxCellX = ceil(endX / cellSize).toInt() + 1
        val minCellY = floor(startY / cellSize).toInt() - 1
        val maxCellY = ceil(endY / cellSize).toInt() + 1

        val result = mutableListOf<PlacedEmoji>()
        for (cx in minCellX..maxCellX) {
            for (cy in minCellY..maxCellY) {
                val wcx = floorMod(cx, wrapCols)
                val wcy = floorMod(cy, wrapRows)
                val cellHash = (wcx * 374761393) xor (wcy * 668265263)
                val r1 = (((cellHash xor (cellHash ushr 13)) * 1274126177).toLong() and 0xFFFFFFFFL) / 4294967296.0
                if (r1 > 0.94) continue
                val r2 = (((cellHash xor (cellHash ushr 17)) * -1640531535).toLong() and 0xFFFFFFFFL) / 4294967296.0
                val r3 = (((cellHash xor (cellHash ushr 11)) * -1153374643).toLong() and 0xFFFFFFFFL) / 4294967296.0
                val rRot = (((cellHash xor (cellHash ushr 7)) * 19349663).toLong() and 0xFFFFFFFFL) / 4294967296.0

                val isHero = (abs(wcx * 3 + wcy * 5) % 7 == 0) && r1 > 0.35
                val size: Float
                val maxJitter: Float
                when {
                    isHero -> { size = 54f; maxJitter = 4f }
                    r1 < 0.22 -> { size = 24f; maxJitter = 16f }
                    r1 < 0.58 -> { size = 34f; maxJitter = 10f }
                    else -> { size = 44f; maxJitter = 8f }
                }

                val x = (cx + 0.5f) * cellSize + ((r2 - 0.5) * maxJitter * 2.0).toFloat()
                val y = (cy + 0.5f) * cellSize + ((r3 - 0.5) * maxJitter * 2.0).toFloat()
                val rotation = ((rRot - 0.5) * (84.0 * PI / 180.0)).toFloat()
                val idx = ((wcx + wcy * 43) % emojis.size + emojis.size) % emojis.size
                result.add(PlacedEmoji(emojis[idx], x, y, size, rotation))
            }
        }
        return result
    }

    fun computePrism(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>
    ): List<PlacedEmoji> {
        val result = mutableListOf<PlacedEmoji>()
        if (0f >= startX - 50f && 0f <= endX + 50f && 0f >= startY - 50f && 0f <= endY + 50f) {
            result.add(PlacedEmoji(emojis[0], 0f, 0f, 46f))
        }
        val maxDist = hypot(
            max(abs(startX), abs(endX)).toDouble(),
            max(abs(startY), abs(endY)).toDouble()
        ) + 80.0
        val numRays = 16
        val stepR = 48.0
        val maxStep = ceil(maxDist / stepR).toInt()

        for (s in 1..maxStep) {
            val r = 48.0 + (s - 1) * stepR
            val isEven = s % 2 == 0
            for (k in 0 until numRays) {
                val angle = (k * PI * 2.0) / numRays + if (isEven) PI / numRays else 0.0
                val x = (r * cos(angle)).toFloat()
                val y = (r * sin(angle)).toFloat()
                if (x < startX - 50f || x > endX + 50f || y < startY - 50f || y > endY + 50f) continue
                val idx = (s * 3 + k) % emojis.size
                val size = if (s == 1) 30f else 34f
                result.add(PlacedEmoji(emojis[idx], x, y, size, (angle + PI / 2.0).toFloat()))
            }
        }
        return result
    }

    fun computeBloom(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>
    ): List<PlacedEmoji> {
        val result = mutableListOf<PlacedEmoji>()
        if (0f >= startX - 50f && 0f <= endX + 50f && 0f >= startY - 50f && 0f <= endY + 50f) {
            result.add(PlacedEmoji(emojis[0], 0f, 0f, 48f))
        }
        val maxRadius = hypot(
            max(abs(startX), abs(endX)).toDouble(),
            max(abs(startY), abs(endY)).toDouble()
        ) + 80.0
        val ringSpacing = 46.0
        val totalRings = ceil(maxRadius / ringSpacing).toInt()

        for (ring in 1..totalRings) {
            val r = 50.0 + (ring - 1) * ringSpacing
            val petalCount = max(6, floor((2.0 * PI * r) / 44.0).toInt())
            val angularStep = (PI * 2.0) / petalCount
            val ringAngleOffset = ring * 2.399963
            for (p in 0 until petalCount) {
                val angle = ringAngleOffset + p * angularStep
                val x = (r * cos(angle)).toFloat()
                val y = (r * sin(angle)).toFloat()
                if (x < startX - 50f || x > endX + 50f || y < startY - 50f || y > endY + 50f) continue
                val idx = (ring * 5 + p) % emojis.size
                result.add(PlacedEmoji(emojis[idx], x, y, 32f, (angle + PI / 2.0).toFloat()))
            }
        }
        return result
    }

    fun computeConstellation(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>,
        wrapCols: Int = 0,
        wrapRows: Int = 0
    ): List<PlacedEmoji> {
        val sectorSize = 96f
        val minSX = floor(startX / sectorSize).toInt() - 1
        val maxSX = ceil(endX / sectorSize).toInt() + 1
        val minSY = floor(startY / sectorSize).toInt() - 1
        val maxSY = ceil(endY / sectorSize).toInt() + 1

        val nodes = mutableListOf<PlacedEmoji>()
        for (sx in minSX..maxSX) {
            for (sy in minSY..maxSY) {
                val wsx = floorMod(sx, wrapCols)
                val wsy = floorMod(sy, wrapRows)
                val hash = (wsx * 73856093) xor (wsy * 19349663)
                val rand = Mulberry32(hash)
                val nx = (sx + 0.18f + rand.nextDouble().toFloat() * 0.64f) * sectorSize
                val ny = (sy + 0.18f + rand.nextDouble().toFloat() * 0.64f) * sectorSize
                val idx = ((wsx * 11 + wsy * 37) % emojis.size + emojis.size) % emojis.size
                nodes.add(PlacedEmoji(emojis[idx], nx, ny, 34f))
                if (rand.nextDouble() > 0.45) {
                    val dist = 32.0 + rand.nextDouble() * 22.0
                    val angle = rand.nextDouble() * PI * 2.0
                    nodes.add(
                        PlacedEmoji(
                            emojis[(idx + 1) % emojis.size],
                            nx + (dist * cos(angle)).toFloat(),
                            ny + (dist * sin(angle)).toFloat(),
                            22f
                        )
                    )
                }
            }
        }
        return nodes
    }

    fun computeConvexLens(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>,
        width: Float,
        height: Float,
        centerX: Float,
        centerY: Float,
        panX: Float,
        panY: Float,
        effectiveScale: Float
    ): List<PlacedEmoji> {
        val colStep = 54f
        val rowStep = colStep * (sqrt(3.0) / 2.0).toFloat()
        val minCol = floor(startX / colStep).toInt() - 1
        val maxCol = ceil(endX / colStep).toInt() + 1
        val minRow = floor(startY / rowStep).toInt() - 1
        val maxRow = ceil(endY / rowStep).toInt() + 1

        val halfW = width / 2f
        val halfH = height / 2f
        val lockHalfW = width / 4f
        val lockHalfH = height / 4f
        val baseMaxSize = 52f

        val result = mutableListOf<PlacedEmoji>()
        for (c in minCol..maxCol) {
            for (r in minRow..maxRow) {
                val x = (c + if (abs(r) % 2 == 1) 0.5f else 0f) * colStep
                val y = r * rowStep
                val sx = centerX + panX + x * effectiveScale
                val sy = centerY + panY + y * effectiveScale
                if (sx < -60f || sx > width + 60f || sy < -60f || sy > height + 60f) continue

                val dx = sx - halfW
                val dy = sy - halfH
                val factor: Float = if (abs(dx) <= lockHalfW && abs(dy) <= lockHalfH) {
                    1.0f
                } else {
                    val excessX = max(0f, abs(dx) - lockHalfW) / (width / 4f)
                    val excessY = max(0f, abs(dy) - lockHalfH) / (height / 4f)
                    val distExcess = hypot(excessX.toDouble(), excessY.toDouble())
                    val t = min(1.0, distExcess / 1.15)
                    (0.25 + 0.75 * cos(t * PI * 0.5)).toFloat()
                }

                val idx = ((c * 17 + r * 29) % emojis.size + emojis.size) % emojis.size
                result.add(PlacedEmoji(emojis[idx], x, y, baseMaxSize * factor))
            }
        }
        return result
    }

    fun computeConcaveLens(
        startX: Float,
        endX: Float,
        startY: Float,
        endY: Float,
        emojis: List<EmojiItem>,
        width: Float,
        height: Float,
        centerX: Float,
        centerY: Float,
        panX: Float,
        panY: Float,
        effectiveScale: Float
    ): List<PlacedEmoji> {
        val colStep = 60f
        val rowStep = colStep * (sqrt(3.0) / 2.0).toFloat()
        val minCol = floor(startX / colStep).toInt() - 1
        val maxCol = ceil(endX / colStep).toInt() + 1
        val minRow = floor(startY / rowStep).toInt() - 1
        val maxRow = ceil(endY / rowStep).toInt() + 1

        val halfW = width / 2f
        val halfH = height / 2f
        val maxScreenR = hypot(halfW.toDouble(), halfH.toDouble()).toFloat() * 0.88f
        val baseMinSize = 22f

        val result = mutableListOf<PlacedEmoji>()
        for (c in minCol..maxCol) {
            for (r in minRow..maxRow) {
                val x = (c + if (abs(r) % 2 == 1) 0.5f else 0f) * colStep
                val y = r * rowStep
                val sx = centerX + panX + x * effectiveScale
                val sy = centerY + panY + y * effectiveScale
                if (sx < -70f || sx > width + 70f || sy < -70f || sy > height + 70f) continue

                val dx = sx - halfW
                val dy = sy - halfH
                val dist = hypot(dx.toDouble(), dy.toDouble())
                val u = min(1.25, dist / maxScreenR)
                val factor = (1.0 + 1.7 * u.pow(1.25)).toFloat()

                val idx = ((c * 19 + r * 31) % emojis.size + emojis.size) % emojis.size
                result.add(PlacedEmoji(emojis[idx], x, y, baseMinSize * factor))
            }
        }
        return result
    }

    private fun parseColorSafe(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }
}
