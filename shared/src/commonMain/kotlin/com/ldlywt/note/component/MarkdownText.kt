package com.ldlywt.note.component

// 阶段 4：Markdown 只读渲染换跨平台库，替换 Markwon + vendor markdowntext
// （Android TextView/AndroidView 实现，桌面不可用）。
//
// 渲染库：mikepenz multiplatform-markdown-renderer（Compose 原生，GFM：
// 表格/任务列表/删除线/自动链接），图片经 Coil3ImageTransformerImpl 走
// Coil 3 KMP 加载。版本 0.34.0 与 CMP 1.8.0 / Kotlin 2.1 对齐。
//
// 与原 Markwon 行为对齐的预处理（保持 Android 视觉尽量不变）：
// - 软换行：原 enableSoftBreakAddsNewLine=true，单换行即换行；
//   新库默认 EOL 为空格，故给非空行补行尾双空格（Markdown 硬换行）。
// - #标签：原实现把 #标签 染蓝（#4D84F7）并可点击跳标签页；
//   这里预处理为 [标签](ideamemo://tag/...) 链接，并拦截 LocalUriHandler
//   把 ideamemo:// 回调给 onTagClick，其余链接走系统打开。
// - 搜索高亮：原实现金色背景；新库无背景高亮跨度，退化为加粗标记
//   （搜索页右侧命中指示器仍按全文定位，功能不受影响，视觉待对比确认）。
// - maxLines：新库按块渲染无行数上限，以行高*行数裁剪高度近似原截断。
// 编辑页的「渲染式编辑不露源码」由 MarkdownVisualTransformation 负责
// （见 MarkdownEditor.kt），与只读渲染相互独立，规则保持不变。

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.utils.TopicUtils
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography

/** 原 Markwon 标签高亮蓝。 */
private val TagLinkColor = Color(0xFF4D84F7)
private const val TAG_URI_PREFIX = "ideamemo://tag/"

