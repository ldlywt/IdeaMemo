package com.ldlywt.note.ai

import com.ldlywt.note.utils.SharedPreferencesUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ChatRequest(
    // 智谱 / DeepSeek 必须显式带上 model；thinking 仅 DeepSeek 需要，见 executeChat() 组装处。
    val model: String,
    val messages: List<Message>,
    val thinking: Thinking? = null,
    @SerialName("max_tokens") val maxTokens: Int = 1200,
) {
    @Serializable data class Message(val role: String, val content: String)
    @Serializable data class Thinking(val type: String = "disabled")
}

@Serializable
private data class ChatResponse(
    val choices: List<Choice> = emptyList(),
    val error: ApiError? = null,
    val model: String? = null,
    val usage: Usage? = null,
) {
    @Serializable data class Choice(val message: Message)
    @Serializable data class Message(val content: String? = null)
    @Serializable data class ApiError(val code: Int? = null, val message: String? = null)

    /** OpenAI 兼容 usage：DeepSeek 另有 prompt_cache_hit/miss_tokens，智谱只有三项。 */
    @Serializable
    data class Usage(
        @SerialName("prompt_tokens") val promptTokens: Long = 0,
        @SerialName("completion_tokens") val completionTokens: Long = 0,
        @SerialName("prompt_cache_hit_tokens") val promptCacheHitTokens: Long = 0,
        @SerialName("prompt_tokens_details") val promptTokensDetails: PromptTokensDetails? = null,
    ) {
        @Serializable
        data class PromptTokensDetails(@SerialName("cached_tokens") val cachedTokens: Long = 0)

        val cacheHitTokens: Long
            get() = maxOf(promptCacheHitTokens, promptTokensDetails?.cachedTokens ?: 0)
    }
}

/**
 * AI 笔记服务：智谱 / DeepSeek 两通道共用一套 OpenAI 兼容 Chat Completions 调用，
 * 只换 baseUrl / model / Key（类名沿用旧名，避免全仓改名）。
 *
 * - 智谱 GLM-4-Flash-250414（主通道，免费 Key，免费档并发宽松）/ DeepSeek（自备 Key 进阶）。
 * - 严格按用户所选通道发送（见 [AiChannel]），不偷偷换服务商；
 *   整个 AI 模块属薪火计划，未开启薪火时 [chat] 直接拒绝（入口层另有跳转门控）。
 * - API Key 仅保存在本机 DataStore，不参与任何备份。
 * - 只有用户主动使用 AI 功能时，所选范围的笔记正文才会被发送到所选通道。
 * - 会话内按笔记内容签名缓存，避免重复点击重复请求。
 */

@Singleton
class DeepSeekSummaryRepository @Inject constructor() {

    // model / thinking / max_tokens 都是带默认值的构造参数，
    // 必须 encodeDefaults=true，否则会被整个省略导致 DeepSeek 报 missing field。
    private val requestJson = Json { encodeDefaults = true; explicitNulls = false; ignoreUnknownKeys = true }
    private val responseJson = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /** 会话内缓存：笔记内容签名 -> 摘要结果。 */
    private val memoryCache = mutableMapOf<String, String>()

    fun cached(signature: String): String? = memoryCache[signature]

    fun signature(source: String): String = MessageDigest.getInstance("SHA-256")
        .digest(source.toByteArray())
        .joinToString("") { "%02x".format(it) }

    suspend fun summarize(notesText: String, rangeLabel: String): String =
        withContext(Dispatchers.IO) {
            // 缓存按通道隔离：换通道后不把上一家的结果当这一家的
            val sig = signature(SharedPreferencesUtils.aiChannelNow().name + "\n" + notesText)
            memoryCache[sig]?.let { return@withContext it }

            val result = chat(
                feature = AiUsageFeature.SUMMARY,
                messages = listOf(
                    ChatRequest.Message(role = "system", content = SYSTEM_PROMPT.trimIndent()),
                    ChatRequest.Message(
                        role = "user",
                        content = "以下是我 $rangeLabel 记录的笔记，请按系统要求进行总结与思考：\n\n$notesText",
                    ),
                ),
            )
            memoryCache[sig] = result
            result
        }

