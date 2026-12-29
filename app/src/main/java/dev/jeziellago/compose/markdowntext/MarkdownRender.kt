package dev.jeziellago.compose.markdowntext

import android.content.Context
import coil.ImageLoader
import coil.imageLoader
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.SoftBreakAddsNewLinePlugin
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin
import com.ldlywt.note.ui.theme.DocumentTypography
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.image.coil.CoilImagesPlugin
import io.noties.markwon.linkify.LinkifyPlugin

internal object MarkdownRender {

    fun create(
        context: Context,
        imageLoader: ImageLoader?,
        linkifyMask: Int,
        enableSoftBreakAddsNewLine: Boolean,
        onLinkClicked: ((String) -> Unit)? = null,
        documentTypography: Boolean = false,
    ): Markwon {
        val coilImageLoader = imageLoader ?: context.imageLoader
        return Markwon.builder(context)
            .usePlugin(HtmlPlugin.create())
            .usePlugin(CoilImagesPlugin.create(context, coilImageLoader))
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .usePlugin(LinkifyPlugin.create(linkifyMask))
            .apply {
                if (enableSoftBreakAddsNewLine) {
                    usePlugin(SoftBreakAddsNewLinePlugin.create())
                }
            }
            .apply {
                if (documentTypography) {
                    // 飞书文档排版：标题阶梯 26/22/20/18/17/15（相对正文 15），
                    // 标题无下划线分隔，引用竖条 3dp，分割线 1dp，
                    // 列表/引用缩进 24dp，代码块边距 12dp。
                    val density = context.resources.displayMetrics.density
                    fun dp(value: Float): Int = (value * density).toInt()
                    usePlugin(object : AbstractMarkwonPlugin() {
                        override fun configureTheme(builder: MarkwonTheme.Builder) {
                            builder
                                .headingTextSizeMultipliers(DocumentTypography.headingMultipliers)
                                .headingBreakHeight(0)
                                .blockMargin(dp(24f))
                                .blockQuoteWidth(dp(3f))
                                .bulletWidth(dp(5f))
                                .codeBlockMargin(dp(12f))
                                .thematicBreakHeight(dp(1f))
                        }
                    })
                }
            }
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                    // Setting [MarkwonConfiguration.Builder.linkResolver] overrides
                    // Markwon's default behaviour - see Markwon's [LinkResolverDef]
                    // and how it's used in [M
                    // Only use it if the client explicitly wants to handle link clicks.
                    onLinkClicked ?: return
                    builder.linkResolver { _, link ->
                        // handle individual clicks on Textview link
                        onLinkClicked.invoke(link)
                    }
                }
            })
            .build()
    }
}
