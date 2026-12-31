package com.ldlywt.note.ai.skill

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.ldlywt.note.App
import com.ldlywt.note.ai.DeepSeekSummaryRepository
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.utils.SharedPreferencesUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Skill 运行服务：统一走 [DeepSeekSummaryRepository] 所选通道（不静默切换），
 * JSON/引用校验失败自动重试一次；无 Key/无网时按各 Skill 规格本地兜底或明示。
 */
object AiSkillService {

    private val repo by lazy { DeepSeekSummaryRepository() }
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun proActivated(): Boolean = SharedPreferencesUtils.proActivated.first()
    suspend fun channelReady(): Boolean = SharedPreferencesUtils.aiChannelReadyNow()

    /** 通用文本 Skill 调用：护栏 + 指令，校验器不过则带错误重试一次。 */
    suspend fun runText(
        skill: AiSkillId,
        instruction: String,
        contextText: String,
        validate: (String) -> Boolean = { it.isNotBlank() },
    ): String {
        val spec = SkillRegistry.spec(skill)
        val memory = AiSkillStore.relevantMemory(instruction + contextText.take(200))
        val memoryText = if (memory.isEmpty()) "" else
            "\n\n【记忆档案（用户已确认，可参考）】\n" + memory.joinToString("\n") { "- ${it.text}" }
        var lastError: Exception? = null
        repeat(2) { attempt ->
            try {
                val reply = repo.generateFeatureText(
                    systemPrompt = SKILL_GUARDRAIL + "\n" + instruction,
                    userText = contextText + memoryText +
                        if (attempt > 0) "\n\n（上次输出格式不合格，请严格按要求重新输出。）" else "",
                    maxTokens = spec.maxTokens,
                )
                if (validate(reply)) {
                    AiSkillStore.recordUsage(skill)
                    return reply
                }
                lastError = IllegalStateException("AI 输出格式不合格")
            } catch (e: Exception) {
                lastError = e
                // 通道/门控类错误重试无意义，直接抛给 UI 明示
                val msg = e.message.orEmpty()
                if ("薪火" in msg || "Key" in msg || "不支持" in msg) throw e
            }
        }
        throw lastError ?: IllegalStateException("AI 生成失败，请重试")
    }

