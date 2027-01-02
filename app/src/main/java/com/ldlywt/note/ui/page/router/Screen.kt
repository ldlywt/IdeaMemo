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
    data class MemoPreview(val id: Long, val highlight: String = "") : Screen()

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
    object About : Screen()

    /** 薪火计划主页：Pro 权益 + 三入口（任意金额 / 共创人 / 分享推荐），任一方式都能开启 Pro。 */
    @Serializable
    object DonatePage : Screen()

    /** Pro 子页：任意金额捐赠开启 Pro。 */
    @Serializable
    object ProPage : Screen()

    /** 篝火计划子页：固定 ¥29.9 赞助，致谢墙 + 数据迁移协助。 */
    @Serializable
    object CampfirePage : Screen()

    /** 分享推荐子页：缘起故事 + 参与方式，分享也可开启 Pro。 */
    @Serializable
    object ShareRecommendPage : Screen()

    @Serializable
    object RecycleBin : Screen()

    @Serializable
    object AiSummary : Screen()

    /** 标签整理二级页：首屏快捷提问唯一入口进入，优化/精简/补标签都在这里。 */
    @Serializable
    object AiTagOrganize : Screen()

    /** 年度总结报告：8 页横滑，本地真实统计，AI 栏目首个入口。 */
    @Serializable
    object AiAnnualReport : Screen()

    /** 写给过去一年自己的一封信：信封动画生成页，展开信纸可滑动/分享。 */
    @Serializable
    object AiYearLetter : Screen()

    /** AI 对话列表页：历史会话列表 + 新建对话，点会话进 AiChat 继续聊。 */
    @Serializable
    object AiChatList : Screen()

    /** AI 配置页：通道选择（智谱免费 Key / DeepSeek 自备 Key）+ 自动标签 + 洞察频率。 */
    @Serializable
    object AiSettings : Screen()

    /** AI 用量统计页：逐笔 token 记录的概览/分通道/趋势/按功能，数据只存本机。 */
    @Serializable
    object AiUsage : Screen()

    /** AI 洞察页：深棕信封开启深度报告，按时间段翻阅笔记，「换一条」重新抽样生成。 */
    @Serializable
    object AiInsight : Screen()

    /** 09 主题脉络 · 成文页。 */
    @Serializable
    object AiThemeThreads : Screen()

    /** 时间线梳理页：一周/一个月 AI 梳理定调、主线、转折与未闭环。 */
    @Serializable
    object AiTimelineReview : Screen()

    /** 10 记忆档案页：默认关，只存本机。 */
    @Serializable
    object AiMemoryProfile : Screen()

    /** 07 每日回声页：本地排期 3 卡 + 一卡一问。 */
    @Serializable
    object AiDailyEcho : Screen()

    /** 08 Skill 工坊列表页。 */
    @Serializable
    object AiSkillStudio : Screen()

    /** Skill 编辑页：skillId 为空新建，内置模板编辑存副本。 */
    @Serializable
    data class AiSkillEdit(val skillId: String) : Screen()

    /** Skill 运行页：发送预览 → 结果预览 → 落卡。 */
    @Serializable
    data class AiSkillRun(val skillId: String) : Screen()

    /** 04 语义找一找页：本地混合召回 + 带引用回答。 */
    @Serializable
    object AiSemanticSearch : Screen()

    /** 03 截图识卡页：图片卡手动识别，逐项确认，OCR 全文进搜索索引。 */
    @Serializable
    data class AiImageCard(val noteId: Long) : Screen()

    /** AI 灵感功能结果页：feature 为 AiFeatureKind.name（旧笔记重逢/本月回顾/待办梳理）。 */
    @Serializable
    data class AiFeature(val feature: String) : Screen()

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
        /** 洞察深聊引用的笔记 id；pinnedOnly 时只参考这些笔记。参考范围由提问意图解析，不走路由参数。 */
        val pinnedNoteIds: List<Long> = emptyList(),
        val pinnedOnly: Boolean = false,
        /** 提问梳理入口：空状态展示预设问题 chips（月度回顾/待办梳理等）。 */
        val showPresets: Boolean = false,
    ) : Screen()
}