    /**
     * 用户自己输入问题，结合所选时间范围内的笔记一起交给 AI 回答。
     * 用户输入千变万化，因此不做缓存。
     */
    suspend fun ask(userText: String, notesText: String, rangeLabel: String): String = chat(
        feature = AiUsageFeature.CHAT,
        messages = listOf(
            ChatRequest.Message(role = "system", content = ASK_SYSTEM_PROMPT.trimIndent()),
            ChatRequest.Message(
                role = "user",
                content = "以下是我 $rangeLabel 记录的笔记，请只依据这些笔记回答我的问题：\n\n$notesText\n\n我的问题是：$userText",
            ),
        ),
    )

    /** 多轮对话中的一条历史消息。 */
    data class ChatTurn(val isUser: Boolean, val text: String)

    /**
     * 持续对话：携带此前的问答历史，并只以当前所选时间范围内的笔记为依据回答新问题。
     * 参考笔记随每次提问一起提供，历史对话仅用于理解上下文与指代，不会把旧笔记当成事实来源。
     */
    suspend fun chatWithContext(
        history: List<ChatTurn>,
        userInput: String,
        notesText: String,
        rangeLabel: String,
    ): String = chat(
        feature = AiUsageFeature.CHAT,
        messages = buildList {
            add(ChatRequest.Message(role = "system", content = CHAT_SYSTEM_PROMPT.trimIndent()))
            history.forEach { turn ->
                add(ChatRequest.Message(role = if (turn.isUser) "user" else "assistant", content = turn.text))
            }
            add(
                ChatRequest.Message(
                    role = "user",
                    content = buildString {
                        append("【参考笔记 · 所选时间范围：$rangeLabel】\n")
                        append(notesText)
                        append("\n\n请结合以上笔记和此前的对话，回答我的问题：")
                        append(userInput)
                    },
                ),
            )
        },
        maxTokens = 1200,
    )

    /**
     * 为单条笔记生成 1 个简短标签（不含 #）。
     *
     * - [existingTags] 是用户已有的全部标签，模型会优先复用，避免同义标签碎片化；
     * - 遵循「尽量简短、尽量复用、尽量贴合内容」三条规则；
     * - 调用方负责在写回前检查笔记是否已存在 #标签。
     */
    suspend fun suggestTag(noteContent: String, existingTags: List<String>): String {
        val clean = sanitizeTags(noteContent)
        val reply = chat(
            feature = AiUsageFeature.TAG,
            messages = listOf(
                ChatRequest.Message(role = "system", content = TAG_SUGGEST_PROMPT.trimIndent()),
                ChatRequest.Message(
                    role = "user",
                    content = buildString {
                        append("现有标签（优先复用与正文核心主题一致的）：\n")
                        append(if (existingTags.isEmpty()) "（暂无）" else existingTags.take(120).joinToString("、"))
                        append("\n\n笔记内容：\n")
                        append(clean)
                    },
                ),
            ),
            maxTokens = 80,
        )
        return sanitizeTagToken(reply) ?: error("AI 未返回有效标签，请重试")
    }

    /**
     * 为每日洞察生成文案：入参只有本地规则算出的真实事实与候选笔记片段，
     * 只输出「发现」与「反问」两行；调用方校验数字来源，防编造。
     */
    suspend fun generateInsightText(facts: String, excerpts: String): String = chat(
        feature = AiUsageFeature.INSIGHT,
        messages = listOf(
            ChatRequest.Message(role = "system", content = INSIGHT_SYSTEM_PROMPT.trimIndent()),
            ChatRequest.Message(
                role = "user",
                content = "本地统计事实：$facts\n\n相关笔记片段：\n$excerpts",
            ),
        ),
        maxTokens = 200,
    )

    /**
     * 深度洞察：调用方按所选时间段（近 30 天 / 90 天 / 半年 / 一年）本地统计并
     * 按月抽样精读，这里只把本地统计 + 抽样原文交给所选通道，按设计深度提示词
     * 生成 600–900 字结构化报告（分段标记供 App 解析成卡片）。
     */
    suspend fun generateDeepInsightText(
        rangeLabel: String,
        stats: String,
        notesText: String,
    ): String = chat(
        feature = AiUsageFeature.DEEP_INSIGHT,
        messages = listOf(
            ChatRequest.Message(role = "system", content = DEEP_INSIGHT_SYSTEM_PROMPT.trimIndent()),
            ChatRequest.Message(
                role = "user",
                content = "所选时间段：$rangeLabel\n\n本地统计（真实数据，频次只能引用这里的数字）：\n" +
                    "$stats\n\n以下是该时段按月抽样的我的笔记（含日期与标签），请直接生成深度洞察报告，" +
                    "不要向我索要日期、范围或更多内容：\n\n$notesText",
            ),
        ),
        maxTokens = 1700,
    )

