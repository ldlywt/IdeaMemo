package dev.jeziellago.compose.markdowntext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp

/**
 * 纯 Compose 的 Markdown 渲染（AI 生成长文专用）。
 *
 * 为什么不用 AndroidView+TextView：TextView 嵌在 Compose 的 LazyColumn /
 * verticalScroll 里时，触摸互操作会把纵向拖动吃掉——哪怕清掉
 * movementMethod、onTouchEvent 返回 false，真机上长回答气泡占满一屏后
 * 依然滑不动（2026-12-29 两次反馈）。原生 Text 没有任何 pointerInput，
 * 拖动直接落到外层滚动容器，长文必然可滑。
 *
 * 覆盖 AI 回答实际会出现的语法：标题 / 粗斜体 / 删除线 / 行内代码 /
 * 代码块 / 无序·有序·任务列表 / 引用 / 分割线 / 表格 / 链接与 #标签着色。
 * 链接与标签只着色不可点（与此前 disableLinkMovementMethod 的取舍一致，
 * 复制/分享/存笔记入口都在气泡外）。
 */
@Composable
internal fun ComposeMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle,
    linkColor: Color,
    maxLines: Int = Int.MAX_VALUE,
    highlightText: String = "",
) {
    val baseSize = if (style.fontSize.isUnspecified) 16.sp else style.fontSize
    val baseStyle = style.copy(
        fontSize = baseSize,
        lineHeight = if (style.lineHeight.isUnspecified) baseSize * 1.55f else style.lineHeight,
    )
    val accent = if (linkColor == Color.Unspecified) Color(0xFF4D84F7) else linkColor
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    if (maxLines != Int.MAX_VALUE) {
        Text(
            text = remember(markdown) { stripMarkdown(markdown) },
            modifier = modifier,
            style = baseStyle,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }

    Column(modifier = modifier) {
        blocks.forEachIndexed { index, block ->
            if (index > 0) Spacer(modifier = Modifier.height(blockGap(block)))
            when (block) {
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> baseSize * 1.45f
                        2 -> baseSize * 1.28f
                        3 -> baseSize * 1.14f
                        else -> baseSize * 1.05f
                    }
                    Text(
                        text = inlineMarkdown(block.text, accent, highlightText),
                        style = baseStyle.copy(
                            fontSize = size,
                            lineHeight = size * 1.35f,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    if (block.level <= 2) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(baseStyle.color.copy(alpha = 0.16f)),
                        )
                    }
                }

                is MdBlock.Paragraph -> Text(
                    text = inlineMarkdown(block.text, accent, highlightText),
                    style = baseStyle,
                )

                is MdBlock.ListItem -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = (block.indent * 14).dp),
                ) {
                    Text(
                        text = block.marker,
                        style = baseStyle.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.width(if (block.marker.length > 2) 30.dp else 20.dp),
                    )
                    Text(
                        text = inlineMarkdown(block.text, accent, highlightText),
                        style = baseStyle,
                        modifier = Modifier.weight(1f),
                    )
                }

                is MdBlock.Quote -> Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent.copy(alpha = 0.55f)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = inlineMarkdown(block.text, accent, highlightText),
                        style = baseStyle.copy(
                            color = baseStyle.color.copy(alpha = 0.82f),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }

                is MdBlock.Code -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(baseStyle.color.copy(alpha = 0.07f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = block.text,
                        style = baseStyle.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = baseSize * 0.88f,
                            lineHeight = baseSize * 1.4f,
                        ),
                    )
                }

                is MdBlock.TableRow -> Text(
                    text = inlineMarkdown(block.text, accent, highlightText),
                    style = baseStyle.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = baseSize * 0.9f,
                        fontWeight = if (block.header) FontWeight.Bold else FontWeight.Normal,
                    ),
                )

                MdBlock.Divider -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(baseStyle.color.copy(alpha = 0.16f)),
                )
            }
        }
    }
}

private fun blockGap(block: MdBlock): androidx.compose.ui.unit.Dp = when (block) {
    is MdBlock.Heading -> 16.dp
    is MdBlock.ListItem -> 5.dp
    is MdBlock.TableRow -> 4.dp
    else -> 9.dp
}

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class ListItem(val marker: String, val text: String, val indent: Int) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Code(val text: String) : MdBlock
    data class TableRow(val text: String, val header: Boolean) : MdBlock
    data object Divider : MdBlock
}

private val headingRegex = Regex("""^(#{1,6})\s+(.*)$""")
private val unorderedRegex = Regex("""^(\s*)[-*+]\s+(.*)$""")
private val orderedRegex = Regex("""^(\s*)(\d{1,3})[.)]\s+(.*)$""")
private val taskRegex = Regex("""^\[([ xX])]\s+(.*)$""")
private val dividerRegex = Regex("""^\s*([-*_])(\s*\1){2,}\s*$""")
private val tableSeparatorRegex = Regex("""^\s*\|?[\s:|-]+\|?\s*$""")

