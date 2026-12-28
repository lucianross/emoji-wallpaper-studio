package com.lucianross.emojiwallpaper.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lucianross.emojiwallpaper.data.Presets
import com.lucianross.emojiwallpaper.data.WallpaperConfigStore
import com.lucianross.emojiwallpaper.i18n.AppI18n
import com.lucianross.emojiwallpaper.model.DriftDirectionMode
import com.lucianross.emojiwallpaper.model.EmojiItem
import com.lucianross.emojiwallpaper.model.EmojiStyle
import com.lucianross.emojiwallpaper.model.PatternType
import com.lucianross.emojiwallpaper.model.ViewportOffset
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import com.lucianross.emojiwallpaper.render.EmojiAssetManager
import com.lucianross.emojiwallpaper.render.ThemeColorResolver
import com.lucianross.emojiwallpaper.service.EmojiWallpaperService
import java.text.BreakIterator
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class EditorTab(val title: String) {
    EMOJI("元素"),
    PATTERNS("排版"),
    COLORS("配色"),
    MOTION("动效")
}

private const val MAX_ELEMENTS = 14

class MainActivity : ComponentActivity() {

    private lateinit var configStore: WallpaperConfigStore
    private lateinit var assetManager: EmojiAssetManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configStore = WallpaperConfigStore(applicationContext)
        assetManager = EmojiAssetManager(applicationContext)

