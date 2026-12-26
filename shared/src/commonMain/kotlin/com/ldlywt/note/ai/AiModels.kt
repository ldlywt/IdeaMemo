package com.ldlywt.note.ai

import kotlinx.serialization.Serializable

/**
 * AI 对话的共享模型。阶段 2 从 AiSummaryViewModel / AiChatHistoryStore
 * 迁入 shared commonMain；序列化字段与旧版完全一致，历史会话 JSON 可直接读。
 * 界面文案（labelRes）留在 Android UI 层映射，commonMain 不引用 R。
 */

/** 可选的参考时间范围。days 为自然天数（-1 表示全部）。 */
@Serializable
enum class SummaryRange(val days: Long) {
    DAYS_7(7),
    MONTH_1(30),
    MONTHS_3(90),
    HALF_YEAR(180),
    YEAR_1(365),
    ALL(-1),
}

/**
 * AI 回答实际参考过的一篇笔记的轻量引用（随消息持久化）。
 * 只记录本次发送真正纳入上下文的笔记，界面据此展示「参考笔记」小卡并可跳转详情；
 * 历史旧消息没有此字段时为空列表，界面不展示，不编造引用。
 */
@Serializable
data class NoteReference(
    val noteId: Long,
    val title: String,
    val createTime: Long,
    val tags: List<String> = emptyList(),
    /** 正文摘录，仅供「＋选上下文」的最近笔记列表展示；引用卡不使用。 */
    val excerpt: String = "",
)

/** 标签范围选项：标签名（带 #）与该标签下未删除、有正文的笔记数。 */
data class TagScopeOption(
    val tag: String,
    val noteCount: Int,
)

/** 对话流中的一条消息：用户输入与 AI 回复都会持续保留。 */
@Serializable
data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val content: String,
    /** 发送这条消息时参考的时间范围标签 */
    val rangeLabel: String? = null,
    val noteCount: Int = 0,
    val isError: Boolean = false,
    /** AI 回答实际参考的笔记（最多 3 篇）；用户消息与历史旧消息为空。 */
    val references: List<NoteReference> = emptyList(),
)

/** 一段可恢复、可继续的对话会话。 */
@Serializable
data class ChatSession(
    val id: Long,
    val title: String,
    val updatedAt: Long,
    val range: SummaryRange,
    /** 该会话的标签范围（null = 全部标签）；旧版本历史无此字段，默认 null 兼容。 */
    val tag: String? = null,
    val messages: List<ChatMessage> = emptyList(),
)
