package com.ldlywt.note.ui.page.router

import kotlinx.serialization.Serializable

/** 侧边栏「无标签」入口使用的特殊 tag 标识，复用 TagDetail 页面展示所有无标签笔记。 */
const val NO_TAG_KEY = "__ideamemo_no_tag__"

/** 侧边栏「收藏」入口使用的特殊 tag 标识，复用 TagDetail 页面展示所有已收藏笔记。 */
const val COLLECTED_KEY = "__ideamemo_collected__"

@Serializable
sealed class Screen {

    @Serializable
    data object Main : Screen()

    @Serializable
    data object Welcome : Screen()

    @Serializable
    data object Explore : Screen()

    @Serializable
    data class InputDetail(val id: Long) : Screen()

    @Serializable
    data class MemoPreview(val id: Long) : Screen()

    @Serializable
    object TagList : Screen()

    @Serializable
    data class TagDetail(val tag: String) : Screen()

    @Serializable
    data class YearDetail(val year: String) : Screen()

    @Serializable
    data class DateRangePage(val startTime: Long, val endTime: Long) : Screen()

    @Serializable
    data class LocationDetail(val location: String) : Screen()

    @Serializable
    object Search : Screen()

    @Serializable
    data class Share(val id: Long) : Screen()

    /** AI 摘要结果分享：文本由 AiShareHolder 内存暂存，无需在路由中传递。 */
    @Serializable
    data object ShareAi : Screen()

    @Serializable
    object DataManager : Screen()

    /** S3 节点配置独立页面。 */
    @Serializable
    object S3Config : Screen()

    /** 双端同步设置页（状态/开关/手动拉推/设备名/断开/历史）。 */
    @Serializable
    object SyncSettings : Screen()

    @Serializable
    object Statistics : Screen()

    @Serializable
    object RandomWalk : Screen()

    @Serializable
    object Gallery : Screen()

    @Serializable
    data class PictureDisplay(val pathList: List<String>, val curIndex: Int, val timestamps: List<Long>) : Screen()

    @Serializable
    object MoreInfo : Screen()

    @Serializable
    object DonatePage : Screen()

    @Serializable
    object RecycleBin : Screen()

    @Serializable
    object AiSummary : Screen()

    /**
     * AI 聊天页（独立全屏页）：问 AI / 快捷生成 / 历史会话都进这里。
     * sessionId 指定要打开的历史会话；initialPrompt 进页自动发送（快捷生成）；
     * newChat 为 true 时进页先开新对话。三者互斥，优先级 newChat > sessionId > initialPrompt。
     */
    @Serializable
    data class AiChat(
        val sessionId: Long? = null,
        val initialPrompt: String? = null,
        val newChat: Boolean = false,
    ) : Screen()
}