        setContent {
            MaterialTheme {
                val config by configStore.configFlow.collectAsState()
                val baseDensity = LocalDensity.current
                val clampedUiScale = config.uiScale.coerceIn(0.70f, 1.15f)
                val effectiveDensity = Density(
                    density = baseDensity.density * clampedUiScale,
                    fontScale = baseDensity.fontScale.coerceAtMost(1.20f) * clampedUiScale
                )
                CompositionLocalProvider(LocalDensity provides effectiveDensity) {
                    EmojiWallpaperEditorScreen(
                    config = config,
                    assetManager = assetManager,
                    onUpdateConfig = { updated -> configStore.saveConfig(updated) },
                    onRandomize = {
                        val count = (2..4).random()
                        val styles = EmojiStyle.entries
                        val randomEmojis = Presets.ALL_EMOJIS.shuffled().take(count).mapIndexed { i, ch ->
                            EmojiItem("${ch}_${System.nanoTime()}_$i", ch, styles.random())
                        }
                        val randomPattern = PatternType.entries.random()
                        val randomPalette = Presets.COLOR_PALETTES.random()
                        val randomScale = (80..150).random() / 100f
                        configStore.saveConfig(
                            config.copy(
                                emojis = randomEmojis,
                                pattern = randomPattern,
                                palette = randomPalette,
                                scale = randomScale,
                                viewportOffset = ViewportOffset(0f, 0f)
                            )
                        )
                    },
                    onApplyLiveWallpaper = { launchLiveWallpaperPicker() }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        configStore.release()
        super.onDestroy()
    }

    private fun launchLiveWallpaperPicker() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this@MainActivity, EmojiWallpaperService::class.java)
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
    }
}

fun parseCustomInputTokens(input: String): List<String> {
    val rawTokens = input.trim().split(Regex("[\\s,，、；;。\\n\\t]+")).filter { it.isNotBlank() }
    val result = mutableListOf<String>()
    for (token in rawTokens) {
        if (EmojiAssetManager.isWordElement(token)) {
            result.add(token)
        } else {
            val iterator = BreakIterator.getCharacterInstance()
            iterator.setText(token)
            var start = iterator.first()
            var end = iterator.next()
            while (end != BreakIterator.DONE) {
                val grapheme = token.substring(start, end).trim()
                if (grapheme.isNotEmpty()) {
                    result.add(grapheme)
                }
                start = end
                end = iterator.next()
            }
        }
    }
    return result
}

private fun isEmojiWallpaperActive(context: Context): Boolean {
    val info = WallpaperManager.getInstance(context).wallpaperInfo ?: return false
    return info.packageName == context.packageName &&
        info.serviceName == EmojiWallpaperService::class.java.name
}

@Composable
private fun EmojiWallpaperEditorScreen(
    config: WallpaperConfig,
    assetManager: EmojiAssetManager,
    onUpdateConfig: (WallpaperConfig) -> Unit,
    onRandomize: () -> Unit,
    onApplyLiveWallpaper: () -> Unit
) {
    var activeTab by remember { mutableStateOf(EditorTab.EMOJI) }
    var isSheetExpanded by remember { mutableStateOf(true) }
    var isCleanView by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val systemIsDark = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    var isWallpaperActive by remember { mutableStateOf(isEmojiWallpaperActive(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isWallpaperActive = isEmojiWallpaperActive(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val resolvedTheme = ThemeColorResolver.resolve(config, systemIsDark)
    val accentColor = remember(resolvedTheme.effectivePalette.outline) {
        try {
            Color(AndroidColor.parseColor(resolvedTheme.effectivePalette.outline))
        } catch (_: Exception) {
            Color(0xFF76987F)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Live Interactive Preview (Single-finger pan + Two-finger pinch-to-zoom)
        WallpaperPreviewCanvas(
            config = config,
            systemIsDark = systemIsDark,
            assetManager = assetManager,
            onViewportChange = { offset, newScale ->
                onUpdateConfig(
                    config.copy(
                        viewportOffset = offset,
                        scale = newScale.coerceIn(0.2f, 5.0f)
                    )
                )
            },
            onTap = {
                if (isCleanView) isCleanView = false
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Clean view pill
        if (isCleanView) {
            Surface(
                onClick = { isCleanView = false },
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppI18n.get(config.language).tapToShow, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 3. Top App Bar with Settings Gear
        AnimatedVisibility(
            visible = !isCleanView,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.88f),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "Emoji Wallpaper Studio",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color(0xFF1A1C1E),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "全局设置")
                    }
                    FilledTonalIconButton(onClick = { isCleanView = true }) {
                        Icon(Icons.Rounded.Visibility, contentDescription = "纯净预览")
                    }
                    FilledTonalIconButton(onClick = onRandomize) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "随机灵感")
                    }
                }
            }
        }

        // 4. Material 3 Bottom Sheet
        AnimatedVisibility(
            visible = !isCleanView,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isSheetExpanded = !isSheetExpanded }
                            .padding(vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Gray.copy(alpha = 0.35f))
                        )
                        IconButton(
                            onClick = { isSheetExpanded = !isSheetExpanded },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp)
                                .size(28.dp)
                        ) {
                            Icon(
                                if (isSheetExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                contentDescription = null
                            )
                        }
                    }

                    // Prominent Action Row: Randomize + Apply Wallpaper (Always visible above tabs)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onRandomize,
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(AppI18n.get(config.language).randomize, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onApplyLiveWallpaper,
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (isWallpaperActive) Icons.Rounded.CheckCircle else Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isWallpaperActive) AppI18n.get(config.language).wallpaperActive else AppI18n.get(config.language).setWallpaper,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isSheetExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 310.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            when (activeTab) {
                                EditorTab.EMOJI -> EmojiTabContent(
                                    emojis = config.emojis,
                                    language = config.language,
                                    onEmojisChange = { onUpdateConfig(config.copy(emojis = it)) }
                                )
                                EditorTab.PATTERNS -> PatternsTabContent(
                                    config = config,
                                    onUpdateConfig = onUpdateConfig
                                )
                                EditorTab.COLORS -> ColorsTabContent(
                                    config = config,
                                    onUpdateConfig = onUpdateConfig
                                )
                                EditorTab.MOTION -> MotionTabContent(
                                    config = config,
                                    onUpdateConfig = onUpdateConfig
                                )
                            }
                        }
                    }

