package com.ldlywt.note.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.moriafly.salt.ui.SaltColors

fun liquidGlassColors(colors: SaltColors, isDarkTheme: Boolean): SaltColors =
    SaltColors(
        highlight = colors.highlight,
        text = colors.text,
        subText = colors.subText,
        background = Color.Transparent,
        subBackground = colors.subBackground.copy(alpha = if (isDarkTheme) 0.72f else 0.78f),
        popup = colors.popup.copy(alpha = if (isDarkTheme) 0.9f else 0.94f),
        stroke = (if (isDarkTheme) Color.White else colors.highlight)
            .copy(alpha = if (isDarkTheme) 0.22f else 0.24f)
    )

fun liquidGlassMaterialColors(colors: SaltColors, isDarkTheme: Boolean): ColorScheme {
    val baseScheme = if (isDarkTheme) darkColorScheme() else lightColorScheme()
    return baseScheme.copy(
        primary = colors.highlight,
        onPrimary = Color.White,
        primaryContainer = colors.highlight.copy(alpha = 0.22f),
        onPrimaryContainer = colors.text,
        secondary = colors.highlight,
        onSecondary = Color.White,
        secondaryContainer = colors.highlight.copy(alpha = 0.16f),
        onSecondaryContainer = colors.text,
        tertiary = colors.highlight,
        onTertiary = Color.White,
        tertiaryContainer = colors.highlight.copy(alpha = 0.16f),
        onTertiaryContainer = colors.text,
        background = Color.Transparent,
        onBackground = colors.text,
        surface = colors.subBackground,
        onSurface = colors.text,
        surfaceVariant = colors.subBackground,
        onSurfaceVariant = colors.subText,
        surfaceDim = colors.subBackground,
        surfaceBright = colors.subBackground,
        surfaceContainerLowest = colors.subBackground,
        surfaceContainerLow = colors.subBackground,
        surfaceContainer = colors.subBackground,
        surfaceContainerHigh = colors.subBackground,
        surfaceContainerHighest = colors.subBackground,
        outline = colors.stroke,
        error = Color(0xFFB3261E),
        onError = Color.White,
        surfaceTint = colors.highlight
    )
}

@Composable
fun LiquidGlassBackdrop(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width == 0f || size.height == 0f) return@Canvas

        val radius = size.maxDimension * 0.62f
        val baseColors = if (isDarkTheme) {
            listOf(Color(0xFF091321), Color(0xFF11182A), Color(0xFF1A1428))
        } else {
            listOf(Color(0xFFF4F9FF), Color(0xFFEFF2FC), Color(0xFFFCF5FC))
        }
        drawRect(
            brush = Brush.linearGradient(
                colors = baseColors,
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )

        val blueGlow = if (isDarkTheme) Color(0xFF3D86D8) else Color(0xFF7CCBFF)
        val violetGlow = if (isDarkTheme) Color(0xFF7658BE) else Color(0xFFBFA6FF)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(blueGlow.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.18f),
                radius = radius
            ),
            center = Offset(size.width * 0.12f, size.height * 0.18f),
            radius = radius
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(violetGlow.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.9f, size.height * 0.82f),
                radius = radius
            ),
            center = Offset(size.width * 0.9f, size.height * 0.82f),
            radius = radius
        )
    }
}
