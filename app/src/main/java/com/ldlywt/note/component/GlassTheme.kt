package com.ldlywt.note.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.moriafly.salt.ui.SaltTheme

/**
 * 液态玻璃（Liquid Glass）设计系统。
 *
 * 不引入第三方模糊依赖，用三层可组合的效果模拟：
 * 1. GlassBackdrop：全局底层柔和光斑，为玻璃提供可折射的内容；
 * 2. glassSurface：半透明渐变填充 + 线性高光描边；
 * 3. glassTopBar：半透明顶栏 + 底部高光细线。
 * 深浅色模式自动适配，Android 12+ 光斑额外获得 RenderEffect 模糊。
 */
private val GlassGlowCyan = Color(0xFF6FD8FF)
private val GlassGlowViolet = Color(0xFFB39CFF)
private val GlassGlowPeach = Color(0xFFFFC59B)

@Composable
private fun isGlassDark(): Boolean = SaltTheme.colors.background.luminance() < 0.5f

/** 全局玻璃背景：基础色 + 三处柔和光晕，页面内容叠在光晕之上。 */
@Composable
fun GlassBackdrop(content: @Composable () -> Unit) {
    val base = SaltTheme.colors.background
    val dark = isGlassDark()
    val glow = if (dark) 0.20f else 0.34f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(base)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(70.dp)
                .drawBehind {
                    val r = size.minDimension * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(GlassGlowCyan.copy(alpha = glow), Color.Transparent)
                        ),
                        radius = r,
                        center = Offset(size.width * 0.08f, size.height * 0.10f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(GlassGlowViolet.copy(alpha = glow * 0.9f), Color.Transparent)
                        ),
                        radius = r * 0.9f,
                        center = Offset(size.width * 0.95f, size.height * 0.42f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(GlassGlowPeach.copy(alpha = glow * 0.75f), Color.Transparent)
                        ),
                        radius = r * 0.8f,
                        center = Offset(size.width * 0.42f, size.height * 0.98f),
                    )
                }
        )
        content()
    }
}

/**
 * 玻璃表面：半透明渐变填充 + 上亮下暗的高光描边。
 * 用于卡片、分组容器、工具格、胶囊等所有需要玻璃质感的表面。
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(20.dp),
    strength: Float = 1f,
): Modifier {
    val dark = isGlassDark()
    val fillTop = if (dark) Color.White.copy(alpha = 0.11f * strength) else Color.White.copy(alpha = 0.52f * strength)
    val fillBottom = if (dark) Color.White.copy(alpha = 0.04f * strength) else Color.White.copy(alpha = 0.24f * strength)
    val edge = if (dark) Color.White.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.90f)
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(edge, edge.copy(alpha = 0.08f), edge.copy(alpha = 0.5f))
            ),
            shape = shape,
        )
}

/** 玻璃分组卡片容器。 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(shape)
            .padding(vertical = 4.dp),
        content = content,
    )
}

/** 半透明顶栏 + 底部高光细线。 */
@Composable
fun Modifier.glassTopBar(): Modifier {
    val dark = isGlassDark()
    val fill = if (dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.48f)
    val line = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.75f)
    return this
        .background(Brush.verticalGradient(listOf(fill, fill.copy(alpha = fill.alpha * 0.55f))))
        .drawBehind {
            drawLine(
                color = line,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx(),
            )
        }
}
