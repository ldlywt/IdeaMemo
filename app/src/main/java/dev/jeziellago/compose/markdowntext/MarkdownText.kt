package dev.jeziellago.compose.markdowntext

import android.content.Context
import android.os.Build
import android.text.Spannable
import android.text.SpannableString
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.util.Linkify
import android.view.View
import android.widget.TextView
import androidx.annotation.FontRes
import androidx.annotation.IdRes
import androidx.compose.foundation.clickable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.TextViewCompat
import coil.ImageLoader
import com.ldlywt.note.utils.TopicUtils
import io.noties.markwon.Markwon

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    linkColor: Color = Color.Unspecified,
    truncateOnTextOverflow: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    isTextSelectable: Boolean = false,
    autoSizeConfig: AutoSizeConfig? = null,
    @FontRes fontResource: Int? = null,
    style: TextStyle = LocalTextStyle.current,
    @IdRes viewId: Int? = null,
    onClick: (() -> Unit)? = null,
    // this option will disable all clicks on links, inside the markdown text
    // it also enable the parent view to receive the click event
    disableLinkMovementMethod: Boolean = false,
    imageLoader: ImageLoader? = null,
    autoLink: Boolean = true,
    linkifyMask: Int = if (autoLink) Linkify.EMAIL_ADDRESSES or Linkify.PHONE_NUMBERS or Linkify.WEB_URLS else 0,
    enableSoftBreakAddsNewLine: Boolean = true,
    onLinkClicked: ((String) -> Unit)? = null,
    onTextLayout: ((numLines: Int) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    highlightText: String = "",
    documentTypography: Boolean = false,
) {
    val defaultColor: Color = LocalContentColor.current
    // AI 生成长文（disableLinkMovementMethod）走纯 Compose 渲染：
    // AndroidView+TextView 嵌在 LazyColumn/verticalScroll 里会吃掉纵向拖动，
    // 清 movementMethod / onTouchEvent 返回 false 真机仍滑不动，必须绕开互操作层。
    if (disableLinkMovementMethod && onClick == null && !isTextSelectable) {
        ComposeMarkdownText(
            markdown = markdown,
            modifier = modifier,
            style = style.copy(color = style.color.takeOrElse { defaultColor }),
            linkColor = linkColor,
            maxLines = maxLines,
            highlightText = highlightText,
        )
        return
    }
    val context: Context = LocalContext.current
    val markdownRender: Markwon =
        remember(linkifyMask, documentTypography) {
            MarkdownRender.create(
                context,
                imageLoader,
                linkifyMask,
                enableSoftBreakAddsNewLine,
                onLinkClicked,
                documentTypography
            )
        }

    val androidViewModifier = if (onClick != null) {
        Modifier
            .clickable { onClick() }
            .then(modifier)
    } else {
        modifier
    }
    AndroidView(
        modifier = androidViewModifier,
        factory = { factoryContext ->

            val linkTextColor = linkColor.takeOrElse { style.color.takeOrElse { defaultColor } }

            CustomTextView(factoryContext).apply {
                viewId?.let { id = viewId }
                fontResource?.let { font -> applyFontResource(font) }

                setMaxLines(maxLines)
                setLinkTextColor(linkTextColor.toArgb())

                setTextIsSelectable(isTextSelectable)

                if (disableLinkMovementMethod) {
                    // 不吞触摸：长文本在 LazyColumn/verticalScroll 里靠外层滚动
                    movementMethod = null
                    isClickable = false
                    isFocusable = false
                    isLongClickable = false
                } else if (!isTextSelectable) {
                    movementMethod = LinkMovementMethod.getInstance()
                }

                if (truncateOnTextOverflow) enableTextOverflow()

                autoSizeConfig?.let { config ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                            this,
                            config.autoSizeMinTextSize,
                            config.autoSizeMaxTextSize,
                            config.autoSizeStepGranularity,
                            config.unit
                        )
                    }
                }
            }
        },
        update = { textView ->
            with(textView) {
                applyTextColor(style.color.takeOrElse { defaultColor }.toArgb())
                applyFontSize(style)
                applyLineHeight(style)
                applyLetterSpacing(style)
                applyTextDecoration(style)

                with(style) {
                    applyTextAlign(textAlign)
                    fontStyle?.let { applyFontStyle(it) }
                    fontWeight?.let { applyFontWeight(it) }
                    fontFamily?.let { applyFontFamily(it) }
                }
            }
            markdownRender.setMarkdown(textView, markdown)
            if (disableLinkMovementMethod) {
                textView.movementMethod = null
                textView.isClickable = false
                textView.isFocusable = false
                textView.isLongClickable = false
            } else if (isTextSelectable) {
                // When selectable, we don't want LinkMovementMethod as it conflicts with selection
                if (textView.movementMethod is LinkMovementMethod) {
                    textView.movementMethod = null
                    textView.setTextIsSelectable(true)
                }
            }

            if (onTextLayout != null) {
                textView.post {
                    onTextLayout(textView.lineCount)
                }
            }
            textView.maxLines = maxLines
            textView.highlightTagsWithClick(onTagClick, isTextSelectable, disableLinkMovementMethod)
            textView.highlightSearchText(highlightText)
        }
    )
}

