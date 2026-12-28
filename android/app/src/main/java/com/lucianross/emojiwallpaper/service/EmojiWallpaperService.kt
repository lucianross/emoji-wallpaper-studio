package com.lucianross.emojiwallpaper.service

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.view.Surface
import android.view.SurfaceHolder
import com.lucianross.emojiwallpaper.data.WallpaperConfigStore
import com.lucianross.emojiwallpaper.model.PatternType
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import com.lucianross.emojiwallpaper.render.DriftMotionController
import com.lucianross.emojiwallpaper.render.EmojiAssetManager
import com.lucianross.emojiwallpaper.render.PatternLayoutEngine
import com.lucianross.emojiwallpaper.render.ThemeColorResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Native Android Live Wallpaper Service (v2.3.0).
 * - Dynamic Surface.setFrameRate() negotiation (API 30+) for LTPO screens (e.g. Galaxy S24+)
 * - 60fps parallax swipe boost (300ms) -> drops back to user targetFps (default 24fps)
 * - Releases frame rate (0f) when static, screen-off, or frozen by low battery / power save
 * - Thermal throttling listener (API 29+) caps FPS to 15fps on moderate+ thermal status
 * - Render power-save offscreen buffer for non-lens patterns
 */
class EmojiWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = EmojiEngine()

    inner class EmojiEngine : Engine() {
        private val mainHandler = Handler(Looper.getMainLooper())
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private lateinit var configStore: WallpaperConfigStore
        private lateinit var assetManager: EmojiAssetManager
        private lateinit var powerManager: PowerManager
        private lateinit var keyguardManager: KeyguardManager
        private val motionController = DriftMotionController()

        private var currentConfig = WallpaperConfig()
        private var screenWidth = 0
        private var screenHeight = 0

        private var isVisible = false
        private var isRunning = false
        private var lastFrameNanos = 0L
        private var configJob: Job? = null
        private var lastSystemDark = false

        private var isLowBatteryOrPowerSave = false
        private var isThermalThrottled = false
        private var isSwipeBoostActive = false
        private var lastAppliedSurfaceFps = -1f

        // Render power-save offscreen periodic tile cache for non-lens patterns (zero-GC modulo tiling)
        private var cachedBuffer: Bitmap? = null
        private var stagingBuffer: Bitmap? = null
        private var cachedSpec: PatternLayoutEngine.PeriodicTileSpec? = null
        private var cachedBufferDirty = true
        private var bufferGeneration = 0L
        private val bufferBuildExecutor = Executors.newSingleThreadExecutor()
        private val isBuildingBuffer = AtomicBoolean(false)
        private val bufferPaint = Paint(Paint.FILTER_BITMAP_FLAG)

        private val swipeBoostResetRunnable = Runnable {
            isSwipeBoostActive = false
            updateSurfaceFrameRate()
        }

        private val componentCallback = object : ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: Configuration) {
                val nowDark = (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                if (nowDark != lastSystemDark) {
                    lastSystemDark = nowDark
                    cachedBufferDirty = true
                    precacheCurrentEmojis()
                    if (isVisible) drawFrame()
                }
            }

            override fun onLowMemory() {}
            override fun onTrimMemory(level: Int) {}
        }

        private val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                refreshPowerState(intent)
            }
        }

        private val thermalListener: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            PowerManager.OnThermalStatusChangedListener { status ->
                val throttled = status >= PowerManager.THERMAL_STATUS_MODERATE
                if (throttled != isThermalThrottled) {
                    isThermalThrottled = throttled
                    mainHandler.post { updateSurfaceFrameRate() }
                }
            }
        } else {
            null
        }

        private val frameRunnable = object : Runnable {
            override fun run() {
                if (!isVisible || !isRunning || isAnimationFrozen()) {
                    isRunning = false
                    updateSurfaceFrameRate()
                    return
                }
                drawFrame()
                val fps = computeEffectiveFps().coerceAtLeast(1)
                val delayMs = (1000L / fps).coerceAtLeast(16L)
                mainHandler.postDelayed(this, delayMs)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            configStore = WallpaperConfigStore(applicationContext)
            assetManager = EmojiAssetManager(applicationContext)
            powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            currentConfig = configStore.loadConfig()
            lastSystemDark = ThemeColorResolver.isSystemDarkMode(applicationContext)

            applicationContext.registerComponentCallbacks(componentCallback)

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            val stickyBattery = applicationContext.registerReceiver(powerReceiver, filter)
            refreshPowerState(stickyBattery)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListener is PowerManager.OnThermalStatusChangedListener) {
                try {
                    powerManager.addThermalStatusListener(thermalListener)
                } catch (_: Exception) {
                }
            }

            setOffsetNotificationsEnabled(true)

            configJob = scope.launch {
                configStore.configFlow.collect { updated ->
                    val assetsChanged = updated.emojis != currentConfig.emojis ||
                        updated.palette.outline != currentConfig.palette.outline ||
                        updated.themeMode != currentConfig.themeMode
                    val visualChanged = assetsChanged ||
                        updated.pattern != currentConfig.pattern ||
                        updated.scale != currentConfig.scale ||
                        updated.palette != currentConfig.palette ||
                        updated.darkBrightness != currentConfig.darkBrightness ||
                        updated.amoledPureBlackEnabled != currentConfig.amoledPureBlackEnabled ||
                        updated.renderPowerSaveEnabled != currentConfig.renderPowerSaveEnabled
                    val viewportReset = updated.viewportOffset != currentConfig.viewportOffset &&
                        updated.viewportOffset.x == 0f && updated.viewportOffset.y == 0f

                    val wasFrozen = isAnimationFrozen()
                    currentConfig = updated
                    if (viewportReset) {
                        motionController.reset()
                    }
                    if (visualChanged || viewportReset) {
                        cachedBufferDirty = true
                    }
                    if (assetsChanged) {
                        precacheCurrentEmojis()
                    }
                    updateSurfaceFrameRate()
                    if (isVisible) {
                        drawFrame()
                        if (wasFrozen && !isAnimationFrozen() && !isRunning) {
                            startLoop()
                        } else if (isAnimationFrozen()) {
                            stopLoop()
                        }
                    }
                }
            }
            precacheCurrentEmojis()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            if (width != screenWidth || height != screenHeight) {
                screenWidth = width
                screenHeight = height
                cachedBufferDirty = true
            }
            updateSurfaceFrameRate()
            if (isVisible) {
                drawFrame()
                startLoop()
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisible = visible
            if (visible) {
                lastSystemDark = ThemeColorResolver.isSystemDarkMode(applicationContext)
                refreshPowerState(null)
                lastFrameNanos = System.nanoTime()
                updateSurfaceFrameRate()
                drawFrame()
                startLoop()
            } else {
                stopLoop()
                applySurfaceFrameRate(0f)
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            motionController.launcherXOffset = xOffset
            motionController.launcherYOffset = yOffset

            if (isVisible && currentConfig.parallaxEnabled) {
                if (!isSwipeBoostActive) {
                    isSwipeBoostActive = true
                    updateSurfaceFrameRate()
                }
                mainHandler.removeCallbacks(swipeBoostResetRunnable)
                mainHandler.postDelayed(swipeBoostResetRunnable, 300L)

                if (isAnimationFrozen()) {
                    drawFrame()
                }
            }
        }

        override fun onDestroy() {
            stopLoop()
            mainHandler.removeCallbacks(swipeBoostResetRunnable)
            try {
                applicationContext.unregisterReceiver(powerReceiver)
            } catch (_: Exception) {
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListener is PowerManager.OnThermalStatusChangedListener) {
                try {
                    powerManager.removeThermalStatusListener(thermalListener)
                } catch (_: Exception) {
                }
            }
            applicationContext.unregisterComponentCallbacks(componentCallback)
            configJob?.cancel()
            scope.cancel()
            configStore.release()
            bufferBuildExecutor.shutdownNow()
            cachedBuffer?.recycle()
            cachedBuffer = null
            stagingBuffer?.recycle()
            stagingBuffer = null
            super.onDestroy()
        }

        private fun refreshPowerState(batteryIntent: Intent?) {
            val isPowerSave = powerManager.isPowerSaveMode
            var isLowBat = false
            if (batteryIntent != null) {
                val level = batteryIntent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryIntent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
                val status = batteryIntent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == android.os.BatteryManager.BATTERY_STATUS_FULL
                if (level >= 0 && scale > 0 && !isCharging) {
                    val pct = (level * 100f / scale).toInt()
                    isLowBat = pct <= currentConfig.lowBatteryThreshold
                }
            }
            val nowFrozen = isPowerSave || isLowBat
            if (nowFrozen != isLowBatteryOrPowerSave) {
                isLowBatteryOrPowerSave = nowFrozen
                if (isAnimationFrozen()) {
                    stopLoop()
                    updateSurfaceFrameRate()
                    if (isVisible) drawFrame()
                } else if (isVisible) {
                    updateSurfaceFrameRate()
                    startLoop()
                }
            }
        }

        private fun isAnimationFrozen(): Boolean {
            if (currentConfig.driftSpeed <= 0.01f) return true
            if (currentConfig.lowBatteryFreezeEnabled && isLowBatteryOrPowerSave) return true
            return false
        }

        private fun computeEffectiveFps(): Int {
            if (!isVisible || isAnimationFrozen()) return 0
            if (isSwipeBoostActive) return 60
            var fps = currentConfig.targetFps.coerceIn(12, 60)
            if (currentConfig.lockscreenLowFpsEnabled && keyguardManager.isKeyguardLocked) {
                fps = minOf(fps, 12)
            }
            if (currentConfig.thermalThrottleEnabled && isThermalThrottled) {
                fps = minOf(fps, 15)
            }
            return fps
        }

        private fun updateSurfaceFrameRate() {
            val fps = computeEffectiveFps().toFloat()
            applySurfaceFrameRate(fps)
        }

        private fun applySurfaceFrameRate(fps: Float) {
            if (abs(fps - lastAppliedSurfaceFps) < 0.1f) return
            lastAppliedSurfaceFps = fps
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val surface = surfaceHolder?.surface
                    if (surface != null && surface.isValid) {
                        surface.setFrameRate(fps, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)
                    }
                } catch (_: Exception) {
                }
            }
        }

        private fun precacheCurrentEmojis() {
            val resolved = ThemeColorResolver.resolve(currentConfig, lastSystemDark)
            assetManager.precacheEmojis(currentConfig.emojis, resolved.effectivePalette.outline) {
                mainHandler.post {
                    cachedBufferDirty = true
                    if (isVisible) drawFrame()
                }
            }
        }

        private fun startLoop() {
            if (isRunning || !isVisible || isAnimationFrozen()) return
            isRunning = true
            lastFrameNanos = System.nanoTime()
            updateSurfaceFrameRate()
            mainHandler.removeCallbacks(frameRunnable)
            mainHandler.post(frameRunnable)
        }

        private fun stopLoop() {
            isRunning = false
            mainHandler.removeCallbacks(frameRunnable)
        }

        private fun canUseCachedBuffer(): Boolean {
            if (!currentConfig.renderPowerSaveEnabled ||
                currentConfig.pattern == PatternType.CONVEX ||
                currentConfig.pattern == PatternType.CONCAVE ||
                screenWidth <= 0 || screenHeight <= 0
            ) {
                return false
            }
            val spec = PatternLayoutEngine.computePeriodicTileSpec(
                pattern = currentConfig.pattern,
                screenWidth = screenWidth.toFloat(),
                screenHeight = screenHeight.toFloat(),
                userScale = currentConfig.scale
            )
            return spec.tilePxW <= 3200 && spec.tilePxH <= 3200
        }

        private fun drawFrame() {
            if (screenWidth <= 0 || screenHeight <= 0) return

            val now = System.nanoTime()
            val dtSec = if (lastFrameNanos == 0L || isAnimationFrozen()) {
                0.0
            } else {
                (now - lastFrameNanos) / 1_000_000_000.0
            }
            lastFrameNanos = now

            val driftOffset = motionController.step(
                dtSec = dtSec,
                driftSpeed = if (isAnimationFrozen()) 0f else currentConfig.driftSpeed,
                angleDeg = currentConfig.driftAngleDeg,
                directionMode = currentConfig.driftDirectionMode,
                pattern = currentConfig.pattern,
                parallaxEnabled = currentConfig.parallaxEnabled
            )

            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockHardwareCanvas()
                if (canvas != null) {
                    if (canUseCachedBuffer()) {
                        drawWithPowerSaveBuffer(canvas, driftOffset)
                    } else {
                        PatternLayoutEngine.renderToCanvas(
                            canvas = canvas,
                            width = screenWidth.toFloat(),
                            height = screenHeight.toFloat(),
                            config = currentConfig,
                            driftOffsetDp = driftOffset,
                            assetManager = assetManager,
                            systemIsDark = lastSystemDark,
                            onAssetReady = {
                                mainHandler.post {
                                    cachedBufferDirty = true
                                    if (isVisible) drawFrame()
                                }
                            }
                        )
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                    }
                }
            }
        }

        private fun drawWithPowerSaveBuffer(
            targetCanvas: Canvas,
            driftOffset: DriftMotionController.DriftOffsetDp
        ) {
            val spec = PatternLayoutEngine.computePeriodicTileSpec(
                pattern = currentConfig.pattern,
                screenWidth = screenWidth.toFloat(),
                screenHeight = screenHeight.toFloat(),
                userScale = currentConfig.scale
            )
            val displayDensity = PatternLayoutEngine.computeDisplayDensity(screenWidth.toFloat())

            val needsFirstBuild = cachedBuffer == null || cachedBuffer!!.isRecycled
            val specChanged = cachedSpec != spec

            if (needsFirstBuild) {
                // Synchronous first-frame build only when no buffer exists yet
                val bmp = obtainReusableBuffer(null, spec.tilePxW, spec.tilePxH)
                val offCanvas = Canvas(bmp)
                PatternLayoutEngine.renderPeriodicTileToCanvas(
                    canvas = offCanvas,
                    spec = spec,
                    config = currentConfig,
                    assetManager = assetManager,
                    systemIsDark = lastSystemDark,
                    referenceScreenWidth = screenWidth.toFloat(),
                    onAssetReady = {
                        mainHandler.post {
                            cachedBufferDirty = true
                            if (isVisible) drawFrame()
                        }
                    }
                )
                cachedBuffer = bmp
                cachedSpec = spec
                cachedBufferDirty = false
            } else if (cachedBufferDirty || specChanged) {
                // Non-blocking background rebuild: keep rendering existing buffer until swap completes
                scheduleAsyncTileRebuild(spec)
            }

            val bmp = cachedBuffer ?: return
            val tileW = bmp.width.toFloat().coerceAtLeast(1f)
            val tileH = bmp.height.toFloat().coerceAtLeast(1f)

            val totalShiftX = screenWidth * 0.5f + (currentConfig.viewportOffset.x + driftOffset.x) * displayDensity
            val totalShiftY = screenHeight * 0.5f + (currentConfig.viewportOffset.y + driftOffset.y) * displayDensity

            val wrapX = ((totalShiftX % tileW) + tileW) % tileW
            val wrapY = ((totalShiftY % tileH) + tileH) % tileH

            // Draw at most 4 wrapped tiles to cover [0, screenWidth) x [0, screenHeight) with zero seam
            val xStarts = if (wrapX > 0f) floatArrayOf(wrapX - tileW, wrapX) else floatArrayOf(0f)
            val yStarts = if (wrapY > 0f) floatArrayOf(wrapY - tileH, wrapY) else floatArrayOf(0f)
            for (tx in xStarts) {
                if (tx >= screenWidth || tx + tileW <= 0f) continue
                for (ty in yStarts) {
                    if (ty >= screenHeight || ty + tileH <= 0f) continue
                    targetCanvas.drawBitmap(bmp, tx, ty, bufferPaint)
                }
            }
        }

        private fun obtainReusableBuffer(existing: Bitmap?, width: Int, height: Int): Bitmap {
            if (existing != null && !existing.isRecycled && existing.width == width && existing.height == height) {
                existing.eraseColor(Color.BLACK)
                return existing
            }
            existing?.recycle()
            return Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        }

        private fun scheduleAsyncTileRebuild(spec: PatternLayoutEngine.PeriodicTileSpec) {
            if (!isBuildingBuffer.compareAndSet(false, true)) return
            val gen = ++bufferGeneration
            val configSnapshot = currentConfig
            val darkSnapshot = lastSystemDark
            val refWidthSnapshot = screenWidth.toFloat()

            cachedBufferDirty = false
            bufferBuildExecutor.execute {
                try {
                    val targetBmp = obtainReusableBuffer(stagingBuffer, spec.tilePxW, spec.tilePxH)
                    stagingBuffer = targetBmp
                    val offCanvas = Canvas(targetBmp)
                    PatternLayoutEngine.renderPeriodicTileToCanvas(
                        canvas = offCanvas,
                        spec = spec,
                        config = configSnapshot,
                        assetManager = assetManager,
                        systemIsDark = darkSnapshot,
                        referenceScreenWidth = refWidthSnapshot,
                        onAssetReady = {
                            mainHandler.post {
                                cachedBufferDirty = true
                                if (isVisible) drawFrame()
                            }
                        }
                    )
                    mainHandler.post {
                        isBuildingBuffer.set(false)
                        if (gen == bufferGeneration) {
                            val oldActive = cachedBuffer
                            cachedBuffer = targetBmp
                            stagingBuffer = if (oldActive !== targetBmp) oldActive else null
                            cachedSpec = spec
                            if (isVisible) drawFrame()
                        }
                    }
                } catch (_: Exception) {
                    isBuildingBuffer.set(false)
                }
            }
        }
    }
}