    /** 从模型回复中提取 JSON 对象（容忍代码围栏与前后说明）。 */
    fun extractJson(raw: String): JsonObject? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { json.parseToJsonElement(raw.substring(start, end + 1)).jsonObject }
            .getOrNull()
    }

    fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

    fun JsonObject.strList(key: String): List<String> =
        (this[key] as? JsonArray)?.mapNotNull {
            it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotBlank() }
        } ?: emptyList()

    fun JsonObject.longList(key: String): List<Long> =
        (this[key] as? JsonArray)?.mapNotNull { it.jsonPrimitive.longOrNull } ?: emptyList()

    /** 引用校验：只保留真实存在于召回集的 id，编造引用直接剔除。 */
    fun validCitations(ids: List<Long>, allowed: Set<Long>): List<Long> =
        ids.filter { it in allowed }.distinct()

    fun notesContext(notes: List<NoteShowBean>, maxCharsPerNote: Int = 600): String =
        notes.joinToString("\n\n") { bean ->
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(bean.note.createTime)
            val tags = bean.tagList.map { displaySkillTag(it.tag) }
                .filter { it.isNotBlank() }.distinct().joinToString(" ")
            "[id=${bean.note.noteId} · $date${if (tags.isBlank()) "" else " · $tags"}]\n" +
                bean.note.content.take(maxCharsPerNote)
        }

    // ---------- 01 速记分诊 ----------

    /**
     * 分诊建议：有 Key 走模型（只发当前卡 + 标签名），无 Key/失败走本地规则。
     * 疑似重复由本地相似检索给出合并候选，不发其他卡片正文。
     */
    suspend fun triage(
        bean: NoteShowBean,
        allNotes: List<NoteShowBean>,
        existingTags: List<String>,
    ): TriageSuggestion {
        val duplicate = LocalRetrieval.similarTo(bean, allNotes, limit = 1)
            .firstOrNull { it.score >= 14.0 }?.bean?.note?.noteId
        if (!channelReady()) {
            return localTriage(bean.note.content, existingTags).copy(mergeCandidateId = duplicate)
        }
        val today = SimpleDateFormat("yyyy-MM-dd EEEE", Locale.getDefault())
            .format(System.currentTimeMillis())
        val instruction = """
            你是速记分诊助手。判断这条速记的类型并抽取结构，只输出 JSON，不要解释：
            {"type":"idea|todo|diary|quote|question","tags":["标签"],"due_at":"yyyy-MM-dd HH:mm 或 null","confidence":0.0}
            规则：五类分类；tags 最多 3 个、优先复用已有标签、禁止自造近义标签、标签不带 #；
            due_at 只抽明确表达的日期时间，模糊时间填 null 并给低 confidence；不确定就给低 confidence，不许硬猜。
            今天是 $today。
        """.trimIndent()
        val context = "已有标签：${existingTags.take(120).joinToString("、").ifBlank { "（暂无）" }}\n\n速记内容：\n${bean.note.content.take(800)}"
        return try {
            val reply = runText(AiSkillId.CAPTURE_TRIAGE, instruction, context) { extractJson(it) != null }
            val obj = extractJson(reply) ?: error("格式不合格")
            val type = when (obj.str("type").lowercase()) {
                "todo" -> TriageType.TODO
                "diary" -> TriageType.DIARY
                "quote" -> TriageType.QUOTE
                "question" -> TriageType.QUESTION
                else -> TriageType.IDEA
            }
            val tags = obj.strList("tags").map { normalizeTagBase(it) }
                .filter { it.isNotBlank() && it.length <= 12 }.distinct().take(3)
            val dueText = obj.str("due_at")
            val dueAt = parseDue(dueText)
            val confidence = (obj["confidence"]?.jsonPrimitive?.doubleOrNull ?: 0.5)
                .toFloat().coerceIn(0f, 1f)
            TriageSuggestion(type, tags, dueAt, duplicate, confidence, fromLocalRules = false)
        } catch (e: Exception) {
            // 失败静默降级本地规则，不阻塞记录（薪火/Key 类已在上层门控）
            localTriage(bean.note.content, existingTags).copy(mergeCandidateId = duplicate)
        }
    }

    fun parseDue(text: String): Long? {
        if (text.isBlank() || text.equals("null", true)) return null
        val patterns = listOf("yyyy-MM-dd HH:mm", "yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd")
        for (pattern in patterns) {
            runCatching {
                SimpleDateFormat(pattern, Locale.getDefault()).apply { isLenient = false }
                    .parse(text.trim())?.time
            }.getOrNull()?.let { return it }
        }
        return null
    }

    /** 本地规则分诊兜底：关键词定类型、日期正则抽明确时间、已有标签命中复用。 */
    fun localTriage(content: String, existingTags: List<String>): TriageSuggestion {
        val text = content.trim()
        val type = when {
            text.endsWith("?") || text.endsWith("？") ||
                listOf("为什么", "怎么", "如何", "是否", "能不能").any { it in text } ->
                TriageType.QUESTION
            listOf("记得", "别忘了", "要交", "提交", "买", "提醒", "截止", "deadline", "待办", "处理", "回复", "预约")
                .any { it in text } -> TriageType.TODO
            (text.startsWith("「") || text.startsWith("\"") || text.startsWith("“")) &&
                ("——" in text || "—" in text) -> TriageType.QUOTE
            listOf("今天", "昨天", "昨晚", "今早", "感觉", "心情", "去了", "吃了", "看见")
                .any { it in text } -> TriageType.DIARY
            else -> TriageType.IDEA
        }
        val tags = existingTags.map { normalizeTagBase(it) }
            .filter { it.length >= 2 && it in text }.distinct().take(3)
        return TriageSuggestion(
            type = type,
            tags = tags,
            dueAt = localDue(text),
            mergeCandidateId = null,
            confidence = if (type == TriageType.IDEA) 0.45f else 0.65f,
            fromLocalRules = true,
        )
    }

    private fun localDue(text: String): Long? {
        val cal = Calendar.getInstance()
        var dayOffset: Int? = when {
            "后天" in text -> 2
            "明天" in text || "明日" in text -> 1
            "今天" in text || "今晚" in text -> 0
            else -> null
        }
        if (dayOffset == null) {
            val weekMatch = Regex("(下)?周([一二三四五六日天])").find(text)
            if (weekMatch != null) {
                val target = when (weekMatch.groupValues[2]) {
                    "一" -> Calendar.MONDAY; "二" -> Calendar.TUESDAY
                    "三" -> Calendar.WEDNESDAY; "四" -> Calendar.THURSDAY
                    "五" -> Calendar.FRIDAY; "六" -> Calendar.SATURDAY
                    else -> Calendar.SUNDAY
                }
                var diff = (target - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                if (diff == 0 || weekMatch.groupValues[1].isNotBlank()) diff += 7
                dayOffset = diff
            }
        }
        if (dayOffset == null) return null
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        val timeMatch = Regex("(\\d{1,2})[:：](\\d{2})").find(text)
        val hourMatch = Regex("(上午|下午|晚上|中午)?\\s*(\\d{1,2})\\s*点").find(text)
        when {
            timeMatch != null -> {
                cal.set(Calendar.HOUR_OF_DAY, timeMatch.groupValues[1].toInt().coerceIn(0, 23))
                cal.set(Calendar.MINUTE, timeMatch.groupValues[2].toInt().coerceIn(0, 59))
            }
            hourMatch != null -> {
                var hour = hourMatch.groupValues[2].toInt()
                if (hourMatch.groupValues[1] in listOf("下午", "晚上") && hour < 12) hour += 12
                if (hourMatch.groupValues[1] == "中午" && hour < 12) hour = 12
                cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                cal.set(Calendar.MINUTE, 0)
            }
            else -> {
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
            }
        }
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    // ---------- 03 截图识卡 ----------

    /**
     * 识卡：读取图片（文件路径或 content://），压缩后发智谱视觉模型。
     * DeepSeek 通道由仓储层明确报错；无本地 OCR 引擎时不假装兜底。
     */
    suspend fun recognizeImageCard(path: String, existingTags: List<String>): ImageCardResult {
        val base64 = withContext(Dispatchers.IO) { encodeImage(path) }
            ?: error("无法读取这张图片，请确认原图还在本机")
        val prompt = """
            识别这张截图/照片，只输出 JSON，不要解释：
            {"ocr_text":"图中全部文字，逐行保留，识别不准的字标 [?]，不许脑补","summary":"一句话摘要","todos":["图中的待办事项"],"links":["链接"],"amounts":["金额"],"dates":["日期时间"],"tags":["标签"]}
            tags 最多 3 个、优先复用已有标签：${existingTags.take(80).joinToString("、")}，标签不带 #。
            没有的字段给空数组；图中没有文字时 ocr_text 给空字符串。
        """.trimIndent()
        var lastError: Exception? = null
        repeat(2) {
            try {
                val reply = repo.recognizeImage(base64, prompt)
                val obj = extractJson(reply)
                if (obj != null) {
                    AiSkillStore.recordUsage(AiSkillId.IMAGE_TO_CARD)
                    return ImageCardResult(
                        ocrText = obj.str("ocr_text"),
                        summary = obj.str("summary"),
                        todos = obj.strList("todos").take(10),
                        links = obj.strList("links").take(10),
                        amounts = obj.strList("amounts").take(10),
                        dates = obj.strList("dates").take(10),
                        tags = obj.strList("tags").map { normalizeTagBase(it) }
                            .filter { it.isNotBlank() }.distinct().take(3),
                    )
                }
                lastError = IllegalStateException("识别结果格式不合格，请重试")
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                if ("薪火" in msg || "Key" in msg || "不支持" in msg) throw e
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("识别失败，请重试")
    }

    private fun encodeImage(path: String): String? {
        val bytes: ByteArray = when {
            path.startsWith("content://") -> {
                App.instance.contentResolver.openInputStream(Uri.parse(path))
                    ?.use { it.readBytes() } ?: return null
            }
            else -> {
                val file = File(path.removePrefix("file://"))
                if (!file.exists()) return null
                file.readBytes()
            }
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val maxSide = 1600
        val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1))
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
    // ---------- 04 语义找一找 ----------

    data class AnswerSegment(val text: String, val citationIds: List<Long>)
    data class SemanticAnswer(
        val segments: List<AnswerSegment>,
        val notFound: Boolean,
        val closestIds: List<Long>,
    )

    /**
     * 带引用回答：只许用召回卡内容，每段至少一个引用；
     * 引用 id 校验剔除编造，全部无效则降级为没找到 + 最接近 3 张。
     */
    suspend fun semanticAnswer(question: String, recalled: List<NoteShowBean>): SemanticAnswer {
        val allowed = recalled.map { it.note.noteId }.toSet()
        val instruction = """
            你是「找一找」助手。只许用下面提供的笔记卡片回答问题，禁止用通用知识补位。
            只输出 JSON：{"segments":[{"text":"一段结论","citation_ids":[卡片id]}],"not_found":false}
            每段结论至少挂一个真实存在的 citation id；笔记不足以回答时 not_found=true 且 segments 为空。
        """.trimIndent()
        val context = "问题：$question\n\n召回的笔记卡片：\n" + notesContext(recalled)
        val reply = runText(AiSkillId.SEMANTIC_RECALL, instruction, context) { extractJson(it) != null }
        val obj = extractJson(reply) ?: error("回答格式不合格，请重试")
        val segments = (obj["segments"] as? JsonArray)?.mapNotNull { item ->
            val seg = item as? JsonObject ?: return@mapNotNull null
            val text = seg.str("text")
            val citations = validCitations(seg.longList("citation_ids"), allowed)
            if (text.isBlank() || citations.isEmpty()) null else AnswerSegment(text, citations)
        } ?: emptyList()
        val notFound = segments.isEmpty() ||
            obj["not_found"]?.jsonPrimitive?.contentOrNull == "true"
        return SemanticAnswer(
            segments = if (notFound) emptyList() else segments,
            notFound = notFound,
            closestIds = recalled.take(3).map { it.note.noteId },
        )
    }

    /**
     * 可选向量重排：用户单独开启后才调用智谱 Embedding-3，
     * 只重排本地召回候选，向量按内容签名缓存存本机。失败抛错由 UI 明示并保留本地顺序。
     */
    suspend fun vectorRerank(
        question: String,
        candidates: List<NoteShowBean>,
    ): List<NoteShowBean> {
        if (candidates.size <= 1) return candidates
        val cache = AiSkillStore.embeddingCache()
        fun sig(text: String): String =
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
        val texts = listOf(question) + candidates.map {
            LocalRetrieval.noteText(it).take(1200)
        }
        val sigs = texts.map { sig(it) }
        val missing = sigs.indices.filter { sigs[it] !in cache }
        val vectors = cache.toMutableMap()
        if (missing.isNotEmpty()) {
            val embedded = repo.embedTexts(missing.map { texts[it] })
            missing.forEachIndexed { i, index ->
                val vector = embedded.getOrNull(i).orEmpty()
                if (vector.isNotEmpty()) {
                    vectors[sigs[index]] = vector
                    AiSkillStore.saveEmbedding(sigs[index], vector)
                }
            }
        }
        val queryVector = vectors[sigs[0]] ?: return candidates
        return candidates.sortedByDescending { bean ->
            val text = LocalRetrieval.noteText(bean).take(1200)
            vectors[sig(text)]?.let { LocalRetrieval.cosine(queryVector, it) } ?: -1.0
        }
    }

    // ---------- 05 相关笔记 ----------

    data class RelatedLabel(val relation: String, val reason: String)

    /** 本地关系推断兜底：同标签/时间先后/否定词/高相似。 */
    fun localRelatedLabel(
        target: NoteShowBean,
        candidate: NoteShowBean,
        sharedTags: List<String>,
        score: Double,
    ): RelatedLabel {
        val targetText = target.note.content
        val candidateText = candidate.note.content
        val negation = listOf("不", "没", "别", "反对", "取消", "放弃", "相反")
        val contrast = negation.any { it in targetText } != negation.any { it in candidateText } &&
            sharedTags.isNotEmpty()
        return when {
            contrast -> RelatedLabel("opposite", "")
            score >= 26.0 -> RelatedLabel("same_thing", "")
            candidate.note.createTime > target.note.createTime && sharedTags.isNotEmpty() ->
                RelatedLabel("follow_up", "")
            else -> RelatedLabel("same_topic", "")
        }
    }

    /**
     * AI 关系标注（有 Key 时）：候选片段发送预览即详情页可见列表；
     * 结果缓存 7 天，同一卡不重复计费。失败回退本地推断。
     */
    suspend fun relatedLabels(
        target: NoteShowBean,
        candidates: List<LocalRetrieval.Scored>,
    ): Map<Long, RelatedLabel> {
        val local = candidates.associate { scored ->
            scored.bean.note.noteId to localRelatedLabel(
                target, scored.bean, scored.sharedTags, scored.score,
            )
        }
        if (!channelReady() || candidates.isEmpty()) return local
        val cache = AiSkillStore.relatedLabelCache()
        val now = System.currentTimeMillis()
        val result = local.toMutableMap()
        val uncached = candidates.filter { scored ->
            val key = relatedCacheKey(target, scored.bean)
            val cached = cache[key]?.split("|")
            val at = cached?.getOrNull(2)?.toLongOrNull() ?: 0L
            if (cached != null && cached.size >= 3 && now - at < 7 * 86_400_000L) {
                result[scored.bean.note.noteId] = RelatedLabel(cached[0], cached[1])
                false
            } else {
                true
            }
        }
        if (uncached.isEmpty()) return result
        val instruction = """
            给每张候选卡标注与目标卡的关系，只输出 JSON：
            {"related":[{"card_id":123,"relation":"same_topic|follow_up|opposite|same_thing","reason":"一句话理由"}]}
            宁缺毋滥：相关性不足的卡不要出现在结果里，不许凑数。
        """.trimIndent()
        val context = "目标卡：\n" + notesContext(listOf(target)) +
            "\n\n候选卡：\n" + notesContext(uncached.map { it.bean }, maxCharsPerNote = 300)
        return try {
            val reply = runText(AiSkillId.RELATED_NOTES, instruction, context) {
                extractJson(it) != null
            }
            val obj = extractJson(reply) ?: return local
            val allowed = uncached.map { it.bean.note.noteId }.toSet()
            (obj["related"] as? JsonArray)?.forEach { item ->
                val entry = item as? JsonObject ?: return@forEach
                val id = entry["card_id"]?.jsonPrimitive?.longOrNull ?: return@forEach
                if (id !in allowed) return@forEach
                val relation = entry.str("relation").takeIf {
                    it in listOf("same_topic", "follow_up", "opposite", "same_thing")
                } ?: "same_topic"
                val reason = entry.str("reason").take(80)
                result[id] = RelatedLabel(relation, reason)
                val candidate = uncached.first { it.bean.note.noteId == id }.bean
                AiSkillStore.saveRelatedLabel(
                    relatedCacheKey(target, candidate),
                    "$relation|${reason.replace("|", " ")}|$now",
                )
            }
            result
        } catch (e: Exception) {
            local
        }
    }

    private fun relatedCacheKey(target: NoteShowBean, candidate: NoteShowBean): String =
        "${target.note.noteId}:${candidate.note.noteId}:" +
            "${target.note.updateTime}:${candidate.note.updateTime}"

    // ---------- 07 每日回声 ----------

    data class EchoPick(val bean: NoteShowBean, val reason: String, val question: String)

    /**
     * 本地排期选 3 张：那年今日 / 间隔复习 / 近 14 天主题相关；
     * 7 天内呈现过的不重复；「少推这类」标签权重影响排序。每张标注入选原因。
     */
    fun echoPicks(notes: List<NoteShowBean>): List<EchoPick> {
        val state = AiSkillStore.echoState()
        val today = java.time.LocalDate.now()
        val recentShown = state.shownByDate.entries
            .filter { (date, _) ->
                runCatching { java.time.LocalDate.parse(date) }.getOrNull()
                    ?.let { java.time.temporal.ChronoUnit.DAYS.between(it, today) in 1..7 }
                    ?: false
            }
            .flatMap { it.value }.toSet()
        val pool = notes.filter {
            !it.note.isDeleted && it.note.content.isNotBlank() &&
                it.note.noteId !in recentShown && it.note.parentNoteId == null
        }
        if (pool.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        fun weight(bean: NoteShowBean): Int = bean.tagList.sumOf {
            state.tagWeights[normalizeTagBase(it.tag)] ?: 0
        }
        val picks = mutableListOf<Pair<NoteShowBean, String>>()
        fun add(bean: NoteShowBean?, reason: String) {
            if (bean != null && picks.none { it.first.note.noteId == bean.note.noteId }) {
                picks.add(bean to reason)
            }
        }
        // 那年今日：同月同日、至少 30 天前
        add(
            pool.filter { bean ->
                val date = java.time.Instant.ofEpochMilli(bean.note.createTime)
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                date.month == today.month && date.dayOfMonth == today.dayOfMonth &&
                    java.time.temporal.ChronoUnit.DAYS.between(date, today) >= 30
            }.maxByOrNull { it.note.createTime + weight(it) * 86_400_000L },
            "on_this_day",
        )
        // 近主题：近 14 天高频标签，7–180 天前的同标签卡
        val recentTags = notes.filter { now - it.note.createTime <= 14L * 86_400_000 }
            .flatMap { it.tagList }.map { normalizeTagBase(it.tag) }
            .filter { it.isNotBlank() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(3).map { it.key }.toSet()
        add(
            pool.filter { bean ->
                val age = now - bean.note.createTime
                age in 7L * 86_400_000..180L * 86_400_000 &&
                    bean.tagList.any { normalizeTagBase(it.tag) in recentTags }
            }.maxByOrNull { it.note.createTime + weight(it) * 86_400_000L },
            "recent_theme",
        )
        // 间隔复习：30 天以上，收藏/长文优先
        add(
            pool.filter { now - it.note.createTime >= 30L * 86_400_000 }
                .maxByOrNull { bean ->
                    (if (bean.note.isCollected) 10_000 else 0) +
                        bean.note.content.length.coerceAtMost(2000) + weight(bean) * 500
                },
            "review",
        )
        // 不足 3 张用最老的未呈现卡补齐（仍标注复习）
        pool.sortedBy { it.note.createTime }.forEach { bean ->
            if (picks.size < 3) add(bean, "review")
        }
        return picks.take(3).map { (bean, reason) ->
            EchoPick(bean, reason, "")
        }
    }

    /** 一卡一问：有 Key 走模型扣原话，无 Key/失败用本地模板（UI 传模板文案）。 */
    suspend fun echoQuestions(
        picks: List<EchoPick>,
        templateQuestions: List<String>,
    ): List<EchoPick> {
        if (picks.isEmpty()) return picks
        val fallback = picks.mapIndexed { index, pick ->
            pick.copy(question = templateQuestions.getOrElse(index) { templateQuestions.firstOrNull().orEmpty() })
        }
        if (!channelReady()) return fallback
        val instruction = """
            为每张旧卡提一个问题，只输出 JSON：{"picks":[{"card_id":123,"question":"问题"}]}
            问题必须扣住卡片原话与时间差，一张卡一个问题；禁止鸡汤与泛泛而谈，不追问。
        """.trimIndent()
        return try {
            val reply = runText(
                AiSkillId.DAILY_ECHO, instruction,
                "旧卡：\n" + notesContext(picks.map { it.bean }, maxCharsPerNote = 400),
            ) { extractJson(it) != null }
            val obj = extractJson(reply) ?: return fallback
            val byId = (obj["picks"] as? JsonArray)?.mapNotNull { item ->
                val entry = item as? JsonObject ?: return@mapNotNull null
                val id = entry["card_id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                id to entry.str("question")
            }?.toMap().orEmpty()
            fallback.map { pick ->
                val question = byId[pick.bean.note.noteId]
                if (question.isNullOrBlank()) pick else pick.copy(question = question)
            }
        } catch (e: Exception) {
            fallback
        }
    }

    // ---------- 08 Skill 工坊 ----------

    /** 内置 6 个模板（决策复盘/周报/读书卡/会议纪要/分享文案/待办清单）。 */
    fun builtInSkills(): List<CustomSkill> = listOf(
        CustomSkill(
            id = "builtin-decision", name = "决策复盘", scope = "tag", scopeTag = "决策",
            instruction = "复盘这些决策记录：当时依据、结果、偏差与下次可复用的判断标准。引用原卡 id。",
            output = "new_card", builtIn = true,
        ),
        CustomSkill(
            id = "builtin-weekly", name = "本周小结", scope = "week",
            instruction = "把本周记录整理成小结：完成的事、推进中的事、情绪与精力观察、下周最重要的一件事。",
            output = "new_card", builtIn = true,
        ),
        CustomSkill(
            id = "builtin-reading", name = "读书卡提炼", scope = "month",
            instruction = "提炼读书笔记中的金句与观点，每条保留出处卡 id，并留出「我的批注」空位。",
            output = "new_card", builtIn = true,
        ),
        CustomSkill(
            id = "builtin-meeting", name = "会议纪要", scope = "week",
            instruction = "整理成会议纪要：结论、待办（负责人/时间若有）、未决问题。没有的信息不要编造。",
            output = "checklist", builtIn = true,
        ),
        CustomSkill(
            id = "builtin-share", name = "分享文案", scope = "week",
            instruction = "基于这些记录写一段可直接发布的分享文案，口语化、克制，不夸大，不编造数据。",
            output = "share_text", builtIn = true,
        ),
        CustomSkill(
            id = "builtin-todo", name = "待办清单", scope = "month",
            instruction = "抽取所有未完成待办，去重合并，按紧急程度排序，输出 Markdown 清单并标注来源卡 id。",
            output = "checklist", builtIn = true,
        ),
    )

    fun allSkills(): List<CustomSkill> = AiSkillStore.customSkills() + builtInSkills()

    fun skillById(id: String): CustomSkill? = allSkills().firstOrNull { it.id == id }

    /** 按 Skill 声明范围选卡（上限 60 张，超出取最近）。 */
    fun skillScopeNotes(skill: CustomSkill, notes: List<NoteShowBean>): List<NoteShowBean> {
        val now = System.currentTimeMillis()
        val filtered = when (skill.scope) {
            "week" -> notes.filter { now - it.note.createTime <= 7L * 86_400_000 }
            "month" -> notes.filter { now - it.note.createTime <= 30L * 86_400_000 }
            "tag" -> notes.filter { bean ->
                bean.tagList.any {
                    normalizeTagBase(it.tag) == normalizeTagBase(skill.scopeTag)
                }
            }
            else -> notes
        }
        return filtered.filter { it.note.content.isNotBlank() }
            .sortedByDescending { it.note.createTime }.take(60)
    }

    /**
     * 运行自定义 Skill：用户指令 + 平台护栏拼接，护栏不可覆盖；
     * 只读范围，结果先预览后落卡（UI 负责确认）。
     */
    suspend fun runCustomSkill(
        skill: CustomSkill,
        scopeNotes: List<NoteShowBean>,
    ): String {
        val outputHint = when (skill.output) {
            "checklist" -> "输出 Markdown 清单（- [ ] 开头）。"
            "share_text" -> "输出可直接发布的文案正文，不要解释。"
            else -> "输出一篇可存为笔记的正文，可用简短 Markdown 分点。"
        }
        val instruction = "用户 Skill「${skill.name}」指令：${skill.instruction}\n$outputHint" +
            "\n引用笔记时标注 [id]；只依据提供的笔记，不编造。"
        return runText(
            AiSkillId.SKILL_STUDIO, instruction,
            "范围内的笔记：\n" + notesContext(scopeNotes, maxCharsPerNote = 500),
        )
    }

    /** 导出为 JSON（分享给他人导入复现）。 */
    fun exportSkill(skill: CustomSkill): String =
        Json { prettyPrint = true; encodeDefaults = true }
            .encodeToString(CustomSkill.serializer(), skill.copy(builtIn = false))

    /**
     * 导入校验：字段白名单（范围/输出枚举）、长度上限、强制非内置新 id；
     * 越权声明（未知范围/输出）直接拒绝并说明。
     */
    fun parseImportedSkill(raw: String): CustomSkill {
        val obj = extractJson(raw) ?: error("不是合法的 JSON")
        val name = obj.str("name")
        val instruction = obj.str("instruction")
        val scope = obj.str("scope").ifBlank { "week" }
        val output = obj.str("output").ifBlank { "new_card" }
        require(name.isNotBlank() && name.length <= 40) { "名称为空或过长" }
        require(instruction.isNotBlank() && instruction.length <= 2000) { "指令为空或过长" }
        require(scope in listOf("all", "week", "month", "tag")) { "范围声明不合法：$scope" }
        require(output in listOf("new_card", "checklist", "share_text")) { "输出声明不合法：$output" }
        return CustomSkill(
            id = "custom-" + System.currentTimeMillis(),
            name = name,
            instruction = instruction,
            scope = scope,
            scopeTag = normalizeTagBase(obj.str("scopeTag")).take(20),
            output = output,
            builtIn = false,
        )
    }

    // ---------- 09 主题脉络 · 成文 ----------

    data class ThemeThread(
        val key: String,
        val name: String,
        val cards: List<NoteShowBean>,
    )

    /**
     * 本地聚类：同标签 ≥3 张成一条线；用户合并/改名/移出调整存本机并生效。
     * 聚类纯本地，不把全库发上云；叙事生成只发所选脉络的抽样片段。
     */
    fun themeThreads(notes: List<NoteShowBean>): List<ThemeThread> {
        val merges = AiSkillStore.threadMerges()
        val renames = AiSkillStore.threadRenames()
        val excluded = AiSkillStore.threadExcluded()
        val byTag = mutableMapOf<String, MutableList<NoteShowBean>>()
        notes.filter { !it.note.isDeleted && it.note.content.isNotBlank() }.forEach { bean ->
            bean.tagList.map { normalizeTagBase(it.tag) }.filter { it.isNotBlank() }
                .distinct().forEach { tag ->
                    byTag.getOrPut(tag) { mutableListOf() }.add(bean)
                }
        }
        // 合并：from 线的卡并入 to 线
        merges.forEach { (from, to) ->
            val fromCards = byTag.remove(from).orEmpty()
            if (fromCards.isNotEmpty()) {
                val target = byTag.getOrPut(to) { mutableListOf() }
                fromCards.forEach { card ->
                    if (target.none { it.note.noteId == card.note.noteId }) target.add(card)
                }
            }
        }
        return byTag.entries
            .map { (tag, cards) ->
                val kept = cards.filter { it.note.noteId !in excluded[tag].orEmpty() }
                    .distinctBy { it.note.noteId }
                    .sortedBy { it.note.createTime }
                ThemeThread(
                    key = tag,
                    name = renames[tag] ?: displaySkillTag(tag),
                    cards = kept,
                )
            }
            .filter { it.cards.size >= 3 }
            .sortedByDescending { it.cards.size }
    }

    data class ThreadNarrative(
        val turningPoints: List<Pair<Long, String>>,
        val openQuestions: List<String>,
    )

    /** 脉络叙事：转折点必须有原卡引用，无引用不展示；矛盾并列不调和。 */
    suspend fun threadNarrative(thread: ThemeThread): ThreadNarrative {
        val sampled = sampleCards(thread.cards, 24)
        val allowed = sampled.map { it.note.noteId }.toSet()
        val instruction = """
            分析这条主题脉络，只输出 JSON：
            {"turning_points":[{"card_id":123,"note":"转折说明"}],"open_questions":["未决问题"]}
            转折点必须引用真实 card_id；矛盾并列呈现不调和；禁止把推测写成事实。
        """.trimIndent()
        val reply = runText(
            AiSkillId.THEME_THREADS, instruction,
            "主题：${thread.name}\n\n卡片（按时间）：\n" +
                notesContext(sampled, maxCharsPerNote = 400),
        ) { extractJson(it) != null }
        val obj = extractJson(reply) ?: error("脉络生成格式不合格，请重试")
        val turning = (obj["turning_points"] as? JsonArray)?.mapNotNull { item ->
            val entry = item as? JsonObject ?: return@mapNotNull null
            val id = entry["card_id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            if (id !in allowed) null else id to entry.str("note")
        } ?: emptyList()
        return ThreadNarrative(turning, obj.strList("open_questions").take(5))
    }

    /** 编成文章草稿：保留 [id] 引用标记，草稿进编辑页继续改，不自动发布。 */
    suspend fun composeThreadArticle(
        thread: ThemeThread,
        tone: String,
        longForm: Boolean,
    ): String {
        val sampled = sampleCards(thread.cards, 30)
        val instruction = "把这条主题脉络编成一篇文章草稿，语气：$tone，" +
            (if (longForm) "约 1200 字。" else "约 600 字。") +
            "每个关键观点后保留引用标记 [卡片id]，只能引用提供的 id；" +
            "禁止把推测写成事实；矛盾之处如实呈现。"
        return runText(
            AiSkillId.THEME_THREADS, instruction,
            "主题：${thread.name}\n\n卡片（按时间）：\n" +
                notesContext(sampled, maxCharsPerNote = 500),
        )
    }

    private fun sampleCards(cards: List<NoteShowBean>, limit: Int): List<NoteShowBean> {
        if (cards.size <= limit) return cards
        val step = cards.size.toDouble() / limit
        return (0 until limit).map { cards[(it * step).toInt()] }
            .distinctBy { it.note.noteId }
    }

    // ---------- 10 记忆档案 ----------

    data class MemoryCandidate(val kind: String, val text: String, val sourceRef: String)

    /**
     * 候选记忆提炼：只看用户选定范围（近期笔记），只提议不直写；
     * 只提炼稳定偏好与事实，情绪与一次性事件不入档；标注来源日期。
     */
    suspend fun memoryCandidates(recentNotes: List<NoteShowBean>): List<MemoryCandidate> {
        val instruction = """
            从笔记中提炼关于用户的稳定偏好与事实，只输出 JSON：
            {"candidates":[{"kind":"preference|person|project|taboo","text":"一条记忆","source_ref":"来源日期或卡片id"}]}
            只提炼稳定偏好、人物关系、进行中项目、明确忌讳；情绪与一次性事件不要；
            没有足够依据就给空数组，禁止编造。
        """.trimIndent()
        val reply = runText(
            AiSkillId.MEMORY_PROFILE, instruction,
            "近期笔记：\n" + notesContext(recentNotes.take(30), maxCharsPerNote = 300),
        ) { extractJson(it) != null }
        val obj = extractJson(reply) ?: error("提炼格式不合格，请重试")
        return (obj["candidates"] as? JsonArray)?.mapNotNull { item ->
            val entry = item as? JsonObject ?: return@mapNotNull null
            val kind = entry.str("kind").takeIf {
                it in listOf("preference", "person", "project", "taboo")
            } ?: return@mapNotNull null
            val text = entry.str("text")
            if (text.isBlank()) null
            else MemoryCandidate(kind, text.take(120), entry.str("source_ref"))
        }?.take(10) ?: emptyList()
    }

    // ---------- 时间线梳理 ----------

    /**
     * 时间线梳理：把一周/一个月的笔记梳理成定调、主题主线、转折、未闭环与
     * 重复想法，而不是流水账罗列。节点/引用只保留真实存在的笔记 id。
     * 调用方保证笔记 ≥5 条；抽样上限 60 条、每条截断，避免一次全发。
     */
    suspend fun timelineReview(
        period: String,
        periodKey: String,
        periodLabel: String,
        notes: List<NoteShowBean>,
        prevNoteCount: Int,
    ): TimelineReviewResult {
        val sampled = sampleCards(notes.sortedBy { it.note.createTime }, 60)
        val allowed = sampled.map { it.note.noteId }.toSet()
        val instruction = """
            把用户$periodLabel的笔记梳理成时间线复盘，只输出 JSON，不要解释：
            {"headline":"一句话定调","points":["要点1","要点2","要点3"],
             "threads":[{"name":"主线名","status":"进行中|已完成|刚开始","summary":"这条线一句话",
               "nodes":[{"card_id":123,"label":"关键节点一句话"}]}],
             "turning":["关注点或状态的变化"],
             "open_loops":[{"text":"记了但没下文的待办或承诺","card_id":123}],
             "repeats":[{"topic":"反复出现的想法","card_ids":[123,124],"suggestion":"合并建议"}]}
            规则：threads 2-3 条主线，每条只挂 2-5 个关键节点，不要罗列全部笔记；
            card_id 只能用提供的真实 id；没有依据的板块给空数组，禁止编造；
            headline 和 points 说人话、具体，不要空话套话。
        """.trimIndent()
        val reply = runText(
            AiSkillId.TIMELINE_REVIEW, instruction,
            "周期：$periodLabel，共 ${notes.size} 条笔记（上期 $prevNoteCount 条）。\n\n" +
                "笔记（按时间）：\n" + notesContext(sampled, maxCharsPerNote = 300),
        ) { extractJson(it) != null }
        val obj = extractJson(reply) ?: error("梳理格式不合格，请重试")
        val threads = (obj["threads"] as? JsonArray)?.mapNotNull { item ->
            val entry = item as? JsonObject ?: return@mapNotNull null
            val name = entry.str("name")
            if (name.isBlank()) return@mapNotNull null
            val nodes = (entry["nodes"] as? JsonArray)?.mapNotNull { nodeItem ->
                val node = nodeItem as? JsonObject ?: return@mapNotNull null
                val id = node["card_id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                if (id !in allowed) null
                else TimelineNode(id, node.str("label").take(80))
            }?.distinctBy { it.noteId }?.take(5) ?: emptyList()
            TimelineThread(
                name = name.take(40),
                status = entry.str("status").take(12),
                summary = entry.str("summary").take(160),
                nodes = nodes,
            )
        }?.take(3) ?: emptyList()
        val openLoops = (obj["open_loops"] as? JsonArray)?.mapNotNull { item ->
            val entry = item as? JsonObject ?: return@mapNotNull null
            val text = entry.str("text")
            if (text.isBlank()) null else TimelineOpenLoop(
                text = text.take(120),
                noteId = entry["card_id"]?.jsonPrimitive?.longOrNull
                    ?.takeIf { it in allowed },
            )
        }?.take(8) ?: emptyList()
        val repeats = (obj["repeats"] as? JsonArray)?.mapNotNull { item ->
            val entry = item as? JsonObject ?: return@mapNotNull null
            val topic = entry.str("topic")
            if (topic.isBlank()) null else TimelineRepeat(
                topic = topic.take(60),
                noteIds = validCitations(entry.longList("card_ids"), allowed).take(6),
                suggestion = entry.str("suggestion").take(120),
            )
        }?.take(5) ?: emptyList()
        return TimelineReviewResult(
            period = period,
            periodKey = periodKey,
            headline = obj.str("headline").take(120),
            points = obj.strList("points").take(3),
            threads = threads,
            turning = obj.strList("turning").take(5),
            openLoops = openLoops,
            repeats = repeats,
            noteCount = notes.size,
            prevNoteCount = prevNoteCount,
        )
    }

}