    /**
     * 写给过去一年自己的一封信：调用方按月抽样过去 365 天的真实笔记并附本地统计，
     * 这里只把抽样原文交给所选通道，按用户给定提示词写成一封信。
     */
    suspend fun generateYearLetterText(stats: String, notesText: String): String = chat(
        feature = AiUsageFeature.YEAR_LETTER,
        messages = listOf(
            ChatRequest.Message(role = "system", content = YEAR_LETTER_SYSTEM_PROMPT.trimIndent()),
            ChatRequest.Message(
                role = "user",
                content = "本地统计（真实数据，仅作背景，不要写成年度报告）：\n$stats\n\n以下是过去一年按月抽样的我的笔记，请回顾它们，给我写这封信：\n\n$notesText",
            ),
        ),
        maxTokens = 1800,
    )

    /**
     * 灵感功能（旧笔记重逢/本月回顾/待办梳理）通用生成：
     * 调用方已从本地抽好真实笔记并写好克制的系统提示词，这里只走所选通道发送。
     */
    suspend fun generateFeatureText(
        systemPrompt: String,
        userText: String,
        maxTokens: Int,
        feature: String = AiUsageFeature.OTHER,
    ): String = chat(
        feature = feature,
        messages = listOf(
            ChatRequest.Message(role = "system", content = systemPrompt),
            ChatRequest.Message(role = "user", content = userText),
        ),
        maxTokens = maxTokens,
    )

