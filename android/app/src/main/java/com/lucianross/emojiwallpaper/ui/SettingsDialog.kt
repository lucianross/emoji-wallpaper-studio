package com.lucianross.emojiwallpaper.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucianross.emojiwallpaper.model.ThemeMode
import com.lucianross.emojiwallpaper.model.WallpaperConfig
import com.lucianross.emojiwallpaper.i18n.AppI18n
import com.lucianross.emojiwallpaper.render.ThemeColorResolver
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    config: WallpaperConfig,
    systemIsDark: Boolean,
    isWallpaperActive: Boolean,
    onUpdateConfig: (WallpaperConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val resolved = ThemeColorResolver.resolve(config, systemIsDark)
    val brightnessPct = (config.darkBrightness * 100).roundToInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("壁纸全局设置", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. 3-State Day / Night / Auto Mode
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("日夜主题模式", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (resolved.isDarkActive) "当前：黑夜" else "当前：白天",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.themeMode == mode,
                                onClick = { onUpdateConfig(config.copy(themeMode = mode)) },
                                label = { Text(mode.displayName, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = when (config.themeMode) {
                            ThemeMode.DAY -> "强制使用浅色白天配色（100% 亮度）"
                            ThemeMode.NIGHT -> "强制使用深色夜间配色并应用夜间亮度"
                            ThemeMode.AUTO -> "自动跟随三星 One UI 系统深色模式实时切换"
                        },
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                HorizontalDivider()

                // 2. Dark Mode Brightness Slider (20% ~ 100%)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("黑夜模式整体亮度", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "$brightnessPct%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = config.darkBrightness.coerceIn(0.20f, 1.0f),
                        onValueChange = { onUpdateConfig(config.copy(darkBrightness = it.coerceIn(0.20f, 1.0f))) },
                        valueRange = 0.20f..1.00f
                    )
                    Text(
                        text = if (resolved.isDarkActive) {
                            "夜间压暗已生效：当前壁纸以 $brightnessPct% 亮度渲染"
                        } else {
                            "白天状态下自动保持 100% 亮度，进入黑夜模式后按 $brightnessPct% 渲染"
                        },
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                HorizontalDivider()

                // 3. UI Layout Scale Slider (0.70x ~ 1.15x, step 0.05x)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val snappedScale = ((config.uiScale.coerceIn(0.70f, 1.15f) * 20f).roundToInt() / 20f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("UI 布局缩放", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format("%.2fx", snappedScale),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (kotlin.math.abs(snappedScale - 1.0f) >= 0.01f) {
                                TextButton(
                                    onClick = { onUpdateConfig(config.copy(uiScale = 1.00f)) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("恢复默认", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    Slider(
                        value = snappedScale,
                        onValueChange = { raw ->
                            val stepped = ((raw.coerceIn(0.70f, 1.15f) * 20f).roundToInt() / 20f)
                            onUpdateConfig(config.copy(uiScale = stepped))
                        },
                        valueRange = 0.70f..1.15f,
                        steps = 8
                    )
                    Text(
                        text = "缩小可让控制面板更紧凑，适配系统大字体防拥挤（默认 1.00x）",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                HorizontalDivider()

                // 4. Power-Saving & LTPO Refresh Rate Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("省电与性能调节", fontSize = 13.sp, fontWeight = FontWeight.Bold)

                    Text("桌面动态帧率上限 (适配 LTPO 屏幕降频)", fontSize = 11.sp, color = Color.Gray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            12 to "12fps",
                            24 to "24fps",
                            30 to "30fps",
                            60 to "60fps"
                        ).forEach { (fps, label) ->
                            FilterChip(
                                selected = config.targetFps == fps,
                                onClick = { onUpdateConfig(config.copy(targetFps = fps)) },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("低电量自动冻结动画", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("低于阈值或省电模式时转为零功耗静态壁纸", fontSize = 10.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = config.lowBatteryFreezeEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(lowBatteryFreezeEnabled = it)) }
                        )
                    }

                    if (config.lowBatteryFreezeEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("冻结阈值:", fontSize = 11.sp, color = Color.Gray)
                            listOf(15, 20, 30).forEach { threshold ->
                                FilterChip(
                                    selected = config.lowBatteryThreshold == threshold,
                                    onClick = { onUpdateConfig(config.copy(lowBatteryThreshold = threshold)) },
                                    label = { Text("$threshold%", fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("机身发热自动降频保护", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("中度及以上发热时临时降至 15fps", fontSize = 10.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = config.thermalThrottleEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(thermalThrottleEnabled = it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("渲染节能模式 (RGB_565)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("常规平铺采用半带宽离屏整图缓存", fontSize = 10.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = config.renderPowerSaveEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(renderPowerSaveEnabled = it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("锁屏时降低帧率 (12fps)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("锁屏界面自动降至 12fps 进一步省电", fontSize = 10.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = config.lockscreenLowFpsEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(lockscreenLowFpsEnabled = it)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("夜间 AMOLED 纯黑背景", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("黑夜模式下将底色替换为 #000000 纯黑省电", fontSize = 10.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = config.amoledPureBlackEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(amoledPureBlackEnabled = it)) }
                        )
                    }
                }

                HorizontalDivider()

                // 3.5 Language Selector (7 languages) & Built-in Tutorial
                val i18n = AppI18n.get(config.language)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = i18n.languageLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppI18n.SUPPORTED.forEach { (code, shortLabel) ->
                            val selected = i18n.code == code
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdateConfig(config.copy(language = code)) }
                            ) {
                                Text(
                                    text = shortLabel,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = i18n.tutorialTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            i18n.tutorialBullets.forEach { line ->
                                Text(
                                    text = "• $line",
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 4. Status Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isWallpaperActive) "桌面壁纸状态：已启用（修改实时同步）" else "桌面壁纸状态：尚未设为系统动态壁纸",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text("版本：v2.5.1", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成", fontWeight = FontWeight.Bold)
            }
        }
    )
}