/**
 * 只读 Markdown 渲染（原 dev.jeziellago MarkdownText 的跨平台替代）。
 * 参数取原签名中项目实际用到的子集，调用点零改动（仅 import 变更）。
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    isTextSelectable: Boolean = false,
    style: TextStyle = LocalTextStyle.current,
    onTagClick: ((String) -> Unit)? = null,
    highlightText: String = "",
    autoLink: Boolean = true,
) {
    val textColor = style.color.takeOrElse { LocalContentColor.current }
        .takeOrElse { AppTheme.colors.text }
    val fontSize = if (style.fontSize.isSpecified) style.fontSize else 16.sp
    val lineHeight = if (style.lineHeight.isSpecified) style.lineHeight else fontSize * 1.5f
    val bodyStyle = style.copy(color = textColor, fontSize = fontSize, lineHeight = lineHeight)

    val processed = remember(markdown, onTagClick != null, highlightText) {
        processMarkdown(markdown, linkTags = onTagClick != null, highlightText = highlightText)
    }

    val parentUriHandler = LocalUriHandler.current
    val uriHandler = remember(parentUriHandler, onTagClick) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (uri.startsWith(TAG_URI_PREFIX)) {
                    onTagClick?.invoke(decodeTag(uri.removePrefix(TAG_URI_PREFIX)))
                } else {
                    // autoLink 关闭时仍允许显式 Markdown 链接（与原 Linkify 语义一致：
                    // autoLink 只控制纯文本 URL 的自动识别，新库 GFM 自动链接无法单独关闭）
                    runCatching { parentUriHandler.openUri(uri) }
                }
            }
        }
    }

    val density = LocalDensity.current
    val clippedModifier = if (maxLines == Int.MAX_VALUE) {
        modifier
    } else {
        val maxHeight = with(density) { (lineHeight * maxLines).toDp() }
        modifier.heightIn(max = maxHeight).clipToBounds()
    }

    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
        val content: @Composable () -> Unit = {
            Markdown(
                processed,
                colors = markdownColor(
                    text = textColor,
                    codeText = textColor,
                    codeBackground = AppTheme.colors.background,
                    dividerColor = AppTheme.colors.stroke,
                    tableBackground = AppTheme.colors.subBackground,
                    linkText = TagLinkColor,
                ),
                typography = markdownTypography(
                    h1 = bodyStyle.copy(fontSize = fontSize * 1.6f, fontWeight = FontWeight.Bold),
                    h2 = bodyStyle.copy(fontSize = fontSize * 1.4f, fontWeight = FontWeight.Bold),
                    h3 = bodyStyle.copy(fontSize = fontSize * 1.25f, fontWeight = FontWeight.Bold),
                    h4 = bodyStyle.copy(fontSize = fontSize * 1.1f, fontWeight = FontWeight.Bold),
                    h5 = bodyStyle.copy(fontWeight = FontWeight.Bold),
                    h6 = bodyStyle.copy(fontWeight = FontWeight.Bold),
                    text = bodyStyle,
                    paragraph = bodyStyle,
                    quote = bodyStyle.copy(color = AppTheme.colors.subText),
                    code = bodyStyle.copy(fontFamily = FontFamily.Monospace),
                    inlineCode = bodyStyle.copy(fontFamily = FontFamily.Monospace),
                ),
                imageTransformer = Coil3ImageTransformerImpl,
                modifier = clippedModifier,
            )
        }
        if (isTextSelectable) {
            SelectionContainer { content() }
        } else {
            Box(modifier = Modifier.clipToBounds()) { content() }
        }
    }
}

/** 软换行硬换行化 + #标签链接化 + 搜索高亮加粗。代码块内不做标签/高亮处理。 */
private fun processMarkdown(source: String, linkTags: Boolean, highlightText: String): String {
    val lines = source.split("\n")
    val out = StringBuilder()
    var inFence = false
    lines.forEachIndexed { index, rawLine ->
        val line = if (rawLine.trimStart().startsWith("```")) {
            inFence = !inFence
            rawLine
        } else if (inFence) {
            rawLine
        } else {
            var processed = rawLine
            if (linkTags) {
                processed = TopicUtils.pattern.replace(processed) { match ->
                    "[${match.value}]($TAG_URI_PREFIX${encodeTag(match.value)})"
                }
            }
            if (highlightText.isNotBlank()) {
                processed = processed.replace(highlightText, "**$highlightText**", ignoreCase = true)
            }
            processed
        }
        out.append(line)
        if (index != lines.lastIndex) {
            // 非空行补双空格硬换行，还原原软换行即换行的排版；空行保持段落分隔
            if (!inFence && line.isNotBlank() && !line.endsWith("  ")) out.append("  ")
            out.append("\n")
        }
    }
    return out.toString()
}

/** 标签进链接 URI：保留字母数字与 / - _ .，其余 UTF-8 百分号编码。 */
private fun encodeTag(tag: String): String {
    val sb = StringBuilder()
    for (byte in tag.encodeToByteArray()) {
        val v = byte.toInt() and 0xFF
        val c = v.toChar()
        if (v < 128 && (c.isLetterOrDigit() || c in "/-_.")) {
            sb.append(c)
        } else {
            sb.append('%')
            sb.append((byte.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
        }
    }
    return sb.toString()
}

private fun decodeTag(encoded: String): String {
    val bytes = mutableListOf<Byte>()
    var i = 0
    while (i < encoded.length) {
        if (encoded[i] == '%' && i + 2 < encoded.length) {
            val hex = encoded.substring(i + 1, i + 3).toIntOrNull(16)
            if (hex != null) {
                bytes.add(hex.toByte())
                i += 3
                continue
            }
        }
        bytes.addAll(encoded[i].toString().encodeToByteArray().toList())
        i++
    }
    return bytes.toByteArray().decodeToString()
}
