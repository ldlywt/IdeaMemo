package com.ldlywt.note.ai

/**
 * AI 服务通道（整个 AI 模块属薪火计划权益，未开启薪火时所有入口跳薪火计划页）。
 *
 * - [ZHIPU] 主通道：智谱 GLM-4.7-Flash，用户注册一次填自己的免费 Key
 *   （200K 上下文、输入输出全免费、中文强），Key 只存本机。
 * - [POLLINATIONS] 免注册体验兜底：免 Key 直接用，但每 IP 约 45 秒才能发一次、
 *   每天最多 100 次（UTC 0 点重置）、单次提示词上限 1.6 万字符；
 *   适合先体验，批量标签整理在此通道禁用（改走本地规则并引导换通道）。
 * - [DEEPSEEK] 进阶：保留原有 DeepSeek 自备 Key（按量付费给 DeepSeek）。
 *
 * 通道由用户在 AI 设置里显式选择后严格按所选通道发送，绝不偷偷换服务商；
 * 从未选过通道时按已有 Key 推断（智谱 > DeepSeek），都没有则落到免注册体验兜底，
 * 让新用户零门槛先用上，再在限速提示处引导填智谱免费 Key。
 */
enum class AiChannel {
    ZHIPU,
    POLLINATIONS,
    DEEPSEEK,
    ;

    /** 该通道是否需要用户填自己的 API Key（免注册体验不需要）。 */
    val needsKey: Boolean get() = this != POLLINATIONS

    companion object {
        fun fromName(name: String?): AiChannel? =
            entries.firstOrNull { it.name == name }
    }
}
