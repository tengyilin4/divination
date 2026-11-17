package com.guanxiang.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** 观象配色：深夜紫 + 星辉金 */
object C {
    val Bg = Color(0xFF150B26)
    val BgMid = Color(0xFF1E1038)
    val Card = Color(0xFF241541)
    val CardSoft = Color(0xFF2C1B4F)
    val Primary = Color(0xFF9B6BFF)
    val PrimaryDeep = Color(0xFF6D28D9)
    val Gold = Color(0xFFFFC96B)
    val Text = Color(0xFFF1EBFF)
    val TextDim = Color(0xFF9C8FBB)
    val Line = Color(0x26FFFFFF)
    val Green = Color(0xFF4ADE80)
    val Rose = Color(0xFFFF7A90)
}

val WoodColor = Color(0xFF4ADE80)
val FireColor = Color(0xFFFF6B81)
val EarthColor = Color(0xFFFFC96B)
val MetalColor = Color(0xFFE2E8F0)
val WaterColor = Color(0xFF60A5FA)

fun elementColor(name: String): Color = when (name) {
    "木" -> WoodColor
    "火" -> FireColor
    "土" -> EarthColor
    "金" -> MetalColor
    "水" -> WaterColor
    else -> C.Primary
}

@Composable
fun GuanxiangTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = C.Primary,
        onPrimary = Color.White,
        primaryContainer = C.PrimaryDeep,
        onPrimaryContainer = C.Text,
        secondary = C.Gold,
        onSecondary = Color(0xFF2A1B00),
        background = C.Bg,
        onBackground = C.Text,
        surface = C.Card,
        onSurface = C.Text,
        surfaceVariant = C.CardSoft,
        onSurfaceVariant = C.TextDim,
        outline = C.Line,
        error = C.Rose,
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

/** 全屏星空渐变底 */
@Composable
fun NightBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF241246), C.Bg, C.Bg)
                )
            )
    ) {
        content()
    }
}
