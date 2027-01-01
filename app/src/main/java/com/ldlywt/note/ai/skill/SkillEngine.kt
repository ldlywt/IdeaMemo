package com.ldlywt.note.ai.skill

import android.content.Context
import com.ldlywt.note.App
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * AI Skill 引擎地基（设计 ideamemo-aizeng-qiang-she-ji）：
 * 每个增强功能先注册成一份 [SkillSpec]，入口、上下文范围、发送预览、
 * 模型路由、JSON/引用校验、建议卡确认、撤销日志与用量统计走统一约定。
 *
 * 五条共用原则：
 * 1. 不自动改原文——AI 只产出建议卡，用户确认后才写入，并进撤销日志；
 * 2. 发送范围可见——调用前能预览将发送的卡片/图片清单；
 * 3. 回答必带出处——基于笔记的生成逐条挂引用卡，引用对不上降级为「没找到」；
 * 4. 免费通道优先，付费能力明示——视觉/向量等按量能力默认关、手动触发；
 * 5. 无网/无 Key 不瘫痪——每个 Skill 写明本地兜底（规则分诊、关键词检索、模板问题）。
 *
 * 整个 AI 模块在薪火计划内；通道严格按用户所选（智谱免费 Key 主通道 /
 * DeepSeek 自备 Key），不静默切换 provider，Key 只存本机。
 * 02 语音成卡、06 选区写作按 lex 确认不做，不在此注册。
 */
enum class AiSkillId(val slug: String) {
    CAPTURE_TRIAGE("capture-triage"),
    IMAGE_TO_CARD("image-to-card"),
    SEMANTIC_RECALL("semantic-recall"),
    RELATED_NOTES("related-notes"),
    DAILY_ECHO("daily-echo"),
    SKILL_STUDIO("skill-studio"),
    THEME_THREADS("theme-threads"),
    MEMORY_PROFILE("memory-profile"),
    TIMELINE_REVIEW("timeline-review"),
}

/** 模型路由等级：免费文本 / 付费明示（默认关）/ 纯本地。 */
enum class SkillCost { FREE_TEXT, PAID_OPT_IN, LOCAL }

data class SkillSpec(
    val id: AiSkillId,
    val version: Int = 1,
    val trigger: String,
    val scope: String,
    val tools: List<String>,
    val outputSchema: String,
    val confirmPolicy: String,
    val cost: SkillCost,
    val fallback: String,
    val maxTokens: Int,
)