                    val tabI18n = AppI18n.get(config.language)
                    NavigationBar(containerColor = Color.Transparent) {
                        NavigationBarItem(
                            selected = activeTab == EditorTab.EMOJI,
                            onClick = { activeTab = EditorTab.EMOJI; isSheetExpanded = true },
                            icon = { Icon(Icons.Rounded.EmojiEmotions, contentDescription = null) },
                            label = { Text(tabI18n.tabEmoji, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = activeTab == EditorTab.PATTERNS,
                            onClick = { activeTab = EditorTab.PATTERNS; isSheetExpanded = true },
                            icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                            label = { Text(tabI18n.tabPatterns, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = activeTab == EditorTab.COLORS,
                            onClick = { activeTab = EditorTab.COLORS; isSheetExpanded = true },
                            icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                            label = { Text(tabI18n.tabColors, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = activeTab == EditorTab.MOTION,
                            onClick = { activeTab = EditorTab.MOTION; isSheetExpanded = true },
                            icon = { Icon(Icons.Rounded.Animation, contentDescription = null) },
                            label = { Text(tabI18n.tabMotion, maxLines = 1) }
                        )
                    }
                }
            }
        }

        if (showSettingsDialog) {
            SettingsDialog(
                config = config,
                systemIsDark = systemIsDark,
                isWallpaperActive = isWallpaperActive,
                onUpdateConfig = onUpdateConfig,
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmojiTabContent(
    emojis: List<EmojiItem>,
    language: String,
    onEmojisChange: (List<EmojiItem>) -> Unit
) {
    val i18n = AppI18n.get(language)
    fun styleLabel(s: EmojiStyle): String = when (s) {
        EmojiStyle.OUTLINE -> i18n.styleOutline
        EmojiStyle.VECTOR -> i18n.styleVector
        EmojiStyle.NATIVE -> i18n.styleNative
    }
    var customInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${i18n.selectedPrefix} (${emojis.size}/$MAX_ELEMENTS)", fontSize = 11.sp, color = Color.Gray)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val allSameStyle = emojis.map { it.style }.distinct().singleOrNull()
            EmojiStyle.entries.forEach { style ->
                FilterChip(
                    selected = allSameStyle == style,
                    onClick = {
                        onEmojisChange(emojis.map { it.copy(style = style) })
                    },
                    label = { Text(styleLabel(style), fontSize = 11.sp) }
                )
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            emojis.forEachIndexed { index, item ->
                Surface(
                    onClick = {
                        val nextStyle = when (item.style) {
                            EmojiStyle.OUTLINE -> EmojiStyle.VECTOR
                            EmojiStyle.VECTOR -> EmojiStyle.NATIVE
                            EmojiStyle.NATIVE -> EmojiStyle.OUTLINE
                        }
                        val next = emojis.toMutableList()
                        next[index] = item.copy(style = nextStyle)
                        onEmojisChange(next)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(item.char, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(styleLabel(item.style), fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                        if (emojis.size > 1) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "移除",
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable {
                                        val next = emojis.toMutableList()
                                        next.removeAt(index)
                                        onEmojisChange(next)
                                    }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { customInput = it },
                placeholder = { Text(i18n.inputHint, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = {
                    val tokens = parseCustomInputTokens(customInput)
                    if (tokens.isNotEmpty()) {
                        val combined = emojis.toMutableList()
                        for (t in tokens) {
                            if (combined.size < MAX_ELEMENTS) {
                                combined.add(EmojiItem("${t}_${System.nanoTime()}", t, EmojiStyle.OUTLINE))
                            }
                        }
                        onEmojisChange(combined)
                        customInput = ""
                    }
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "添加元素")
            }
        }

        Presets.EMOJI_CATEGORIES.forEach { category ->
            Text("${category.icon} ${category.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                category.emojis.forEach { ch ->
                    val selected = emojis.any { it.char == ch }
                    Surface(
                        onClick = {
                            if (selected) {
                                if (emojis.size > 1) {
                                    onEmojisChange(emojis.filterNot { it.char == ch })
                                }
                            } else if (emojis.size < MAX_ELEMENTS) {
                                onEmojisChange(emojis + EmojiItem("${ch}_${System.nanoTime()}", ch, EmojiStyle.OUTLINE))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(ch, fontSize = 22.sp, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PatternsTabContent(
    config: WallpaperConfig,
    onUpdateConfig: (WallpaperConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(AppI18n.get(config.language).tabPatterns, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
            FilterChip(
                selected = false,
                onClick = {
                    onUpdateConfig(config.copy(viewportOffset = ViewportOffset(0f, 0f), scale = 1.0f))
                },
                leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(AppI18n.get(config.language).resetCenter, fontSize = 11.sp) }
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PatternType.entries.forEach { pattern ->
                FilterChip(
                    selected = config.pattern == pattern,
                    onClick = { onUpdateConfig(config.copy(pattern = pattern)) },
                    label = { Text(pattern.displayName) }
                )
            }
        }

        Text("${AppI18n.get(config.language).currentPalette}: ${String.format("%.2fx", config.scale)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
        Slider(
            value = config.scale,
            onValueChange = { onUpdateConfig(config.copy(scale = it.coerceIn(0.2f, 5.0f))) },
            valueRange = 0.2f..3.0f
        )

        Text("Presets", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Presets.PRESET_COMBINATIONS.forEach { preset ->
                FilterChip(
                    selected = false,
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                emojis = preset.toEmojiItems(),
                                pattern = preset.pattern,
                                scale = preset.scale,
                                viewportOffset = ViewportOffset(0f, 0f),
                                palette = Presets.paletteById(preset.paletteId)
                            )
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("${preset.emojis.first()} ${preset.name}") }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorsTabContent(
    config: WallpaperConfig,
    onUpdateConfig: (WallpaperConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${AppI18n.get(config.language).currentPalette}: ${config.palette.name}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            FilterChip(
                selected = false,
                onClick = {
                    onUpdateConfig(
                        config.copy(
                            palette = config.palette.copy(
                                bg = config.palette.outline,
                                outline = config.palette.bg
                            )
                        )
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(AppI18n.get(config.language).swapColors) }
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Presets.COLOR_PALETTES.forEach { palette ->
                val isSelected = config.palette.id == palette.id
                val bg = Color(AndroidColor.parseColor(palette.bg))
                val outline = Color(AndroidColor.parseColor(palette.outline))

                Surface(
                    onClick = { onUpdateConfig(config.copy(palette = palette)) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.border(
                        width = if (isSelected) 2.dp else 0.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(3.dp, outline, CircleShape)
                        )
                        Text(palette.name, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        CustomColorPickerCard(
            palette = config.palette,
            language = config.language,
            onPaletteChange = { updatedPalette ->
                onUpdateConfig(config.copy(palette = updatedPalette))
            }
        )
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotionTabContent(
    config: WallpaperConfig,
    onUpdateConfig: (WallpaperConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val mI18n = AppI18n.get(config.language)
        val speedPct = (config.driftSpeed * 100).roundToInt()
        val speedLabel = when {
            speedPct <= 1 -> mI18n.speedPaused
            speedPct <= 35 -> mI18n.speedSlow
            speedPct <= 70 -> mI18n.speedMedium
            else -> mI18n.speedFast
        }

        Text("${mI18n.driftSpeed}: $speedPct% ($speedLabel)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Slider(
            value = config.driftSpeed,
            onValueChange = { onUpdateConfig(config.copy(driftSpeed = it)) },
            valueRange = 0f..1f
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(mI18n.speedPaused to 0f, mI18n.speedSlow to 0.25f, mI18n.speedMedium to 0.55f, mI18n.speedFast to 0.90f).forEach { (label, spd) ->
                FilterChip(
                    selected = abs(config.driftSpeed - spd) < 0.04f,
                    onClick = { onUpdateConfig(config.copy(driftSpeed = spd)) },
                    label = { Text(label) }
                )
            }
        }

        Text(AppI18n.get(config.language).driftMode, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DriftDirectionMode.entries.forEach { mode ->
                val modeLabel = if (mode == DriftDirectionMode.FIXED_ANGLE) mI18n.modeFixed else mI18n.modeBreathing
                FilterChip(
                    selected = config.driftDirectionMode == mode,
                    onClick = { onUpdateConfig(config.copy(driftDirectionMode = mode)) },
                    label = { Text(modeLabel) }
                )
            }
        }

        if (config.driftDirectionMode == DriftDirectionMode.FIXED_ANGLE) {
            val deg = config.driftAngleDeg.roundToInt()
            Text("${deg}°", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
            Slider(
                value = config.driftAngleDeg,
                onValueChange = { onUpdateConfig(config.copy(driftAngleDeg = it)) },
                valueRange = 0f..360f
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("↑" to 270f, "↓" to 90f, "←" to 180f, "→" to 0f, "↗" to 315f, "↘" to 45f).forEach { (label, angle) ->
                    FilterChip(
                        selected = abs(config.driftAngleDeg - angle) < 5f,
                        onClick = { onUpdateConfig(config.copy(driftAngleDeg = angle)) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(AppI18n.get(config.language).parallaxTitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(AppI18n.get(config.language).parallaxSub, fontSize = 11.sp, color = Color.Gray)
            }
            Switch(
                checked = config.parallaxEnabled,
                onCheckedChange = { onUpdateConfig(config.copy(parallaxEnabled = it)) }
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
