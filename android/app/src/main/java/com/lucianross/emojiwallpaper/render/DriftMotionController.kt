package com.lucianross.emojiwallpaper.render

import com.lucianross.emojiwallpaper.model.DriftDirectionMode
import com.lucianross.emojiwallpaper.model.PatternType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Controls continuous infinite drift (0-360 deg fixed angle or Lissajous breathing)
 * in reference dp units so speed & parallax feel identical in App preview and WallpaperService.
 */
class DriftMotionController {
    private var driftX: Double = 0.0
    private var driftY: Double = 0.0
    private var phaseTimeSec: Double = 0.0

    var launcherXOffset: Float = 0.5f // 0f..1f from WallpaperService.onOffsetsChanged
    var launcherYOffset: Float = 0.5f

    data class DriftOffsetDp(
        val x: Float,
        val y: Float
    )

    fun reset() {
        driftX = 0.0
        driftY = 0.0
        phaseTimeSec = 0.0
    }

    fun step(
        dtSec: Double,
        driftSpeed: Float,
        angleDeg: Float,
        directionMode: DriftDirectionMode,
        pattern: PatternType,
        parallaxEnabled: Boolean
    ): DriftOffsetDp {
        val clampedSpeed = driftSpeed.coerceIn(0f, 1f)
        val safeDt = dtSec.coerceIn(0.0, 0.1)

        val parallaxX = if (parallaxEnabled) (launcherXOffset - 0.5f) * 90f else 0f
        val parallaxY = if (parallaxEnabled) (launcherYOffset - 0.5f) * 40f else 0f

        val isSingleCenter = pattern == PatternType.LOTUS ||
            pattern == PatternType.PRISM ||
            pattern == PatternType.BLOOM

        if (directionMode == DriftDirectionMode.FIXED_ANGLE && !isSingleCenter) {
            // Infinite linear drift in reference dp/sec (0 .. 48 dp/s)
            // Note: 0 deg = Right, 90 deg = Down, 180 deg = Left, 270 deg = Up
            val rad = Math.toRadians(angleDeg.toDouble())
            val speedDpPerSec = clampedSpeed * 48.0
            driftX += cos(rad) * speedDpPerSec * safeDt
            driftY += sin(rad) * speedDpPerSec * safeDt
            return DriftOffsetDp(
                x = (driftX + parallaxX).toFloat(),
                y = (driftY + parallaxY).toFloat()
            )
        } else if (directionMode == DriftDirectionMode.FIXED_ANGLE && isSingleCenter) {
            // Single-center patterns oscillate smoothly along the chosen 0-360 deg axis
            val rad = Math.toRadians(angleDeg.toDouble())
            val omega = clampedSpeed * 0.55
            phaseTimeSec += safeDt * omega
            val amp = 160.0 * sin(phaseTimeSec)
            return DriftOffsetDp(
                x = (cos(rad) * amp + parallaxX).toFloat(),
                y = (sin(rad) * amp + parallaxY).toFloat()
            )
        } else {
            // Free Lissajous breathing drift
            val omega = clampedSpeed * 0.55
            phaseTimeSec += safeDt * omega
            val dx = sin(phaseTimeSec) * 160.0
            val dy = sin(phaseTimeSec * 0.70710678 + PI / 5.0) * 160.0
            return DriftOffsetDp(
                x = (dx + parallaxX).toFloat(),
                y = (dy + parallaxY).toFloat()
            )
        }
    }
}
