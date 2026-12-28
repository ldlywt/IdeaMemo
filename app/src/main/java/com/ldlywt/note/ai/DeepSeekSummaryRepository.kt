package com.ldlywt.note.ai

import com.ldlywt.note.utils.SharedPreferencesUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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
    // Pollinations 固定模型且不接受 thinking 字段，两者为 null 时靠 explicitNulls=false 省略；
    // 智谱 / DeepSeek 必须显式带上 model 与 thinking（关思考省延迟），见 chat() 组装处。
    val model: String? = null,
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
) {
    @Serializable data class Choice(val message: Message)
    @Serializable data class Message(val content: String? = null)
    @Serializable data class ApiError(val message: String? = null)
}

/** Pollinations 体验通道限速：[remainingSeconds] 秒后可再发，[remainingToday] 为今日剩余次数。 */
class AiRateLimitException(
    val remainingSeconds: Long,
    val remainingToday: Int,
    message: String,
) : IllegalStateException(message)

/**
 * AI 笔记服务：三通道共用一套 OpenAI 兼容 Chat Completions 调用，
 * 只换 baseUrl / model / 是否带 Key（类名沿用旧名，避免全仓改名）。
 *
 * - 智谱 GLM-4.7-Flash（主通道，免费 Key）/ Pollinations（免 Key 体验兜底，
 *   45 秒一次、每天 100 次、提示词 1.6 万字符）/ DeepSeek（自备 Key 进阶）。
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

    /** Pollinations 全局串行：同一时刻只允许一条在飞，间隔由限速状态控制。 */
    private val pollinationsMutex = Mutex()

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
        messages = listOf(
            ChatRequest.Message(role = "system", content = INSIGHT_SYSTEM_PROMPT.trimIndent()),
            ChatRequest.Message(
                role = "user",
                content = "本地统计事实：$facts\n\n相关笔记片段：\n$excerpts",
            ),
        ),
        maxTokens = 200,
    )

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
     * Pollinations 免 Key 且测试会白白吃掉 45 秒限速与当日次数，UI 不提供测试。
     */
    suspend fun testConnection(
        keyOverride: String? = null,
        channelOverride: AiChannel? = null,
    ): String {
        val reply = chat(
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
        val model: String?,
        val apiKey: String?,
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
                // 模型名必须带全 glm-4.7-flash，旧名 glm-4-flash 已下线会 404
                model = "glm-4.7-flash",
                apiKey = keyOverride?.takeIf { it.isNotBlank() }
                    ?: SharedPreferencesUtils.zhipuApiKey.first()
                    ?: throw IllegalStateException(
                        "请先在 AI 设置中填入智谱免费 Key，或切换到免注册体验通道",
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
                        "请先在 AI 设置中配置 DeepSeek API Key，或切换到智谱免费 / 免注册体验通道",
                    ),
                displayName = "DeepSeek",
            )
            AiChannel.POLLINATIONS -> ChannelConfig(
                channel = channel,
                url = "https://text.pollinations.ai/openai",
                // 固定模型由服务端决定；不带 model / thinking，更不能带 Authorization 头
                // （带了反而触发 402 计费拦截），也绝不用 GET 把笔记拼进 URL。
                model = null,
                apiKey = null,
                displayName = "免注册体验通道",
            )
        }
    }

    private suspend fun chat(
        messages: List<ChatRequest.Message>,
        maxTokens: Int = 1200,
        keyOverride: String? = null,
        channelOverride: AiChannel? = null,
    ): String {
        // 薪火门控兜底：入口层已做跳转，这里再挡一道，保证任何路径都不会
        // 在未开启薪火时把笔记发给 AI 服务商。
        if (!SharedPreferencesUtils.proActivated.first()) {
            throw IllegalStateException("AI 功能在薪火计划内，开启薪火计划后即可使用")
        }
        val config = resolveChannel(keyOverride, channelOverride)
        return if (config.channel == AiChannel.POLLINATIONS) {
            // 体验通道串行 + 限速检查在锁内做，避免并发请求一起冲过间隔检查
            pollinationsMutex.withLock {
                checkPollinationsLimit()
                executeChat(config, fitPollinationsPrompt(messages), minOf(maxTokens, POLLINATIONS_MAX_TOKENS))
            }
        } else {
            withContext(Dispatchers.IO) { executeChat(config, messages, maxTokens) }
        }
    }

    /** 体验通道发送前限速检查：当日 100 次用完或距上次不足 45 秒时抛带倒计时的异常。 */
    private suspend fun checkPollinationsLimit() {
        val usedToday = SharedPreferencesUtils.pollinationsUsedToday.first()
        val remainingToday = (POLLINATIONS_DAILY_LIMIT - usedToday).coerceAtLeast(0)
        val now = System.currentTimeMillis()
        if (remainingToday <= 0) {
            val secondsToUtcMidnight =
                ((now / DAY_MS + 1) * DAY_MS - now) / 1000
            throw AiRateLimitException(
                remainingSeconds = secondsToUtcMidnight,
                remainingToday = 0,
                message = "免注册体验通道今日 100 次已用完（UTC 0 点重置）。" +
                    "填智谱免费 Key 即可不限量使用。",
            )
        }
        val nextAllowedAt = SharedPreferencesUtils.pollinationsNextAllowedAt.first()
        if (nextAllowedAt > now) {
            val remainingSeconds = ((nextAllowedAt - now) + 999) / 1000
            throw AiRateLimitException(
                remainingSeconds = remainingSeconds,
                remainingToday = remainingToday,
                message = "体验通道限速中，约 $remainingSeconds 秒后可再问" +
                    "（今日剩余 $remainingToday/100 次）。换智谱免费 Key 不用等。",
            )
        }
        // 先占位记下下次可发时间，请求失败也不立刻重试冲限速
        SharedPreferencesUtils.recordPollinationsNextAllowedAt(now + POLLINATIONS_INTERVAL_MS)
    }

    /**
     * 体验通道提示词上限 1.6 万字符：超长时截断最长的 user 消息中段，
     * 保留开头（笔记）与结尾（用户问题在末尾，不能截掉）。
     */
    private fun fitPollinationsPrompt(
        messages: List<ChatRequest.Message>,
    ): List<ChatRequest.Message> {
        val total = messages.sumOf { it.content.length }
        if (total <= POLLINATIONS_MAX_PROMPT_CHARS) return messages
        val overflow = total - POLLINATIONS_MAX_PROMPT_CHARS
        val targetIndex = messages.indices
            .filter { messages[it].role == "user" }
            .maxByOrNull { messages[it].content.length }
            ?: return messages
        return messages.mapIndexed { index, message ->
            if (index != targetIndex) {
                message
            } else {
                // 预留截断标记本身的长度，保证拼完仍不超 1.6 万字符
                val keep = (message.content.length - overflow - 64).coerceAtLeast(0)
                val tailKeep = minOf(600, keep / 4)
                val headKeep = keep - tailKeep
                message.copy(
                    content = message.content.take(headKeep) +
                        "\n……（体验通道长度有限，中间笔记已省略；换智谱免费 Key 可看全）……\n" +
                        message.content.takeLast(tailKeep),
                )
            }
        }
    }

    /** 真正发一次 Chat Completions 请求（阻塞 IO，调用方保证线程/串行语义）。 */
    private suspend fun executeChat(
        config: ChannelConfig,
        messages: List<ChatRequest.Message>,
        maxTokens: Int,
    ): String = withContext(Dispatchers.IO) {
        val payload = ChatRequest(
            model = config.model,
            messages = messages,
            // 智谱 / DeepSeek 关思考模式省延迟（标签、总结、对话口径一致）；
            // Pollinations 不带此字段。
            thinking = if (config.channel == AiChannel.POLLINATIONS) null
            else ChatRequest.Thinking(type = "disabled"),
            maxTokens = maxTokens,
        )
        val requestBuilder = Request.Builder()
            .url(config.url)
            .header("Content-Type", "application/json")
            .post(requestJson.encodeToString(payload).toRequestBody(JSON_MEDIA_TYPE))
        if (config.apiKey != null) {
            requestBuilder.header("Authorization", "Bearer ${config.apiKey}")
        }

        val response = client.newCall(requestBuilder.build()).execute()
        response.use { resp ->
            val body = resp.body?.string().orEmpty()
            val decoded = runCatching { responseJson.decodeFromString<ChatResponse>(body) }.getOrNull()
            if (!resp.isSuccessful) {
                if (config.channel == AiChannel.POLLINATIONS && resp.code == 402) {
                    // 402 = 限速：读 Retry-After（秒）刷新倒计时，缺失按 45 秒
                    val retryAfterSeconds = resp.header("Retry-After")?.toLongOrNull()
                        ?.coerceIn(1, 3600) ?: (POLLINATIONS_INTERVAL_MS / 1000)
                    SharedPreferencesUtils.recordPollinationsNextAllowedAt(
                        System.currentTimeMillis() + retryAfterSeconds * 1000,
                    )
                    val usedToday = SharedPreferencesUtils.pollinationsUsedToday.first()
                    val remainingToday = (POLLINATIONS_DAILY_LIMIT - usedToday).coerceAtLeast(0)
                    throw AiRateLimitException(
                        remainingSeconds = retryAfterSeconds,
                        remainingToday = remainingToday,
                        message = "体验通道限速中，约 $retryAfterSeconds 秒后可再问" +
                            "（今日剩余 $remainingToday/100 次）。换智谱免费 Key 不用等。",
                    )
                }
                error(channelErrorMessage(config, resp.code, decoded?.error?.message))
            }
            val content = decoded?.choices?.firstOrNull()?.message?.content?.trim().orEmpty()
            if (content.isBlank()) error("${config.displayName}没有返回内容，请稍后重试")
            if (config.channel == AiChannel.POLLINATIONS) {
                SharedPreferencesUtils.recordPollinationsSuccess()
            }
            content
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
                AiChannel.POLLINATIONS -> "免注册体验通道暂时不可用，请稍后重试或换智谱免费 Key"
            }
            402 -> when (config.channel) {
                AiChannel.DEEPSEEK -> "DeepSeek 账户余额不足"
                else -> "$name 额度不足或已限速，请稍后重试"
            }
            404 -> if (config.channel == AiChannel.ZHIPU) {
                "智谱模型不可用（glm-4.7-flash），请稍后重试"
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
        // Pollinations Classic 免费规则（2026-12-28 核查官方文档，政策以官方为准）
        const val POLLINATIONS_INTERVAL_MS = 45_000L
        const val POLLINATIONS_DAILY_LIMIT = 100
        const val POLLINATIONS_MAX_PROMPT_CHARS = 16_000
        const val POLLINATIONS_MAX_TOKENS = 1_500
        const val DAY_MS = 86_400_000L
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
