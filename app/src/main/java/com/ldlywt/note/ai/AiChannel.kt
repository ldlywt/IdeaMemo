package com.ldlywt.note.ai

/**
 * AI 服务通道（整个 AI 模块属薪火计划权益，未开启薪火时所有入口跳薪火计划页）。
 *
 * - [ZHIPU] 主通道：智谱 GLM-4-Flash-250414，用户注册一次填自己的免费 Key
 *   （128K 上下文、输入输出全免费、并发比 GLM-4.7-Flash 宽松），Key 只存本机。
 * - [DEEPSEEK] 进阶：保留原有 DeepSeek 自备 Key（按量付费给 DeepSeek）。
 *
 * 通道由用户在 AI 设置里显式选择后严格按所选通道发送，绝不偷偷换服务商；
 * 从未选过通道时按已有 Key 推断（智谱 > DeepSeek），都没有则默认智谱，
 * 填入免费 Key 后即可使用。旧版本保存的已移除通道名会按未选择处理并走此推断。
 */
enum class AiChannel {
    ZHIPU,
    DEEPSEEK,
    ;

    companion object {
        fun fromName(name: String?): AiChannel? =
            entries.firstOrNull { it.name == name }
    }
}
