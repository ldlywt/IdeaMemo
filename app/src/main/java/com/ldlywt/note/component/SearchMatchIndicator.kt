package com.ldlywt.note.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.ui.theme.LocalAppPalette

/**
 * 搜索命中位置指示器。
 *
 * 在长文本右侧绘制若干小标记，标注搜索关键词在整篇文章中的相对位置，
 * 效果类似浏览器 Ctrl+F 时在滚动条上标记命中位置，方便定位关键词分布。
 *
 * 位置以关键词在原文中的字符偏移比例近似计算（Markdown 渲染后的高度与字符数
 * 并非严格线性，但对纯文字长文足够准确）。
 *
 * @param text 文章全文
 * @param keyword 搜索关键词
 * @param markerColor 标记颜色
 */
@Composable
fun SearchMatchIndicator(
    text: String,
    keyword: String,
    modifier: Modifier = Modifier,
    markerColor: Color = Color.Unspecified,
    markerHeight: Dp = 12.dp,
    markerWidth: Dp = 4.dp,
) {
    // 计算关键词每次出现的位置（相对全文的比例）
    val ratios = remember(text, keyword) {
        if (keyword.isBlank() || text.isBlank()) {
            emptyList()
        } else {
            val result = mutableListOf<Float>()
            var fromIndex = 0
            while (fromIndex <= text.length) {
                val found = text.indexOf(keyword, fromIndex, ignoreCase = true)
                if (found < 0) break
                result.add(if (text.length > 0) found.toFloat() / text.length else 0f)
                fromIndex = found + keyword.length
            }
            result
        }
    }

    // 仅命中 2 次及以上才显示，避免短文章标记条占满整屏
    if (ratios.size < 2) return

    val accent = if (markerColor == Color.Unspecified) LocalAppPalette.current.strong else markerColor

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = markerWidth.toPx()
        val h = markerHeight.toPx()
        val radius = CornerRadius(w / 2f, w / 2f)
        val totalHeight = size.height

        // 浅色轨道，模拟滚动条
        drawRoundRect(
            color = accent.copy(alpha = 0.15f),
            topLeft = Offset(size.width - w, 0f),
            size = Size(w, totalHeight),
            cornerRadius = radius,
        )

        // 每个命中位置一个小标记
        ratios.forEach { ratio ->
            val y = (totalHeight * ratio - h / 2f).coerceIn(0f, (totalHeight - h).coerceAtLeast(0f))
            drawRoundRect(
                color = accent,
                topLeft = Offset(size.width - w, y),
                size = Size(w, h),
                cornerRadius = radius,
            )
        }
    }
}