// TextView 扩展方法，传递回调函数处理点击事件
fun TextView.highlightTagsWithClick(
    onTagClick: ((String) -> Unit)?,
    isTextSelectable: Boolean,
    disableLinkMovementMethod: Boolean = false,
) {
    val originalText = this.text.toString()
    
    // 使用新的正则逻辑获取需要高亮的标签
    val matcher = TopicUtils.pattern.matcher(originalText)
    val foundTags = mutableListOf<Pair<Int, Int>>()
    while (matcher.find()) {
        foundTags.add(Pair(matcher.start(), matcher.end()))
    }

    if (foundTags.isEmpty()) return

    // 创建 SpannableString 用于设置文字的不同样式
    val spannableString = SpannableString(this.text)
    val textColor = android.graphics.Color.parseColor("#4D84F7")

    // 遍历匹配到的标签索引
    for (tagRange in foundTags) {
        val startIndex = tagRange.first
        val endIndex = tagRange.second
        val tagText = originalText.substring(startIndex, endIndex)

        // 设置文字颜色为蓝色
        spannableString.setSpan(
            ForegroundColorSpan(textColor),
            startIndex,
            endIndex,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        // 设置点击事件，并重写 updateDrawState 去掉下划线
        spannableString.setSpan(object : ClickableSpan() {
            override fun onClick(widget: View) {
                // 触发回调，将当前点击的完整 tag 传递出去 (包含 /)
                onTagClick?.invoke(tagText)
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = textColor
                ds.isUnderlineText = false
            }
        }, startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    // 将设置好的 SpannableString 应用到 TextView
    this.text = spannableString

    // 使 TextView 支持点击（禁用链接移动时只高亮不接管触摸，保证外层可滚动）
    if (!isTextSelectable && !disableLinkMovementMethod) {
        this.movementMethod = LinkMovementMethod.getInstance()
        this.highlightColor = android.graphics.Color.TRANSPARENT
    }
}

fun TextView.highlightSearchText(rawHighlightText: String) {
    val highlightText = rawHighlightText.trim()
    if (highlightText.isEmpty()) return
    // Markwon 产出偶为只读 Spanned：包一层 SpannableString 保证高亮 span 能挂上
    val spannable = (text as? Spannable) ?: SpannableString(text).also { text = it }
    val content = spannable.toString()
    // 关键词高亮逐个亮起（300ms，命中处间隔 80ms）；同一内容重组时直接全亮不重播
    val animKey = highlightText + "|" + content.hashCode()
    val alreadyAnimated = getTag(HIGHLIGHT_ANIM_TAG) == animKey
    if (!alreadyAnimated) setTag(HIGHLIGHT_ANIM_TAG, animKey)
    val animatorScale = runCatching {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }.getOrDefault(1f)
    var start = 0
    var hitIndex = 0
    while (start < content.length) {
        val index = content.indexOf(highlightText, start, ignoreCase = true)
        if (index == -1) break
        val span = AnimatedHighlightSpan()
        spannable.setSpan(
            span,
            index,
            index + highlightText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        if (alreadyAnimated || animatorScale == 0f) {
            span.alpha = 255
        } else {
            val delayMs = (hitIndex.coerceAtMost(7) * 80).toLong()
            android.animation.ValueAnimator.ofInt(0, 255).apply {
                duration = 300
                startDelay = delayMs
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener { animator ->
                    span.alpha = animator.animatedValue as Int
                    invalidate()
                }
                start()
            }
        }
        hitIndex++
        start = index + highlightText.length
    }
}

private val HIGHLIGHT_ANIM_TAG = com.ldlywt.note.R.id.markdown_highlight_anim_key

/** 背景色 alpha 可动画的高亮 span（橙底+深色加粗，issue #76 反馈金色不明显）。 */
private class AnimatedHighlightSpan :
    android.text.style.CharacterStyle(), android.text.style.UpdateAppearance {
    var alpha: Int = 0
    override fun updateDrawState(ds: TextPaint) {
        ds.bgColor = android.graphics.Color.argb(alpha, 0xFF, 0xB3, 0x40)
        if (alpha > 0) {
            ds.color = android.graphics.Color.rgb(0x3D, 0x1E, 0x00)
            ds.isFakeBoldText = true
        }
    }
}