private fun parseMarkdownBlocks(markdown: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val paragraph = mutableListOf<String>()
    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += MdBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
    }

    val lines = markdown.replace("\r\n", "\n").split("\n")
    var i = 0
    while (i < lines.size) {
        val raw = lines[i]
        val line = raw.trim()
        when {
            line.startsWith("```") -> {
                flushParagraph()
                val code = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    code += lines[i]
                    i++
                }
                blocks += MdBlock.Code(code.joinToString("\n").trimEnd())
            }

            line.isEmpty() -> flushParagraph()

            dividerRegex.matches(line) -> {
                flushParagraph()
                blocks += MdBlock.Divider
            }

            headingRegex.matches(line) -> {
                flushParagraph()
                val match = headingRegex.matchEntire(line)!!
                blocks += MdBlock.Heading(
                    level = match.groupValues[1].length,
                    text = match.groupValues[2].trim().trimEnd('#').trim(),
                )
            }

            line.startsWith(">") -> {
                flushParagraph()
                val quoteLines = mutableListOf(line.removePrefix(">").trim())
                while (i + 1 < lines.size && lines[i + 1].trim().startsWith(">")) {
                    i++
                    quoteLines += lines[i].trim().removePrefix(">").trim()
                }
                blocks += MdBlock.Quote(quoteLines.joinToString("\n"))
            }

            line.startsWith("|") && line.contains("|", startIndex = 1) -> {
                flushParagraph()
                if (tableSeparatorRegex.matches(line) && line.contains("-")) {
                    // 表格分隔行不渲染
                } else {
                    val cells = line.trim().trim('|').split("|").map { it.trim() }
                    val next = lines.getOrNull(i + 1)?.trim().orEmpty()
                    val isHeader = tableSeparatorRegex.matches(next) && next.contains("-")
                    blocks += MdBlock.TableRow(cells.joinToString("   "), header = isHeader)
                }
            }

            unorderedRegex.matches(raw) -> {
                flushParagraph()
                val match = unorderedRegex.matchEntire(raw)!!
                val indent = (match.groupValues[1].length / 2).coerceAtMost(3)
                val content = match.groupValues[2].trim()
                val task = taskRegex.matchEntire(content)
                if (task != null) {
                    val done = task.groupValues[1].lowercase() == "x"
                    blocks += MdBlock.ListItem(
                        marker = if (done) "☑" else "☐",
                        text = task.groupValues[2],
                        indent = indent,
                    )
                } else {
                    blocks += MdBlock.ListItem("•", content, indent)
                }
            }

            orderedRegex.matches(raw) -> {
                flushParagraph()
                val match = orderedRegex.matchEntire(raw)!!
                val indent = (match.groupValues[1].length / 2).coerceAtMost(3)
                blocks += MdBlock.ListItem(
                    marker = "${match.groupValues[2]}.",
                    text = match.groupValues[3].trim(),
                    indent = indent,
                )
            }

            else -> paragraph += line
        }
        i++
    }
    flushParagraph()
    return blocks
}

private val inlineRegex = Regex(
    """(`[^`]+`)|(\*\*[^*]+?\*\*)|(__[^_]+?__)|(~~[^~]+?~~)|(\*[^*\n]+?\*)|(_[^_\n]+?_)|(!?\[[^\]]*]\([^)]*\))|(https?://\S+)|(#[\p{L}\p{N}_][\p{L}\p{N}_/-]*)""",
)

private fun inlineMarkdown(
    text: String,
    accent: Color,
    highlightText: String,
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in inlineRegex.findAll(text)) {
        if (match.range.first > cursor) {
            appendHighlighted(text.substring(cursor, match.range.first), highlightText)
        }
        val token = match.value
        when {
            token.startsWith("`") -> withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = Color(0x1F808080),
                ),
            ) { append(token.trim('`')) }

            token.startsWith("**") || token.startsWith("__") -> withStyle(
                SpanStyle(fontWeight = FontWeight.Bold),
            ) { append(inlineMarkdown(token.substring(2, token.length - 2), accent, highlightText)) }

            token.startsWith("~~") -> withStyle(
                SpanStyle(textDecoration = TextDecoration.LineThrough),
            ) { append(inlineMarkdown(token.substring(2, token.length - 2), accent, highlightText)) }

            token.startsWith("*") || token.startsWith("_") -> withStyle(
                SpanStyle(fontStyle = FontStyle.Italic),
            ) { append(inlineMarkdown(token.substring(1, token.length - 1), accent, highlightText)) }

            token.contains("](") -> {
                val label = token.substringAfter("[").substringBefore("]")
                val isImage = token.startsWith("!")
                withStyle(SpanStyle(color = accent)) {
                    append(if (isImage) label.ifBlank { "图片" } else label)
                }
            }

            token.startsWith("http") -> withStyle(SpanStyle(color = accent)) { append(token) }

            token.startsWith("#") -> withStyle(
                SpanStyle(color = accent, fontWeight = FontWeight.Medium),
            ) { append(token) }

            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        appendHighlighted(text.substring(cursor), highlightText)
    }
}

private fun AnnotatedString.Builder.appendHighlighted(text: String, highlightText: String) {
    val needle = highlightText.trim()
    if (needle.isEmpty()) {
        append(text)
        return
    }
    var start = 0
    while (start < text.length) {
        val hit = text.indexOf(needle, start, ignoreCase = true)
        if (hit < 0) break
        append(text.substring(start, hit))
        withStyle(
            SpanStyle(
                background = Color(0xFFFFB340),
                color = Color(0xFF3D1E00),
                fontWeight = FontWeight.Bold,
            ),
        ) { append(text.substring(hit, hit + needle.length)) }
        start = hit + needle.length
    }
    if (start < text.length) append(text.substring(start))
}

private fun stripMarkdown(markdown: String): String =
    markdown
        .replace(Regex("""(?m)^#{1,6}\s+"""), "")
        .replace(Regex("""(?m)^\s*[-*+]\s+"""), "")
        .replace(Regex("""\*\*([^*]+)\*\*"""), "$1")
        .replace(Regex("""`([^`]+)`"""), "$1")
        .trim()
