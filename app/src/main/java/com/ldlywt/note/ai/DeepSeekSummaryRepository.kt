package com.ldlywt.note.ai

import com.ldlywt.note.utils.SharedPreferencesUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
    val model: String = "deepseek-v4-flash",
    val messages: List<Message>,
    val thinking: Thinking = Thinking(),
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

/**
 * 基于 DeepSeek Chat Completions API 的笔记摘要服务。
 *
 * - API Key 仅保存在本机 DataStore，不参与任何备份。
 * - 只有用户主动点击「生成总结」时，所选时间段的笔记正文才会被发送。
 * - 会话内按笔记内容签名缓存，避免重复点击重复扣费。
 */
@Singleton
class DeepSeekSummaryRepository @Inject constructor() {

    // model / thinking / max_tokens 都是带默认值的构造参数，
    // 必须 encodeDefaults=true，否则会被整个省略导致 DeepSeek 报 missing field。
    private val requestJson = Json { encodeDefaults = true; ignoreUnknownKeys = true }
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
            val sig = signature(notesText)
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
     */
    suspend fun testConnection(keyOverride: String? = null): String {
        val reply = chat(
            messages = listOf(
                ChatRequest.Message(role = "user", content = "请只回复 OK 两个字母。"),
            ),
            maxTokens = 8,
            keyOverride = keyOverride,
        )
        if (reply.isBlank()) error("DeepSeek 返回了空内容，请稍后重试")
        return "连接成功，API Key 可用"
    }

    private suspend fun chat(
        messages: List<ChatRequest.Message>,
        maxTokens: Int = 1200,
        keyOverride: String? = null,
    ): String = withContext(Dispatchers.IO) {
        val key = keyOverride?.takeIf { it.isNotBlank() }
            ?: SharedPreferencesUtils.deepSeekApiKey.first()
            ?: throw IllegalStateException("请先在设置中配置 DeepSeek API Key")

        val payload = ChatRequest(messages = messages, maxTokens = maxTokens)
        val request = Request.Builder()
            .url("https://api.deepseek.com/chat/completions")
            .header("Authorization", "Bearer $key")
            .header("Content-Type", "application/json")
            .post(requestJson.encodeToString(payload).toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val response = client.newCall(request).execute()
        response.use { resp ->
            val body = resp.body?.string().orEmpty()
            val decoded = runCatching { responseJson.decodeFromString<ChatResponse>(body) }.getOrNull()
            if (!resp.isSuccessful) {
                error(deepSeekErrorMessage(resp.code, decoded?.error?.message))
            }
            val content = decoded?.choices?.firstOrNull()?.message?.content?.trim().orEmpty()
            if (content.isBlank()) error("DeepSeek 没有返回内容，请稍后重试")
            content
        }
    }

    private fun deepSeekErrorMessage(code: Int, detail: String?): String = when (code) {
        400 -> if (detail?.contains("missing field", ignoreCase = true) == true) {
            "DeepSeek 请求格式不兼容，请稍后重试"
        } else {
            "DeepSeek 无法处理本次请求，请稍后重试"
        }
        401, 403 -> "DeepSeek API Key 无效或没有模型权限"
        402 -> "DeepSeek 账户余额不足"
        429 -> "DeepSeek 请求过于频繁，请稍后重试"
        in 500..599 -> "DeepSeek 服务暂时不可用，请稍后重试"
        else -> "DeepSeek 请求失败（HTTP $code）"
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
