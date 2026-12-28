package com.lucianross.emojiwallpaper.ui

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.lucianross.emojiwallpaper.model.ViewportOffset
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import com.lucianross.emojiwallpaper.render.DriftMotionController
import com.lucianross.emojiwallpaper.render.EmojiAssetManager
import com.lucianross.emojiwallpaper.render.PatternLayoutEngine
import com.lucianross.emojiwallpaper.render.ThemeColorResolver
import kotlin.math.hypot

/**
 * Interactive real-time preview View inside MainActivity:
 * - Single-finger pan (drag)
 * - Two-finger pinch-to-zoom (0.2x .. 5.0x) with anchor preservation
 * - Live auto-drift preview matching EmojiWallpaperService 1:1
 */
class LivePreviewView(
    context: Context,
    private val assetManager: EmojiAssetManager,
    private var onViewportChange: (ViewportOffset, Float) -> Unit,
    private var onTap: () -> Unit
) : View(context) {

    private val motionController = DriftMotionController()
    private var currentConfig = WallpaperConfig()
    private var lastFrameNanos = 0L

    private var isDragging = false
    private var isPinching = false
    private var hasMoved = false
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var startPanDpX = 0f
    private var startPanDpY = 0f

    private var pinchStartDist = 1f
    private var pinchStartScale = 1f
    private var pinchMidX = 0f
    private var pinchMidY = 0f
    private var pinchStartPanDpX = 0f
    private var pinchStartPanDpY = 0f

    private var systemIsDark = ThemeColorResolver.isSystemDarkMode(context)

    fun updateCallbacks(
        onViewportChange: (ViewportOffset, Float) -> Unit,
        onTap: () -> Unit
    ) {
        this.onViewportChange = onViewportChange
        this.onTap = onTap
    }

    fun updateConfig(config: WallpaperConfig, systemDark: Boolean) {
        val assetsChanged = config.emojis != currentConfig.emojis ||
            config.palette.outline != currentConfig.palette.outline ||
            config.themeMode != currentConfig.themeMode ||
            systemDark != systemIsDark
        val viewportReset = config.viewportOffset != currentConfig.viewportOffset &&
            config.viewportOffset.x == 0f && config.viewportOffset.y == 0f

        currentConfig = config
        systemIsDark = systemDark
        if (viewportReset) {
            motionController.reset()
        }
        if (assetsChanged) {
            val resolved = ThemeColorResolver.resolve(config, systemDark)
            assetManager.precacheEmojis(config.emojis, resolved.effectivePalette.outline) {
                post { invalidate() }
            }
        }
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val displayDensity = (width.coerceAtLeast(1)) / 390f

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isDragging = true
                isPinching = false
                hasMoved = false
                dragStartX = event.x
                dragStartY = event.y
                startPanDpX = currentConfig.viewportOffset.x
                startPanDpY = currentConfig.viewportOffset.y
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount >= 2) {
                    isDragging = false
                    isPinching = true
                    hasMoved = true
                    pinchStartDist = pointerDist(event).coerceAtLeast(10f)
                    pinchStartScale = currentConfig.scale.coerceIn(0.2f, 5.0f)
                    pinchMidX = (event.getX(0) + event.getX(1)) / 2f
                    pinchMidY = (event.getY(0) + event.getY(1)) / 2f
                    pinchStartPanDpX = currentConfig.viewportOffset.x
                    pinchStartPanDpY = currentConfig.viewportOffset.y
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isPinching && event.pointerCount >= 2) {
                    val dist = pointerDist(event).coerceAtLeast(10f)
                    val newScale = (pinchStartScale * (dist / pinchStartDist)).coerceIn(0.2f, 5.0f)
                    val scaleRatio = newScale / pinchStartScale

                    val curMidX = (event.getX(0) + event.getX(1)) / 2f
                    val curMidY = (event.getY(0) + event.getY(1)) / 2f

                    val centerX = width / 2f
                    val centerY = height / 2f
                    val startPanPxX = pinchStartPanDpX * displayDensity
                    val startPanPxY = pinchStartPanDpY * displayDensity

                    // Keep pinch midpoint anchored in world space
                    val newPanPxX = (curMidX - centerX) - ((pinchMidX - centerX) - startPanPxX) * scaleRatio
                    val newPanPxY = (curMidY - centerY) - ((pinchMidY - centerY) - startPanPxY) * scaleRatio

                    onViewportChange(
                        ViewportOffset(newPanPxX / displayDensity, newPanPxY / displayDensity),
                        newScale
                    )
                } else if (isDragging && event.pointerCount == 1) {
                    val dxPx = event.x - dragStartX
                    val dyPx = event.y - dragStartY
                    if (hypot(dxPx.toDouble(), dyPx.toDouble()) > 8.0) {
                        hasMoved = true
                    }
                    if (hasMoved) {
                        onViewportChange(
                            ViewportOffset(
                                startPanDpX + dxPx / displayDensity,
                                startPanDpY + dyPx / displayDensity
                            ),
                            currentConfig.scale
                        )
                    }
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount <= 2) {
                    isPinching = false
                    val remainingIdx = if (event.actionIndex == 0) 1 else 0
                    if (remainingIdx < event.pointerCount) {
                        isDragging = true
                        dragStartX = event.getX(remainingIdx)
                        dragStartY = event.getY(remainingIdx)
                        startPanDpX = currentConfig.viewportOffset.x
                        startPanDpY = currentConfig.viewportOffset.y
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val wasTap = !hasMoved && event.actionMasked == MotionEvent.ACTION_UP
                isDragging = false
                isPinching = false
                if (wasTap) {
                    onTap()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun pointerDist(event: MotionEvent): Float {
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return hypot(dx.toDouble(), dy.toDouble()).toFloat()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val now = System.nanoTime()
        val dtSec = if (lastFrameNanos == 0L || isDragging || isPinching) {
            0.0
        } else {
            (now - lastFrameNanos) / 1_000_000_000.0
        }
        lastFrameNanos = now

        val driftOffset = motionController.step(
            dtSec = dtSec,
            driftSpeed = currentConfig.driftSpeed,
            angleDeg = currentConfig.driftAngleDeg,
            directionMode = currentConfig.driftDirectionMode,
            pattern = currentConfig.pattern,
            parallaxEnabled = false
        )

        PatternLayoutEngine.renderToCanvas(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            config = currentConfig,
            driftOffsetDp = driftOffset,
            assetManager = assetManager,
            systemIsDark = systemIsDark,
            onAssetReady = { post { invalidate() } }
        )

        if (currentConfig.driftSpeed > 0.01f && !isDragging && !isPinching) {
            postInvalidateOnAnimation()
        }
    }
}

@Composable
fun WallpaperPreviewCanvas(
    config: WallpaperConfig,
    systemIsDark: Boolean,
    assetManager: EmojiAssetManager,
    onViewportChange: (ViewportOffset, Float) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            LivePreviewView(ctx, assetManager, onViewportChange, onTap).apply {
                updateConfig(config, systemIsDark)
            }
        },
        update = { view ->
            view.updateCallbacks(onViewportChange, onTap)
            view.updateConfig(config, systemIsDark)
        }
    )
}
