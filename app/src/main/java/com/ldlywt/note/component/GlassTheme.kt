package com.ldlywt.note.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.VisibilityThreshold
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ldlywt.note.ui.glass.GlassQuality
import com.ldlywt.note.ui.glass.GlassTheme
import com.ldlywt.note.ui.glass.LocalGlassHazeState
import com.ldlywt.note.ui.glass.LocalGlassQuality
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * 液态玻璃材质原语（基于开源库 Haze 1.5.4 的真实背景采样）。
 *
 * 分层策略：
 * - [GlassBackdrop]：唯一 hazeSource 采样源 + 三处低饱和光斑，为玻璃提供可折射内容；
 * - [glassPanel]：**真实** hazeEffect 折射模糊层，用于顶栏、抽屉、底部浮层、弹窗等少量大面积表面；
 * - [glassSurface]：同材质的**轻量**表面（1px 高光描边 + 极淡渐变，不产生采样节点），
 *   专供笔记流列表项等高频复用位置，避免整屏嵌套多层采样导致掉帧；
 * - 省电模式 / 低内存机 / API<31 通过 LocalGlassQuality 自动回退到 [glassSurface]。
 */
private val GlassGlowCyan = Color(0xFF7FC4E8)
private val GlassGlowViolet = Color(0xFFA9A6D8)
private val GlassGlowPeach = Color(0xFFE8C3AC)

/** 统一的物理弹簧规格：阻尼适中、无夸张回弹。 */
val GlassSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium,
)
val GlassBouncySpring = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium,
)
val GlassSizeSpring = spring<IntSize>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium,
    visibilityThreshold = IntSize.VisibilityThreshold,
)
val GlassOffsetSpring = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

@Composable
private fun isGlassDark(): Boolean = GlassTheme.colors.background.luminance() < 0.5f

/** 1px 微弱高光描边：上亮下暗的线性渐变，不使用重阴影。 */
private fun glassEdge(dark: Boolean): Brush = Brush.linearGradient(
    listOf(
        if (dark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.92f),
        if (dark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.16f),
        if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.60f),
    )
)

/** 全局玻璃背景：唯一 hazeSource + 克制的光斑层。 */
@Composable
fun GlassBackdrop(content: @Composable () -> Unit) {
    val base = GlassTheme.colors.background
    val hazeState = LocalGlassHazeState.current ?: remember { HazeState() }
    val dark = isGlassDark()
    val glow = if (dark) 0.10f else 0.18f
    CompositionLocalProvider(LocalGlassHazeState provides hazeState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(base)
                .hazeSource(hazeState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val r = size.minDimension * 0.78f
                        drawCircle(
                            brush = Brush.radialGradient(listOf(GlassGlowCyan.copy(alpha = glow), Color.Transparent)),
                            radius = r,
                            center = Offset(size.width * 0.06f, size.height * 0.08f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(listOf(GlassGlowViolet.copy(alpha = glow * 0.8f), Color.Transparent)),
                            radius = r * 0.86f,
                            center = Offset(size.width * 0.96f, size.height * 0.46f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(listOf(GlassGlowPeach.copy(alpha = glow * 0.65f), Color.Transparent)),
                            radius = r * 0.7f,
                            center = Offset(size.width * 0.40f, size.height * 0.99f),
                        )
                    }
            )
            content()
        }
    }
}

/**
 * 轻量玻璃表面：不产生实时采样节点，用于列表卡片/胶囊等高频位置。
 * [progress] 允许浮层随滚动连续改变不透明度。
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(20.dp),
    strength: Float = 1f,
    progress: Float = 1f,
): Modifier {
    val dark = isGlassDark()
    val p = progress.coerceIn(0f, 1f)
    val topAlpha = (if (dark) 0.09f else 0.58f) * strength * p
    val bottomAlpha = (if (dark) 0.03f else 0.28f) * strength * p
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = topAlpha), Color.White.copy(alpha = bottomAlpha))
            )
        )
        .border(width = 1.dp, brush = glassEdge(dark), shape = shape)
}

/**
 * 真实折射玻璃面板：调用 Haze 的 hazeEffect 对背景内容做动态采样模糊。
 * Blur 半径与 alpha 随 [progress]（滚动进度）连续变化。
 */
@Composable
fun Modifier.glassPanel(
    shape: Shape = RoundedCornerShape(20.dp),
    progress: Float = 1f,
    strength: Float = 1f,
    blurRadius: Dp = 18.dp,
): Modifier {
    val state = LocalGlassHazeState.current
    val quality = LocalGlassQuality.current
    val colors = GlassTheme.colors
    val dark = isGlassDark()
    val p = progress.coerceIn(0f, 1f)
    val surface = this
        .clip(shape)
        .border(width = 1.dp, brush = glassEdge(dark), shape = shape)
    if (state == null || quality != GlassQuality.FULL) {
        // 降级：低端机 / 省电模式 / 无采样源时回退到轻量半透明表面
        return surface.glassSurface(shape = shape, strength = strength, progress = p)
    }
    val style = HazeDefaults.style(
        backgroundColor = colors.subBackground,
        tint = HazeDefaults.tint(colors.subBackground),
        blurRadius = blurRadius,
        noiseFactor = 0.06f,
    )
    return surface
        .hazeEffect(state, style = style) {
            blurEnabled = true
            alpha = (0.55f + 0.45f * p) * strength
            this.blurRadius = blurRadius * (0.45f + 0.55f * p) * strength
            noiseFactor = 0.06f
        }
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

/**
 * 玻璃顶栏：真实采样 + 底部 1px 高光线，收缩程度/模糊强度随滚动进度连续变化。
 */
@Composable
fun Modifier.glassTopBar(progress: Float = 1f): Modifier {
    val dark = isGlassDark()
    val line = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)
    return this
        .glassPanel(shape = RoundedCornerShape(0.dp), progress = progress, blurRadius = 16.dp)
        .drawBehind {
            drawLine(
                color = line.copy(alpha = line.alpha * progress.coerceIn(0f, 1f)),
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx(),
            )
        }
}
