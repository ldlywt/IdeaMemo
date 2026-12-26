package com.ldlywt.note.component

// 阶段 4：渲染式 Markdown 编辑的视觉变换迁入 shared commonMain（纯 Compose，
// 无 Android 依赖），Android 编辑页与桌面编辑器共用同一套「不露源码」规则：
// 隐藏 # 标题标记、**加粗**、*斜体*、~~删除线~~、`代码`、[链接](url) 的
// 括号与地址、任务列表的 [ ]/[x]；列表/引用/任务框等长替换为 •/│/☐/☑；
// #标签 主题色高亮。数据层始终存 Markdown 原文。

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * 渲染式 Markdown 视觉变换：隐藏常见语法符号并样式化，数据仍是 Markdown 原文。
 * 隐藏：# 标题标记、**加粗**、*斜体*、~~删除线~~、`代码`、[链接](url) 的括号与地址、
 * 任务列表的 [ ]/[x]。替换（等长）：列表标记 -> •、引用 > -> │、任务框 -> ☐/☑。
 * #标签 主题色高亮。OffsetMapping 按可见字符逐个映射，隐藏区光标落到其后首个可见位置。
 */
class MarkdownVisualTransformation(
    private val primary: Color,
    private val subText: Color,
    private val codeBackground: Color
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val s = text.text
        val hidden = BooleanArray(s.length)
        val replacements = HashMap<Int, Char>()
        val styles = mutableListOf<Triple<Int, Int, SpanStyle>>()

        fun hide(from: Int, to: Int) {
            for (i in from until to.coerceAtMost(s.length)) hidden[i] = true
        }

        // 逐行处理块级语法
        var lineStart = 0
        while (lineStart <= s.length) {
            val lineEnd = s.indexOf('\n', lineStart).let { if (it == -1) s.length else it }
            val line = s.substring(lineStart, lineEnd)
            val heading = Regex("^(#{1,6})[ \\t]+").find(line)
            val quote = Regex("^>[ \\t]?").find(line)
            val task = Regex("^(\\s*)[-*+][ \\t]+\\[([ xX])\\][ \\t]+").find(line)
            val list = Regex("^(\\s*)[-*+][ \\t]+").find(line)
            val rule = Regex("^\\s*(-{3,}|\\*{3,}|_{3,})\\s*$").find(line)
            when {
                heading != null -> {
                    hide(lineStart, lineStart + heading.value.length)
                    val level = heading.groupValues[1].length
                    val size = when (level) {
                        1 -> 24.sp; 2 -> 21.sp; 3 -> 19.sp; else -> 17.sp
                    }
                    styles += Triple(
                        lineStart + heading.value.length, lineEnd,
                        SpanStyle(fontSize = size, fontWeight = FontWeight.Bold)
                    )
                }
                rule != null -> styles += Triple(
                    lineStart, lineEnd, SpanStyle(color = subText.copy(alpha = 0.6f))
                )
                task != null -> {
                    val markerPos = lineStart + task.groupValues[1].length
                    replacements[markerPos] =
                        if (task.groupValues[2].equals("x", ignoreCase = true)) '☑' else '☐'
                    hide(markerPos + 1, lineStart + task.value.length - 1)
                    if (task.groupValues[2].equals("x", ignoreCase = true)) {
                        styles += Triple(
                            lineStart + task.value.length, lineEnd,
                            SpanStyle(
                                color = subText,
                                textDecoration = TextDecoration.LineThrough
                            )
                        )
                    }
                }
                quote != null -> {
                    replacements[lineStart] = '│'
                    styles += Triple(
                        lineStart, lineEnd,
                        SpanStyle(color = subText, fontStyle = FontStyle.Italic)
                    )
                }
                list != null -> {
                    val markerPos = lineStart + list.groupValues[1].length
                    replacements[markerPos] = '•'
                }
            }
            if (lineEnd == s.length) break
            lineStart = lineEnd + 1
        }

        // 行内语法扫描
        var i = 0
        while (i < s.length) {
            if (hidden[i] || s[i] == '\n') {
                i++
                continue
            }
            val rest = s.substring(i)
            val lineEnd = s.indexOf('\n', i).let { if (it == -1) s.length else it }
            fun closing(marker: String, from: Int): Int {
                val idx = s.indexOf(marker, from)
                return if (idx == -1 || idx >= lineEnd) -1 else idx
            }
            when {
                rest.startsWith("**") || rest.startsWith("__") -> {
                    val marker = rest.substring(0, 2)
                    val close = closing(marker, i + 2)
                    if (close > i + 2) {
                        hide(i, i + 2); hide(close, close + 2)
                        styles += Triple(i + 2, close, SpanStyle(fontWeight = FontWeight.Bold))
                        i = close + 2
                    } else i++
                }
                rest.startsWith("~~") -> {
                    val close = closing("~~", i + 2)
                    if (close > i + 2) {
                        hide(i, i + 2); hide(close, close + 2)
                        styles += Triple(
                            i + 2, close,
                            SpanStyle(textDecoration = TextDecoration.LineThrough)
                        )
                        i = close + 2
                    } else i++
                }
                s[i] == '`' -> {
                    val close = closing("`", i + 1)
                    if (close > i + 1) {
                        hide(i, i + 1); hide(close, close + 1)
                        styles += Triple(
                            i + 1, close,
                            SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
                        )
                        i = close + 1
                    } else i++
                }
                s[i] == '*' || (s[i] == '_' && (i == 0 || !s[i - 1].isLetterOrDigit())) -> {
                    val close = closing(s[i].toString(), i + 1)
                    if (close > i + 1) {
                        hide(i, i + 1); hide(close, close + 1)
                        styles += Triple(i + 1, close, SpanStyle(fontStyle = FontStyle.Italic))
                        i = close + 1
                    } else i++
                }
                s[i] == '[' -> {
                    val closeBracket = closing("](", i + 1)
                    val closeParen = if (closeBracket == -1) -1 else closing(")", closeBracket + 2)
                    if (closeBracket > i + 1 && closeParen > closeBracket + 2) {
                        hide(i, i + 1)
                        hide(closeBracket, closeParen + 1)
                        styles += Triple(
                            i + 1, closeBracket,
                            SpanStyle(
                                color = primary,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                        i = closeParen + 1
                    } else i++
                }
                s[i] == '#' && (i == 0 || s[i - 1].isWhitespace()) &&
                    i + 1 < s.length && !s[i + 1].isWhitespace() && s[i + 1] != '#' -> {
                    var end = i + 1
                    while (end < s.length && !s[end].isWhitespace() && s[end] != '#') end++
                    styles += Triple(
                        i, end,
                        SpanStyle(color = primary, fontWeight = FontWeight.Medium)
                    )
                    i = end
                }
                else -> i++
            }
        }

        // 构建输出与双向偏移映射
        val origToTrans = IntArray(s.length + 1)
        val out = StringBuilder()
        val transToOrigList = mutableListOf<Int>()
        for (idx in s.indices) {
            origToTrans[idx] = out.length
            if (!hidden[idx]) {
                transToOrigList += idx
                out.append(replacements[idx] ?: s[idx])
            }
        }
        origToTrans[s.length] = out.length
        transToOrigList += s.length

        val annotated = buildAnnotatedString {
            append(out.toString())
            styles.forEach { (from, to, style) ->
                val tFrom = origToTrans[from.coerceIn(0, s.length)]
                val tTo = origToTrans[to.coerceIn(0, s.length)]
                if (tFrom < tTo) addStyle(style, tFrom, tTo)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, s.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrigList[offset.coerceIn(0, out.length)]
        }
        return TransformedText(annotated, mapping)
    }
}