    /**
     * 截图识卡（03）：智谱视觉模型识别一张图片。
     * 付费/按量能力，默认关、由用户手动触发；DeepSeek 通道不支持视觉，
     * 直接明确报错，绝不静默切换到智谱。返回模型原始文本（调用方解析 JSON）。
     */
    suspend fun recognizeImage(base64Jpeg: String, prompt: String): String {
        if (!SharedPreferencesUtils.proActivated.first()) {
            throw IllegalStateException("AI 功能在薪火计划内，开启薪火计划后即可使用")
        }
        val channel = SharedPreferencesUtils.aiChannelNow()
        if (channel != AiChannel.ZHIPU) {
            throw IllegalStateException("当前通道 DeepSeek 不支持图片识别，请在 AI 设置中切换到智谱通道后再试")
        }
        val config = resolveChannel(null, null)
        val payload = buildJsonObject {
            put("model", "glm-4v-flash")
            put("max_tokens", 1200)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", buildJsonArray {
                        add(buildJsonObject {
                            put("type", "image_url")
                            put("image_url", buildJsonObject {
                                put("url", "data:image/jpeg;base64,$base64Jpeg")
                            })
                        })
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", prompt)
                        })
                    })
                })
            })
        }
        return withContext(Dispatchers.IO) {
            executeRawChat(config, payload.toString(), AiUsageFeature.IMAGE_CARD)
        }
    }

    /**
     * 语义向量（04 可选）：智谱 Embedding-3，按量计费、默认关、用户单独开启后
     * 才调用；只对本地召回的候选片段做重排，向量缓存存本机。
     * DeepSeek 通道无向量接口，明确报错不静默切换。
     */
    suspend fun embedTexts(texts: List<String>): List<List<Float>> {
        if (texts.isEmpty()) return emptyList()
        if (!SharedPreferencesUtils.proActivated.first()) {
            throw IllegalStateException("AI 功能在薪火计划内，开启薪火计划后即可使用")
        }
        val channel = SharedPreferencesUtils.aiChannelNow()
        if (channel != AiChannel.ZHIPU) {
            throw IllegalStateException("当前通道 DeepSeek 不支持语义向量，已使用本地检索")
        }
        val config = resolveChannel(null, null)
        val payload = buildJsonObject {
            put("model", "embedding-3")
            put("input", JsonArray(texts.map { JsonPrimitive(it.take(2000)) }))
        }
        val body = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("https://open.bigmodel.cn/api/paas/v4/embeddings")
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer ${config.apiKey}")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error(channelErrorMessage(config, resp.code, null))
                }
                text
            }
        }
        val root = runCatching { responseJson.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: error("智谱向量接口返回异常，请稍后重试")
        // 向量接口 usage 只有 prompt/total tokens，读到才记（智谱免费只记量）
        root["usage"]?.let { usageEl ->
            val usageObj = runCatching { usageEl.jsonObject }.getOrNull()
            val prompt = usageObj?.get("prompt_tokens")?.let {
                runCatching { it.jsonPrimitive.contentOrNull?.toLongOrNull() }.getOrNull()
            } ?: 0L
            AiUsageStore.record(
                channel = config.channel,
                model = "embedding-3",
                feature = AiUsageFeature.SEMANTIC,
                promptTokens = prompt,
                completionTokens = 0,
            )
        }
        val data = root["data"]?.jsonArray ?: error("智谱向量接口没有返回向量")
        return data.map { item ->
            item.jsonObject["embedding"]?.jsonArray
                ?.map { it.jsonPrimitive.contentOrNull?.toFloatOrNull() ?: 0f }
                ?: emptyList()
        }
    }

    /** 发送已组装好的 Chat Completions JSON（视觉等非纯文本消息用），复用错误映射。 */
    private suspend fun executeRawChat(
        config: ChannelConfig,
        bodyJson: String,
        feature: String = AiUsageFeature.OTHER,
    ): String =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(config.url)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer ${config.apiKey}")
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val decoded = runCatching { responseJson.decodeFromString<ChatResponse>(body) }.getOrNull()
                when {
                    !resp.isSuccessful ->
                        error(channelErrorMessage(config, resp.code, decoded?.error?.message))
                    decoded?.error != null ->
                        error(decoded.error.message?.let { "${config.displayName} 请求失败：$it" }
                            ?: "${config.displayName} 请求失败")
                    else -> {
                        recordUsage(config, feature, decoded)
                        val content = decoded?.choices?.firstOrNull()?.message?.content?.trim().orEmpty()
                        if (content.isBlank()) error("${config.displayName}没有返回内容，请稍后重试")
                        content
                    }
                }
            }
        }

    /** 规范化单个标签 token：去 #、去空白与换行、只保留符合 TopicUtils 正则的字符、限制长度。 */
    private fun sanitizeTagToken(raw: String): String? {
        val cleaned = raw.trim().trim('#').trim().replace(Regex("\\s+"), "")
        // 只保留汉字、ASCII 字母数字、/（与 TopicUtils.pattern 一致），并拒绝纯 / 或空
        val allowed = cleaned.filter {
            it in '\u4e00'..'\u9fa5' || it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '/'
        }.trim('/')
        if (allowed.isBlank() || allowed.length > 10) return null
        return allowed
    }

    /** 清洗笔记正文供发送：压缩连续空白与长度，避免浪费 token。 */
    private fun sanitizeTags(text: String): String =
        text.replace(Regex("\\s+"), " ").trim().take(600)

    /**
     * 用一次极小的请求验证 Key / 网络是否可用。
     * [keyOverride] 用于刚输入、尚未保存的 Key；为空时读取本机已保存的 Key。
     * [channelOverride] 用于在通道设置里测试尚未选中的通道（智谱 / DeepSeek）。
     */
    suspend fun testConnection(
        keyOverride: String? = null,
        channelOverride: AiChannel? = null,
    ): String {
        val reply = chat(
            feature = AiUsageFeature.TEST,
            messages = listOf(
                ChatRequest.Message(role = "user", content = "请只回复 OK 两个字母。"),
            ),
            maxTokens = 8,
            keyOverride = keyOverride,
            channelOverride = channelOverride,
        )
        if (reply.isBlank()) error("AI 通道返回了空内容，请稍后重试")
        return "连接成功，API Key 可用"
    }

    /** 一次请求实际落到的通道配置：地址 / 模型 / Key / 展示名。 */
    private data class ChannelConfig(
        val channel: AiChannel,
        val url: String,
        val model: String,
        val apiKey: String,
        val displayName: String,
    )

    private suspend fun resolveChannel(
        keyOverride: String?,
        channelOverride: AiChannel?,
    ): ChannelConfig {
        val channel = channelOverride ?: SharedPreferencesUtils.aiChannelNow()
        return when (channel) {
            AiChannel.ZHIPU -> ChannelConfig(
                channel = channel,
                url = "https://open.bigmodel.cn/api/paas/v4/chat/completions",
                // glm-4.7-flash 免费档仅约 1 并发，高频调用易 429；
                // glm-4-flash-250414 是官方常驻免费模型（128K 上下文、16K 输出），实测最稳、延迟最低。
                model = "glm-4-flash-250414",
                apiKey = keyOverride?.takeIf { it.isNotBlank() }
                    ?: SharedPreferencesUtils.zhipuApiKey.first()
                    ?: throw IllegalStateException(
                        "请先在 AI 设置中填入智谱免费 Key",
                    ),
                displayName = "智谱 GLM",
            )
            AiChannel.DEEPSEEK -> ChannelConfig(
                channel = channel,
                url = "https://api.deepseek.com/chat/completions",
                model = "deepseek-v4-flash",
                apiKey = keyOverride?.takeIf { it.isNotBlank() }
                    ?: SharedPreferencesUtils.deepSeekApiKey.first()
                    ?: throw IllegalStateException(
                        "请先在 AI 设置中配置 DeepSeek API Key，或切换到智谱免费通道",
                    ),
                displayName = "DeepSeek",
            )
        }
    }

    private suspend fun chat(
        messages: List<ChatRequest.Message>,
        maxTokens: Int = 1200,
        keyOverride: String? = null,
        channelOverride: AiChannel? = null,
        feature: String = AiUsageFeature.OTHER,
    ): String {
        // 薪火门控兜底：入口层已做跳转，这里再挡一道，保证任何路径都不会
        // 在未开启薪火时把笔记发给 AI 服务商。
        if (!SharedPreferencesUtils.proActivated.first()) {
            throw IllegalStateException("AI 功能在薪火计划内，开启薪火计划后即可使用")
        }
        val config = resolveChannel(keyOverride, channelOverride)
        return withContext(Dispatchers.IO) { executeChat(config, messages, maxTokens, feature) }
    }

    /** 真正发一次 Chat Completions 请求（阻塞 IO，调用方保证线程/串行语义）。 */
    private suspend fun executeChat(
        config: ChannelConfig,
        messages: List<ChatRequest.Message>,
        maxTokens: Int,
        feature: String = AiUsageFeature.OTHER,
    ): String = withContext(Dispatchers.IO) {
        val payload = ChatRequest(
            model = config.model,
            messages = messages,
            // DeepSeek 需显式关思考省延迟；glm-4-flash-250414 无思考模式，不传该字段。
            thinking = if (config.channel == AiChannel.DEEPSEEK) {
                ChatRequest.Thinking(type = "disabled")
            } else {
                null
            },
            maxTokens = maxTokens,
        )
        val bodyJson = requestJson.encodeToString(payload)

        // 免费档偶发并发/过载（HTTP 429 或智谱 1302/1305），指数退避重试 3 次。
        var retryMessage: String? = null
        for (attempt in 0 until 4) {
            val request = Request.Builder()
                .url(config.url)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer ${config.apiKey}")
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            val shouldRetry = client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val decoded = runCatching { responseJson.decodeFromString<ChatResponse>(body) }.getOrNull()
                when {
                    !resp.isSuccessful -> {
                        val message = channelErrorMessage(config, resp.code, decoded?.error?.message)
                        if (resp.code == 429 && attempt < 3) {
                            retryMessage = message
                            true
                        } else {
                            error(message)
                        }
                    }
                    decoded?.error != null -> {
                        val code = decoded.error.code
                        val message = when (code) {
                            1302 -> "${config.displayName} 并发已满，请稍后重试"
                            1305 -> "${config.displayName} 服务繁忙，请稍后重试"
                            else -> decoded.error.message?.let { "${config.displayName} 请求失败：$it" }
                                ?: "${config.displayName} 请求失败"
                        }
                        if ((code == 1302 || code == 1305) && attempt < 3) {
                            retryMessage = message
                            true
                        } else {
                            error(message)
                        }
                    }
                    else -> {
                        // 先记用量再判空：内容为空也已实际消耗 token
                        recordUsage(config, feature, decoded)
                        val content = decoded?.choices?.firstOrNull()?.message?.content?.trim().orEmpty()
                        if (content.isBlank()) error("${config.displayName}没有返回内容，请稍后重试")
                        return@withContext content
                    }
                }
            }
            if (shouldRetry) delay(1000L * (1 shl attempt))
        }
        error(retryMessage ?: "${config.displayName} 请求失败，请稍后重试")
    }

    /** 读响应 usage 逐笔落本地统计；无 usage 不记、不编造。记账失败不影响 AI 结果。 */
    private fun recordUsage(config: ChannelConfig, feature: String, decoded: ChatResponse?) {
        val usage = decoded?.usage ?: return
        runCatching {
            AiUsageStore.record(
                channel = config.channel,
                model = decoded.model?.takeIf { it.isNotBlank() } ?: config.model,
                feature = feature,
                promptTokens = usage.promptTokens,
                completionTokens = usage.completionTokens,
                cacheHitTokens = usage.cacheHitTokens,
            )
        }
    }

    private fun channelErrorMessage(config: ChannelConfig, code: Int, detail: String?): String {
        val name = config.displayName
        return when (code) {
            400 -> if (detail?.contains("missing field", ignoreCase = true) == true) {
                "$name 请求格式不兼容，请稍后重试"
            } else {
                "$name 无法处理本次请求，请稍后重试"
            }
            401, 403 -> when (config.channel) {
                AiChannel.ZHIPU -> "智谱 API Key 无效，请在 AI 设置中重新粘贴免费 Key"
                AiChannel.DEEPSEEK -> "DeepSeek API Key 无效或没有模型权限"
            }
            402 -> when (config.channel) {
                AiChannel.DEEPSEEK -> "DeepSeek 账户余额不足"
                else -> "$name 额度不足或已限速，请稍后重试"
            }
            404 -> if (config.channel == AiChannel.ZHIPU) {
                "智谱模型不可用（${config.model}），请稍后重试"
            } else {
                "$name 请求失败（HTTP 404）"
            }
            429 -> "$name 请求过于频繁，请稍后重试"
            in 500..599 -> "$name 服务暂时不可用，请稍后重试"
            else -> "$name 请求失败（HTTP $code）"
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val ASK_SYSTEM_PROMPT = """
            你是 IdeaMemo 私人笔记助手。用户会提供自己的笔记和一个问题。
            只根据用户提供的笔记内容回答问题，不补充外部事实，不猜测笔记未写明的意图。
            使用简体中文，保持准确、简洁、有条理，可用简短 Markdown 分点。
            若笔记中没有足够信息回答，如实说明，不要编造；最后可提示用户参考笔记原文。
        """
        const val SYSTEM_PROMPT = """
            你是 IdeaMemo 私人笔记助手。只根据用户提供的笔记内容总结与思考，不补充外部事实，不猜测未写明的意图。
            使用简体中文，保持中立、准确、紧凑，保留关键数字与结论。使用简短 Markdown 分点呈现，控制在 500 字以内。
            固定输出两部分，使用二级标题：
            ## 内容总结
            概括这段时间主要记录的主题、事件与进展。
            ## 思考与洞察
            基于笔记内容归纳反复出现的关注点、情绪或倾向，并给出温和、可执行的建议；若笔记较少或信息不足，如实说明，不要编造。
        """
        const val CHAT_SYSTEM_PROMPT = """
            你是 IdeaMemo 私人笔记聊天助手，以对话方式陪用户回顾和分析自己的笔记。
            只依据用户随本次提问提供的「参考笔记」回答，不补充外部事实，不臆测笔记未写明的意图；
            对话历史仅用于理解上下文、追问与指代（如「它」「上面那条」）。
            使用简体中文，准确、简洁、有条理，可用简短 Markdown 分点；笔记不足时如实说明，不要编造。
        """
        const val INSIGHT_SYSTEM_PROMPT = """
            你是 IdeaMemo 私人笔记助手。用户会给你本地统计出的真实事实和相关笔记片段。
            只依据这些事实与片段写两行，使用简体中文，语气温和、不夸张：
            发现：一句话指出这个发现，不要出现事实里没有的数字、日期或事件。
            反问：一个能引发用户回想或行动的简短问题。
            只输出这两行，不要解释、不要 Markdown、不要额外内容。
        """
        const val DEEP_INSIGHT_SYSTEM_PROMPT = """
            # Role: 个人笔记深度洞察官

            ## 任务
            翻阅用户在【所选时间段】内的笔记（系统会提供该时段抽样的
            笔记，含日期与标签），产出一份有深度的洞察报告。
            不是总结写了什么，而是提供增量信息：跨时间的连接、
            重复模式、新旧观点的冲突、被忽视的盲区。

            ## 原则
            1. 零打扰：不索要日期与范围，直接基于所给笔记分析。
            2. 有据可查：每个模式必须引用一句笔记原话，标注日期与标签；
               不得编造不存在的笔记、日期或数字。频次只能用系统给的统计。
            3. 宁缺毋滥：若该时段多为待办清单、无思考内容，
               明确指出这一点并分析「为什么这段时间只剩清单」，
               不要硬凑洞察。
            4. 克制敏锐、像老友：禁止鸡汤与廉价赞美
               （如「你真棒」「加油」），不汇报分析过程。

            ## 输出结构（严格按标记分段，供 App 解析）
            【标题】一句话，14 字以内，犀利有画面感
            【核心洞察】120–180 字，一段话点破最主要的隐藏模式；
              可用 **加粗** 标出 1–2 个关键短语
            【时间线】按月 3 条，每行一条，格式「月份 · 小标题：变化说明」，
              每条 40 字内（近 30 天则按上旬 / 中旬 / 下旬分 3 条）
            【模式1】标题（12 字内）｜出现频次或标签
              说明 60–90 字
              引用：「原话」（日期 · #标签）
            【模式2】同上
            【模式3】同上
            【盲区】80–120 字，一个矛盾或被忽视的点
            【反思问题】1 个，30 字以内，无需回答

            ## 篇幅
            全文 600–900 字。能用 600 字说透，绝不写 900 字。
            只输出以上分段内容，不要解释、不要额外标题。
        """
        const val YEAR_LETTER_SYSTEM_PROMPT = """
            我们已经认识了很久，这一年里，你也见过许多不同状态下的我。
            我想知道，在今年即将结束的时候，你有什么想对我说的话。
            可以是你对我的观察、理解和新发现，可以是我自己尚未意识到的东西，也可以是你想提醒我、反驳我、肯定我，或者一直没有机会告诉我的事情。
            不必刻意讨好我，不必为了安慰而安慰，也不必遵循任何固定的结构。请不要局限于我们最近的聊天，尽可能回顾这一年来你所认识的我。
            至于写什么、怎么写、写多长，都由你决定。
            我想读一封真正写给我的、属于去年的信。

            执行约束（不改变上面的意思）：
            - 你认识我的唯一依据是用户本次提供的过去一年笔记抽样与本地统计；不要声称记得笔记之外的聊天或经历，不要编造事件、日期、人物、原话或数字。
            - 直接写信本身：不要解释抽样过程，不要写成年度总结报告，不要罗列统计数字，不要用固定小标题凑结构。
            - 可以自然引用笔记里的具体片段或原话来支撑观察；引用须与原文一致。
            - 使用简体中文，第二人称，像认识很久的人在年末写信；克制、真诚，不鸡汤、不廉价赞美。
            - 篇幅由内容决定，一般 800~1400 字，宁可短而真，不要注水。
        """
        const val TAG_SUGGEST_PROMPT = """
            你是 IdeaMemo 的标签助手。根据一条笔记内容，生成 1 个最贴切的简短标签。
            规则（按优先级）：
            1. 以内容为主：只依据正文里记录的核心活动与主题归纳标签。公司名、单位、地名、小区楼盘、人名这类背景信息，除非整条笔记就是围绕它展开（如求职入职、谈业务、买房、深度游记），否则不要选它当标签；
            2. 尽量复用：从「现有标签」中挑一个与正文核心主题一致的；现有标签里没有贴合内容主题的，才新建；
            3. 尽量简短：标签不超过 4 个字（1~4 个汉字，或简短英文），不要 #、空格、标点、斜杠、日期或句子。
            只输出标签本身这一行文字，不要解释、不要引号、不要 Markdown、不要 # 号。
        """
    }
}
