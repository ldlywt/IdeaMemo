package com.ldlywt.note.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val GlassPageBackground = Color.Transparent

@Composable
fun liquidGlassMaterialColors(
    scheme: ColorScheme,
    isDarkTheme: Boolean
): ColorScheme {
    val glassSurface = if (isDarkTheme) Color(0xD91B2735) else Color(0xD9FFFFFF)
    return scheme.copy(
        background = Color.Transparent,
        surface = glassSurface,
        surfaceVariant = if (isDarkTheme) Color(0xC9233040) else Color(0xCFEAF2FC),
        outline = if (isDarkTheme) Color(0x66FFFFFF) else Color(0x6681A9D2)
    )
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    paddingValues: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(24.dp)
    val fill = if (dark) {
        listOf(Color(0xD9233040), Color(0xB31C2A3A), Color(0xC9252B40))
    } else {
        listOf(Color(0xE6FFFFFF), Color(0xBFEFF6FF), Color(0xD9FFFFFF))
    }
    val edge = if (dark) Color.White.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.92f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(paddingValues)
            .shadow(14.dp, shape, ambientColor = Color(0x180D4D91), spotColor = Color(0x240D4D91))
            .clip(shape)
            .background(Brush.linearGradient(fill))
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(edge, edge.copy(alpha = 0.22f), edge.copy(alpha = 0.62f))
                    )
                ),
                shape
            ),
        content = content
    )
}

@Composable
fun LiquidGlassBackdrop(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val baseColors = if (isDarkTheme) {
            listOf(Color(0xFF101722), Color(0xFF172331), Color(0xFF201D2C))
        } else {
            listOf(Color(0xFFE9F2FC), Color(0xFFF4F6FC), Color(0xFFF5EDF5))
        }
        drawRect(
            brush = Brush.linearGradient(
                colors = baseColors,
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )

        val radius = size.maxDimension * 0.48f
        val blueGlow = if (isDarkTheme) Color(0xFF3477B2) else Color(0xFF78B7EA)
        val lilacGlow = if (isDarkTheme) Color(0xFF765996) else Color(0xFFD1B7E9)
        listOf(
            Offset(size.width * 0.08f, size.height * 0.16f) to blueGlow,
            Offset(size.width * 0.96f, size.height * 0.74f) to lilacGlow
        ).forEach { (center, color) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.3f), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                center = center,
                radius = radius
            )
        }
    }
}

private fun Color.luminance(): Float =
    0.2126f * red + 0.7152f * green + 0.0722f * blue