object SkillRegistry {
    val specs: List<SkillSpec> = listOf(
        SkillSpec(
            id = AiSkillId.CAPTURE_TRIAGE,
            trigger = "聊天页发送新卡后，非阻塞异步",
            scope = "当前卡片正文 + 已有标签名列表（不发其他卡片正文）",
            tools = listOf("list_tags", "find_similar_cards"),
            outputSchema = "{type,tags[≤3],due_at|null,merge_candidate_id|null,confidence}",
            confirmPolicy = "建议卡一键/逐项确认；confidence<0.6 不预选；忽略后当天同类不再推；采纳进撤销日志",
            cost = SkillCost.FREE_TEXT,
            fallback = "本地规则（关键词 + 日期正则）；失败静默，绝不阻塞发送与落库",
            maxTokens = 300,
        ),
        SkillSpec(
            id = AiSkillId.IMAGE_TO_CARD,
            trigger = "图片卡详情「截图识卡」手动触发",
            scope = "仅所选一张图片，发送前预览",
            tools = listOf("ocr_image", "list_tags"),
            outputSchema = "{ocr_text,summary,todos[],links[],amounts[],dates[],tags[]}",
            confirmPolicy = "摘要与字段逐项确认；OCR 全文只进本地搜索索引，不改正文",
            cost = SkillCost.PAID_OPT_IN,
            fallback = "无视觉通道时明确提示，不假装识别；原图永远保留",
            maxTokens = 1200,
        ),
        SkillSpec(
            id = AiSkillId.SEMANTIC_RECALL,
            trigger = "搜索页「问一问」/ AI 入口页",
            scope = "本地混合召回 Top 12 卡片段，发送预览可展开清单",
            tools = listOf("search_fulltext", "search_by_tag", "search_by_time"),
            outputSchema = "{answer_segments[{text,citation_ids[]}],not_found,closest_card_ids[]}",
            confirmPolicy = "只读；可存为 #AI 笔记并保留引用",
            cost = SkillCost.FREE_TEXT,
            fallback = "无 Key 降级本地关键词召回并明示；可选智谱向量重排默认关、单独开启",
            maxTokens = 1200,
        ),
        SkillSpec(
            id = AiSkillId.RELATED_NOTES,
            trigger = "详情页底部自动加载（本地召回优先）",
            scope = "当前卡 + 本地召回候选片段",
            tools = listOf("find_similar_cards", "list_tags"),
            outputSchema = "{related[{card_id,relation,reason,score}]} ≤3",
            confirmPolicy = "只读展示；建立关联/不相关为用户动作，可撤销/降权",
            cost = SkillCost.FREE_TEXT,
            fallback = "本地相似度 + 同标签关系标注；无相关整块隐藏",
            maxTokens = 800,
        ),
        SkillSpec(
            id = AiSkillId.DAILY_ECHO,
            trigger = "AI 入口页「每日回声」（通知默认关）",
            scope = "本地排期选出的 3 张卡 + 近 14 天主题标签（不发全库）",
            tools = listOf("get_review_queue", "list_tags"),
            outputSchema = "{picks[{card_id,reason,question}]}",
            confirmPolicy = "回复是用户写作，生成新卡并关联旧卡；跳过/少推调整排期",
            cost = SkillCost.FREE_TEXT,
            fallback = "排期纯本地；无 Key 用本地模板问题照常运行",
            maxTokens = 700,
        ),
        SkillSpec(
            id = AiSkillId.SKILL_STUDIO,
            trigger = "AI 入口页「我的 Skill」运行/编辑",
            scope = "用户在 Skill 中声明的范围，运行时逐张预览发送清单",
            tools = listOf("search_fulltext", "search_by_tag", "search_by_time"),
            outputSchema = "按 Skill 声明：new_card / append / checklist / share_text",
            confirmPolicy = "运行前预览、结果先预览后落卡；导入展示权限声明；护栏不可覆盖",
            cost = SkillCost.FREE_TEXT,
            fallback = "无 Key 时不可运行并跳 AI 配置页；范围上限 60 张",
            maxTokens = 1600,
        ),
        SkillSpec(
            id = AiSkillId.THEME_THREADS,
            trigger = "AI 入口页「主题脉络」/ 标签页入口",
            scope = "本地聚类候选集片段（分批摘要，不一次全发）",
            tools = listOf("cluster_cards", "search_by_tag"),
            outputSchema = "{threads[{name,card_ids,turning_points[{card_id,note}],open_questions[]}]}",
            confirmPolicy = "聚类可合并/拆分/改名后保存；成文草稿不自动发布，引用标记保留",
            cost = SkillCost.FREE_TEXT,
            fallback = "本地标签共现聚类 + 时间线；无 Key 只看脉络不生成叙事",
            maxTokens = 2000,
        ),
        SkillSpec(
            id = AiSkillId.MEMORY_PROFILE,
            trigger = "AI 入口页/AI 设置「记忆档案」，默认关",
            scope = "候选提炼只看用户选定范围；调用时只带相关 ≤8 条",
            tools = listOf("memory_read", "memory_propose"),
            outputSchema = "{candidates[{kind,text,source_ref}]}",
            confirmPolicy = "候选逐条确认才入档；逐条可改可删；可暂停/一键清空；只存本机",
            cost = SkillCost.FREE_TEXT,
            fallback = "手动添加/编辑不依赖模型；暂停后所有 Skill 不再带记忆",
            maxTokens = 800,
        ),
        SkillSpec(
            id = AiSkillId.TIMELINE_REVIEW,
            trigger = "AI 入口页「时间线梳理」手动触发",
            scope = "最近一周/一个月笔记抽样片段（上限 60 条）+ 上期本地统计",
            tools = listOf("search_by_time", "list_tags"),
            outputSchema = "{headline,points[],threads[{name,status,summary,nodes[{card_id,label}]}]," +
                "turning[],open_loops[{text,card_id}],repeats[{topic,card_ids[],suggestion}]}",
            confirmPolicy = "只读梳理；未闭环勾选与合并成篇均为用户动作，合并只新建草稿不删原文",
            cost = SkillCost.FREE_TEXT,
            fallback = "笔记少于 5 条不调用 AI；无 Key 跳 AI 配置页；结果本地缓存，重新梳理才再生成",
            maxTokens = 2200,
        ),
    )

    fun spec(id: AiSkillId): SkillSpec = specs.first { it.id == id }
}

/** 平台护栏：拼在所有 Skill 指令之前，用户 Skill 改不掉。 */
const val SKILL_GUARDRAIL: String =
    "你是 IdeaMemo 私人笔记助手。只依据用户本次提供的笔记内容回答，" +
        "不补充外部事实，不编造笔记、日期、数字或引用；信息不足时如实说明。" +
        "涉及引用时只能使用提供的笔记 id。输出语言与用户输入一致，默认简体中文。"

