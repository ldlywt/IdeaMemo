package com.ldlywt.note.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.ui.motion.gentleFloat
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.moriafly.salt.ui.SaltTheme

/**
 * 全 App 统一空状态：空收件托盘插画，只有图片、不要文字。
 * 托盘里空无一物，主题色虚线圈标在空的位置，一眼能看出是空的。
 * 颜色跟随当前主题色与深浅面，所有空页面都用这一个组件。
 */
@Composable
fun EmptyComponent(
    modifier: Modifier = Modifier.fillMaxSize(),
    illustrationSize: Dp = 210.dp,
) {
    val palette = LocalAppPalette.current
    val surface = SaltTheme.colors.subBackground
    val inner = SaltTheme.colors.background
    val line = SaltTheme.colors.subText.copy(alpha = 0.45f)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(illustrationSize)
                .gentleFloat(),
        ) {
            // 设计稿坐标系 240x240，按实际尺寸等比缩放
            val s = size.minDimension / 240f
            fun p(x: Float, y: Float) = Offset(x * s, y * s)
            val stroke = Stroke(width = 5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

            // 浅色圆底
            drawCircle(color = palette.soft, radius = 88f * s, center = p(120f, 120f))

            // 上方风痕：什么都没有，只有风吹过
            val wind = Path().apply {
                moveTo(70f * s, 52f * s)
                cubicTo(80f * s, 44f * s, 94f * s, 44f * s, 104f * s, 52f * s)
                moveTo(138f * s, 44f * s)
                cubicTo(146f * s, 38f * s, 156f * s, 38f * s, 164f * s, 44f * s)
            }
            drawPath(wind, color = palette.primary.copy(alpha = 0.45f), style = stroke)

            // 托盘主体
            val tray = Path().apply {
                moveTo(44f * s, 132f * s)
                lineTo(68f * s, 88f * s)
                lineTo(172f * s, 88f * s)
                lineTo(196f * s, 132f * s)
                lineTo(196f * s, 166f * s)
                quadraticTo(196f * s, 180f * s, 182f * s, 180f * s)
                lineTo(58f * s, 180f * s)
                quadraticTo(44f * s, 180f * s, 44f * s, 166f * s)
                close()
            }
            drawPath(tray, color = surface)
            drawPath(tray, color = line, style = stroke)

            // 托盘内壁（空的里面）
            val innerPath = Path().apply {
                moveTo(68f * s, 88f * s)
                lineTo(172f * s, 88f * s)
                lineTo(158f * s, 118f * s)
                lineTo(82f * s, 118f * s)
                close()
            }
            drawPath(innerPath, color = inner)

            // 前挡缺口线
            val notch = Path().apply {
                moveTo(44f * s, 132f * s)
                lineTo(90f * s, 132f * s)
                lineTo(100f * s, 148f * s)
                lineTo(140f * s, 148f * s)
                lineTo(150f * s, 132f * s)
                lineTo(196f * s, 132f * s)
            }
            drawPath(notch, color = line, style = stroke)

            // 主题色虚线圈：标出「空」的位置
            drawCircle(
                color = palette.primary,
                radius = 8f * s,
                center = p(120f, 103f),
                style = Stroke(
                    width = 5f * s,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * s, 6f * s)),
                ),
            )
        }
    }
}
