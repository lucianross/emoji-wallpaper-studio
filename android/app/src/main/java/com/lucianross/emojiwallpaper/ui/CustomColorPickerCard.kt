package com.lucianross.emojiwallpaper.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucianross.emojiwallpaper.model.ColorPalette
import com.lucianross.emojiwallpaper.i18n.AppI18n
import com.lucianross.emojiwallpaper.render.ThemeColorResolver

private enum class ColorTarget {
    BACKGROUND,
    OUTLINE
}

@Composable
fun CustomColorPickerCard(
    palette: ColorPalette,
    language: String = "",
    onPaletteChange: (ColorPalette) -> Unit
) {
    val i18n = AppI18n.get(language)
    var target by remember { mutableStateOf(ColorTarget.BACKGROUND) }
    val activeHex = if (target == ColorTarget.BACKGROUND) palette.bg else palette.outline

    val initialHsv = remember(activeHex, target) { ThemeColorResolver.hexToHsv(activeHex) }
    var hue by remember(target) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(target) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(target) { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(target) { mutableStateOf(activeHex.uppercase()) }

    LaunchedEffect(activeHex) {
        if (!hexInput.equals(activeHex, ignoreCase = true)) {
            val hsv = ThemeColorResolver.hexToHsv(activeHex)
            hue = hsv[0]
            sat = hsv[1]
            value = hsv[2]
            hexInput = activeHex.uppercase()
        }
    }

    fun applyHsv(newH: Float, newS: Float, newV: Float) {
        hue = newH.coerceIn(0f, 360f)
        sat = newS.coerceIn(0f, 1f)
        value = newV.coerceIn(0f, 1f)
        val newHex = ThemeColorResolver.hsvToHex(hue, sat, value)
        hexInput = newHex
        val updated = if (target == ColorTarget.BACKGROUND) {
            palette.copy(id = "custom", name = "自定义配色", bg = newHex)
        } else {
            palette.copy(id = "custom", name = "自定义配色", outline = newHex)
        }
        onPaletteChange(updated)
    }

    val rgb = ThemeColorResolver.parseHexRgb(activeHex) ?: intArrayOf(180, 202, 184)
    val contrast = ThemeColorResolver.computeContrastRatio(palette.bg, palette.outline)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(i18n.customPalette, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${i18n.contrastLabel} ${String.format("%.2f", contrast)}:1",
                    fontSize = 11.sp,
                    color = if (contrast >= 3.0) Color(0xFF2E7D32) else Color(0xFFD84315),
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Target toggle: Background vs Outline
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = target == ColorTarget.BACKGROUND,
                    onClick = { target = ColorTarget.BACKGROUND },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(AndroidColor.parseColor(palette.bg)))
                                .border(1.dp, Color.Gray, CircleShape)
                        )
                    },
                    label = { Text(i18n.bgLabel, fontSize = 12.sp) }
                )
                FilterChip(
                    selected = target == ColorTarget.OUTLINE,
                    onClick = { target = ColorTarget.OUTLINE },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(AndroidColor.parseColor(palette.outline)))
                                .border(1.dp, Color.Gray, CircleShape)
                        )
                    },
                    label = { Text(i18n.outlineLabel, fontSize = 12.sp) }
                )
            }

            // 1. Interactive 2D Saturation/Value Square
            val pureHueColor = Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .pointerInput(target) {
                        detectTapGestures { offset ->
                            val newS = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val newV = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                            applyHsv(hue, newS, newV)
                        }
                    }
                    .pointerInput(target) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val newS = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val newV = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            applyHsv(hue, newS, newV)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor))
                    )
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                    )
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawCircle(
                        color = Color.White,
                        radius = 18f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.4f),
                        radius = 21f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2f)
                    )
                }
            }

            // 2. Hue Rainbow Bar
            val hueColors = remember {
                listOf(
                    Color.Red, Color.Yellow, Color.Green,
                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(50))
                    .pointerInput(target) {
                        detectTapGestures { offset ->
                            val newH = ((offset.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                            applyHsv(newH, sat, value)
                        }
                    }
                    .pointerInput(target) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val newH = ((change.position.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                            applyHsv(newH, sat, value)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRect(brush = Brush.horizontalGradient(hueColors))
                    val hx = (hue / 360f) * size.width
                    drawCircle(
                        color = Color.White,
                        radius = size.height / 2f - 2f,
                        center = Offset(hx, size.height / 2f),
                        style = Stroke(width = 4f)
                    )
                }
            }

            // 3. Exact #RRGGBB Input + RGB display
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().take(7)
                        hexInput = cleaned
                        val normalized = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
                        if (Regex("^#[0-9A-F]{6}$").matches(normalized)) {
                            val hsv = ThemeColorResolver.hexToHsv(normalized)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                            val updated = if (target == ColorTarget.BACKGROUND) {
                                palette.copy(id = "custom", name = "自定义配色", bg = normalized)
                            } else {
                                palette.copy(id = "custom", name = "自定义配色", outline = normalized)
                            }
                            onPaletteChange(updated)
                        }
                    },
                    label = { Text(i18n.hexLabel, fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "RGB(${rgb[0]}, ${rgb[1]}, ${rgb[2]})",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (ThemeColorResolver.isDarkColorHex(activeHex)) i18n.darkPolarity else i18n.lightPolarity,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