/** 标签展示：数据层带 #、可能多个 #，展示统一单个 #（防 ##）。 */
fun displaySkillTag(raw: String): String {
    val base = raw.trim().trimStart('#').trim().trim('/')
    return if (base.isBlank()) "" else "#$base"
}

/** 标签归一化为不带 # 的基名（写入正文时再加单个 #）。 */
fun normalizeTagBase(raw: String): String =
    raw.trim().trimStart('#').trim().trim('/').replace(Regex("\\s+"), "")

// ---------- 结构化结果模型 ----------

enum class TriageType { IDEA, TODO, DIARY, QUOTE, QUESTION }

data class TriageSuggestion(
    val type: TriageType,
    val tags: List<String>,
    val dueAt: Long?,
    val mergeCandidateId: Long?,
    val confidence: Float,
    val fromLocalRules: Boolean,
)

data class ImageCardResult(
    val ocrText: String,
    val summary: String,
    val todos: List<String>,
    val links: List<String>,
    val amounts: List<String>,
    val dates: List<String>,
    val tags: List<String>,
)

@Serializable
data class CustomSkill(
    val id: String,
    val name: String,
    val instruction: String,
    /** all / week / month / tag / selected */
    val scope: String = "week",
    val scopeTag: String = "",
    /** new_card / checklist / share_text */
    val output: String = "new_card",
    val builtIn: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class MemoryItem(
    val id: String,
    /** preference / person / project / taboo */
    val kind: String,
    val text: String,
    val sourceRef: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
data class UndoEntry(
    val skillId: String,
    val noteId: Long,
    val beforeContent: String,
    val description: String,
    val at: Long = System.currentTimeMillis(),
)

@Serializable
data class TriageMeta(
    val type: String,
    val dueAt: Long? = null,
    val acceptedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class EchoState(
    val lastDate: String = "",
    val streak: Int = 0,
    /** date -> 当天已呈现的卡 id，避免 7 天内重复 */
    val shownByDate: Map<String, List<Long>> = emptyMap(),
    /** 标签基名 -> 权重（少推这类为负） */
    val tagWeights: Map<String, Int> = emptyMap(),
    val completedDates: List<String> = emptyList(),
    val notifyEnabled: Boolean = false,
)

/** 时间线梳理：关键节点（引用真实笔记 id，点开原笔记）。 */
@Serializable
data class TimelineNode(val noteId: Long, val label: String = "")

/** 时间线梳理：一条主题主线，只挂 AI 筛选的关键节点。 */
@Serializable
data class TimelineThread(
    val name: String,
    /** 进行中 / 已完成 / 刚开始 等 AI 给出的状态词 */
    val status: String = "",
    val summary: String = "",
    val nodes: List<TimelineNode> = emptyList(),
)

/** 时间线梳理：未闭环事项（记了但没下文的待办/承诺）。 */
@Serializable
data class TimelineOpenLoop(val text: String, val noteId: Long? = null)

/** 时间线梳理：反复出现的想法。 */
@Serializable
data class TimelineRepeat(
    val topic: String,
    val noteIds: List<Long> = emptyList(),
    val suggestion: String = "",
)

/** 时间线梳理结果（本地缓存，重新梳理才重新生成）。 */
@Serializable
data class TimelineReviewResult(
    /** week / month */
    val period: String,
    /** 周期起始日 yyyy-MM-dd，跨周期后旧缓存不再冒充本期 */
    val periodKey: String,
    val headline: String = "",
    val points: List<String> = emptyList(),
    val threads: List<TimelineThread> = emptyList(),
    val turning: List<String> = emptyList(),
    val openLoops: List<TimelineOpenLoop> = emptyList(),
    val repeats: List<TimelineRepeat> = emptyList(),
    val noteCount: Int = 0,
    val prevNoteCount: Int = 0,
    val generatedAt: Long = System.currentTimeMillis(),
)

/**
 * Skill 本地存储（SharedPreferences + JSON，只存本机）：
 * 自定义 Skill、记忆档案、回声排期、分诊元数据、OCR 搜索索引、
 * 相关笔记关联/反馈、撤销日志、用量计数、向量缓存。
 * 不改 Room schema，避免迁移风险；随 App 数据保留在本机。
 */
object AiSkillStore {
    private const val PREFS = "ai_skill_store"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun prefs() = App.instance.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private inline fun <reified T> read(key: String, default: T): T {
        val raw = prefs().getString(key, null) ?: return default
        return runCatching { json.decodeFromString<T>(raw) }.getOrDefault(default)
    }

    private inline fun <reified T> write(key: String, value: T) {
        prefs().edit().putString(key, json.encodeToString(value)).apply()
    }

    // 用量统计：skill slug -> 调用次数
    fun recordUsage(id: AiSkillId) {
        val map = read<Map<String, Int>>("usage", emptyMap()).toMutableMap()
        map[id.slug] = (map[id.slug] ?: 0) + 1
        write("usage", map)
    }

    fun usageCount(id: AiSkillId): Int = read<Map<String, Int>>("usage", emptyMap())[id.slug] ?: 0

    // 撤销日志（最近 50 条）
    fun addUndo(entry: UndoEntry) {
        val list = (listOf(entry) + undoLog()).take(50)
        write("undo_log", list)
    }

    fun undoLog(): List<UndoEntry> = read("undo_log", emptyList())

    // 分诊：已采纳的类型/日期元数据 + 当天忽略的同类
    fun triageMeta(): Map<Long, TriageMeta> =
        read<Map<String, TriageMeta>>("triage_meta", emptyMap())
            .mapKeys { it.key.toLongOrNull() ?: -1L }.filterKeys { it > 0 }

    fun saveTriageMeta(noteId: Long, meta: TriageMeta) {
        val map = read<Map<String, TriageMeta>>("triage_meta", emptyMap()).toMutableMap()
        map[noteId.toString()] = meta
        write("triage_meta", map)
    }

    fun removeTriageMeta(noteId: Long) {
        val map = read<Map<String, TriageMeta>>("triage_meta", emptyMap()).toMutableMap()
        map.remove(noteId.toString())
        write("triage_meta", map)
    }

    /** 忽略分诊：记录「日期|类型」，当天同类不再推。 */
    fun dismissTriageToday(type: TriageType, date: String) {
        val set = read<List<String>>("triage_dismissed", emptyList()).toMutableSet()
        set.add("$date|${type.name}")
        write("triage_dismissed", set.toList().takeLast(60))
    }

    fun isTriageDismissedToday(type: TriageType, date: String): Boolean =
        "$date|${type.name}" in read<List<String>>("triage_dismissed", emptyList())

    // OCR 索引：noteId -> 识别全文（只进搜索，不改正文）
    fun ocrTexts(): Map<Long, String> =
        read<Map<String, String>>("ocr_texts", emptyMap())
            .mapKeys { it.key.toLongOrNull() ?: -1L }.filterKeys { it > 0 }

    fun saveOcrText(noteId: Long, text: String) {
        val map = read<Map<String, String>>("ocr_texts", emptyMap()).toMutableMap()
        if (text.isBlank()) map.remove(noteId.toString()) else map[noteId.toString()] = text
        write("ocr_texts", map)
    }

    // 相关笔记：固定关联（双向）与不相关反馈
    fun relatedPins(): Map<Long, List<Long>> =
        read<Map<String, List<Long>>>("related_pins", emptyMap())
            .mapKeys { it.key.toLongOrNull() ?: -1L }.filterKeys { it > 0 }

    fun setRelatedPin(a: Long, b: Long, pinned: Boolean) {
        val map = relatedPins().mapValues { it.value.toMutableList() }.toMutableMap()
        fun update(from: Long, to: Long) {
            val list = map.getOrPut(from) { mutableListOf() }
            if (pinned) {
                if (to !in list) list.add(to)
            } else {
                list.remove(to)
            }
        }
        update(a, b); update(b, a)
        write("related_pins", map.mapKeys { it.key.toString() })
    }

    fun relatedDismissed(): Set<String> = read<List<String>>("related_dismissed", emptyList()).toSet()

    fun dismissRelated(a: Long, b: Long) {
        val set = relatedDismissed().toMutableSet()
        set.add("$a:$b"); set.add("$b:$a")
        write("related_dismissed", set.toList().takeLast(400))
    }

    // 相关笔记关系标注缓存（7 天内复用，避免重复计费）：key -> "relation|reason|at"
    fun relatedLabelCache(): Map<String, String> = read("related_label_cache", emptyMap())
    fun saveRelatedLabel(key: String, value: String) {
        val map = relatedLabelCache().toMutableMap()
        map[key] = value
        while (map.size > 300) map.remove(map.keys.first())
        write("related_label_cache", map)
    }

    // 每日回声排期状态
    fun echoState(): EchoState = read("echo_state", EchoState())
    fun saveEchoState(state: EchoState) = write("echo_state", state)

    // 自定义 Skill（内置模板由代码提供，用户改动后存为自己的副本）
    fun customSkills(): List<CustomSkill> = read("custom_skills", emptyList())
    fun saveCustomSkills(list: List<CustomSkill>) = write("custom_skills", list)

    // 记忆档案：默认关；暂停后所有 Skill 不再带记忆
    fun memoryEnabled(): Boolean = prefs().getBoolean("memory_enabled", false)
    fun setMemoryEnabled(enabled: Boolean) =
        prefs().edit().putBoolean("memory_enabled", enabled).apply()

    fun memoryPaused(): Boolean = prefs().getBoolean("memory_paused", false)
    fun setMemoryPaused(paused: Boolean) =
        prefs().edit().putBoolean("memory_paused", paused).apply()

    fun memoryItems(): List<MemoryItem> = read("memory_items", emptyList())
    fun saveMemoryItems(list: List<MemoryItem>) = write("memory_items", list.take(200))

    /** 与问题相关的记忆（本地关键词匹配，≤8 条）；关闭/暂停时返回空。 */
    fun relevantMemory(query: String, limit: Int = 8): List<MemoryItem> {
        if (!memoryEnabled() || memoryPaused()) return emptyList()
        val items = memoryItems()
        if (items.isEmpty()) return emptyList()
        val tokens = LocalRetrieval.tokenize(query)
        if (tokens.isEmpty()) return items.take(limit)
        return items.map { item ->
            item to LocalRetrieval.tokenize(item.text).intersect(tokens).size
        }.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    // 向量缓存：内容签名 -> 向量（智谱 Embedding 可选开启时用，存本机）
    fun embeddingCache(): Map<String, List<Float>> = read("embedding_cache", emptyMap())

    fun saveEmbedding(sig: String, vector: List<Float>) {
        val map = embeddingCache().toMutableMap()
        map[sig] = vector
        // 上限 300 条，超出删最早插入的（LinkedHashMap 顺序近似）
        while (map.size > 300) map.remove(map.keys.first())
        write("embedding_cache", map)
    }

    fun semanticVectorEnabled(): Boolean = prefs().getBoolean("semantic_vector", false)
    fun setSemanticVectorEnabled(enabled: Boolean) =
        prefs().edit().putBoolean("semantic_vector", enabled).apply()

    /** 主题脉络用户调整：改名 / 合并目标 / 拆分排除的卡。 */
    fun threadRenames(): Map<String, String> = read("thread_renames", emptyMap())
    fun saveThreadRename(key: String, name: String) {
        val map = threadRenames().toMutableMap(); map[key] = name; write("thread_renames", map)
    }

    fun threadMerges(): Map<String, String> = read("thread_merges", emptyMap())
    fun saveThreadMerge(fromKey: String, toKey: String) {
        val map = threadMerges().toMutableMap(); map[fromKey] = toKey; write("thread_merges", map)
    }

    fun threadExcluded(): Map<String, List<Long>> = read("thread_excluded", emptyMap())
    fun excludeFromThread(key: String, noteId: Long) {
        val map = threadExcluded().mapValues { it.value.toMutableList() }.toMutableMap()
        val list = map.getOrPut(key) { mutableListOf() }
        if (noteId !in list) list.add(noteId)
        write("thread_excluded", map)
    }

    /**
     * 时间线梳理缓存：week/month 各存最近一次结果。
     * 命中必须校验 period 与 periodKey（周期起始日）都与当前周期一致，
     * 上一周期（滚动窗口起始日已变）的结果不冒充本期，校验不过按无缓存处理。
     */
    fun timelineReview(period: String, periodKey: String): TimelineReviewResult? {
        val raw = prefs().getString("timeline_review_$period", null) ?: return null
        return runCatching { json.decodeFromString<TimelineReviewResult>(raw) }.getOrNull()
            ?.takeIf { it.period == period && it.periodKey == periodKey }
    }

    fun saveTimelineReview(result: TimelineReviewResult) =
        write("timeline_review_${result.period}", result)

    /** 时间线梳理未闭环已了结标记（按事项文本存，跨重新梳理保留）。 */
    fun timelineDoneLoops(): Set<String> =
        read<List<String>>("timeline_done_loops", emptyList()).toSet()

    fun setTimelineLoopDone(text: String, done: Boolean) {
        val set = timelineDoneLoops().toMutableSet()
        if (done) set.add(text) else set.remove(text)
        write("timeline_done_loops", set.toList().takeLast(200))
    }
}
