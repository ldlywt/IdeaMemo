package com.ldlywt.note.ai

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.App
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** AI 洞察类型：本地规则先选类型与候选笔记，AI 只负责把真实事实写成一句话。 */
enum class AiInsightType { HABIT, THEME, REUNION, FOLLOW_UP }

/** 洞察频率设置（AI 设置里可改）：每天一条 / 仅重要时 / 关闭。 */
enum class AiInsightFrequency { DAILY, IMPORTANT_ONLY, OFF }

/**
 * 一条每日洞察。headline/question 为空表示本地规则文案（界面按 type 与结构化
 * 参数拼三语文案）；非空表示 DeepSeek 基于同一批真实事实生成的文案。
 * 证据行始终由结构化参数（tag/noteCount/itemCount/bucket/时间）拼出，不经 AI，
 * 保证数字与日期都来自本地真实统计，绝不编造。
 */
@Serializable
data class AiInsight(
    /** 生成日期 yyyy-MM-dd；同一天只生成/请求一次。 */
    val date: String,
    val type: AiInsightType,
    val headline: String = "",
    val question: String = "",
    /** THEME 的主题标签（带 #）。 */
    val tag: String? = null,
    /** 证据计数：主题篇数 / 习惯时段篇数 / 待办所在篇数。 */
    val noteCount: Int = 0,
    /** 辅助计数：近 30 天总篇数（习惯）/ 未完成待办条数（跟进）。 */
    val itemCount: Int = 0,
    /** HABIT 的时段：0 早上 1 下午 2 晚上 3 深夜。 */
    val bucket: Int = -1,
    /** 最早相关笔记时间（跟进/重逢证据用）。 */
    val oldestTime: Long = 0L,
    val important: Boolean = false,
    /** 是否由 AI 生成文案；本地兜底不落缓存，加 Key 后当天可升级为 AI 文案。 */
    val fromAi: Boolean = false,
    /** 引用笔记（真实候选，最多 3 篇）；「深聊」以它们为上下文。 */
    val references: List<NoteReference> = emptyList(),
)

/** AI 洞察可选时间段（设计：近 30 天 / 90 天 / 半年 / 一年，默认 90 天）。 */
enum class AiInsightRange(val days: Int) {
    DAYS_30(30), DAYS_90(90), HALF_YEAR(180), YEAR(365),
}

/** 深度洞察报告里的一条按月时间线。 */
data class DeepInsightTimelineItem(val whenLabel: String, val what: String)

/** 深度洞察报告里的一个重复模式，带一句笔记原话引用。 */
data class DeepInsightPattern(
    val title: String,
    val freq: String,
    val body: String,
    val quote: String,
    val quoteSource: String,
)

/**
 * 按所选时间段生成的深度洞察报告（设计 ideamemo-aidong-cha-she-ji）：
 * 核心洞察 + 按月时间线 + 3 个重复模式（带原话引用）+ 盲区 + 反思问题，
 * 正文约 600–900 字。篇数/跨度/标签碎片均为本地真实统计，不经 AI。
 */
data class DeepAiInsight(
    val title: String,
    val core: String,
    val timeline: List<DeepInsightTimelineItem>,
    val patterns: List<DeepInsightPattern>,
    val blindSpot: String,
    val question: String,
    val range: AiInsightRange,
    /** 所选时间段内笔记总篇数（本地翻阅计数）。 */
    val totalCount: Int,
    /** 实际抽样精读、发送给 AI 的篇数。 */
    val sampledCount: Int,
    val startTime: Long,
    val endTime: Long,
    /** 该时段真实高频标签，生成中作笔记碎片飞入信封。 */
    val fragments: List<String>,
)

/** 生成前本地统计：该时段总篇数、跨度与真实标签碎片（信封场景展示用）。 */
data class AiInsightRangeInfo(
    val range: AiInsightRange,
    val totalCount: Int,
    val startTime: Long,
    val endTime: Long,
    val fragments: List<String>,
)

/** 「写给过去一年自己的一封信」结果：信件正文 + 本次按月抽样的真实笔记数/覆盖月份。 */
data class YearLetter(
    val text: String,
    val sampledCount: Int,
    val monthCount: Int,
    val totalCount: Int,
)

/** 洞察本地持久化：频率、「不感兴趣」日期、当日 AI 洞察缓存、失败尝试日期。 */
/** AI 灵感功能：入口页点击后跳独立结果页生成，全部只依据本地抽到的真实笔记。 */
enum class AiFeatureKind { OLD_NOTE, MONTHLY_REVIEW, TODO_DIGEST }

/** 灵感功能生成结果：正文 + 本次依据的引用笔记（可点开核对原文）。 */
data class AiFeatureResult(
    val text: String,
    val references: List<NoteReference>,
    /** 生成时本地真实统计（本月回顾统计行/待办篇数用），不经 AI。 */
    val stats: AiHubStats? = null,
)

/**
 * AI 入口页卡片动态信息：全部本地真实统计（不经 AI、不编造）。
 * 旧笔记重逢/本月回顾/待办梳理/标签整理四张卡的徽章与结果页统计行共用。
 */
data class AiHubStats(
    val month: Int = 1,
    val monthNoteCount: Int = 0,
    val monthActiveDays: Int = 0,
    val monthTopTag: String? = null,
    val todoNoteCount: Int = 0,
    val todoItemCount: Int = 0,
    val oldNoteCount: Int = 0,
    val lastYearTodayCount: Int = 0,
    val totalTags: Int = 0,
)

data class AiInsightPrefs(
    val frequency: AiInsightFrequency = AiInsightFrequency.DAILY,
    val dismissedDate: String? = null,
    val cached: AiInsight? = null,
    /** AI 请求失败的日期：当天不再重试，改显示本地文案，避免反复扣费/报错。 */
    val failedDate: String? = null,
)

private const val AI_INSIGHT_DATASTORE = "AI_INSIGHT_DATASTORE"
private val Context.aiInsightDataStore by preferencesDataStore(name = AI_INSIGHT_DATASTORE)

object AiInsightStore {

    private object Keys {
        val FREQUENCY = stringPreferencesKey("insight_frequency")
        val DISMISSED_DATE = stringPreferencesKey("insight_dismissed_date")
        val CACHED_JSON = stringPreferencesKey("insight_cached_json")
        val FAILED_DATE = stringPreferencesKey("insight_failed_date")
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val dataStore: DataStore<Preferences> = App.instance.aiInsightDataStore

    val prefs: Flow<AiInsightPrefs> = dataStore.data.map { stored ->
        AiInsightPrefs(
            frequency = stored[Keys.FREQUENCY]
                ?.let { runCatching { AiInsightFrequency.valueOf(it) }.getOrNull() }
                ?: AiInsightFrequency.DAILY,
            dismissedDate = stored[Keys.DISMISSED_DATE],
            cached = stored[Keys.CACHED_JSON]
                ?.let { runCatching { json.decodeFromString<AiInsight>(it) }.getOrNull() },
            failedDate = stored[Keys.FAILED_DATE],
        )
    }

    suspend fun setFrequency(frequency: AiInsightFrequency) {
        dataStore.edit { it[Keys.FREQUENCY] = frequency.name }
    }

    suspend fun dismissToday(date: String) {
        dataStore.edit { it[Keys.DISMISSED_DATE] = date }
    }

    suspend fun cache(insight: AiInsight) {
        dataStore.edit { it[Keys.CACHED_JSON] = json.encodeToString(insight) }
    }

    suspend fun markFailed(date: String) {
        dataStore.edit { it[Keys.FAILED_DATE] = date }
    }
}

/**
 * 洞察生成引擎：本地规则筛选候选（不依赖网络），只把候选片段与真实统计
 * 发给已有 DeepSeek 通道生成「发现 + 反问」文案。
 *
 * 候选规则（全部基于真实笔记，排除 #AI 生成笔记）：
 * - 值得跟进：近 90 天含未完成待办（- [ ] / ☐ / TODO / 待办）的笔记；
 * - 主题浮现：近 30 天同一标签 ≥3 篇；
 * - 习惯发现：近 30 天 ≥5 篇且某个时段占比 ≥50%；
 * - 旧笔记重逢：180 天前（无则 90 天前）的笔记按日期种子确定性抽一篇。
 * 每天一条时按日期在候选间轮换类型；仅重要时只取 important 候选。
 */
@Singleton
class AiInsightEngine @Inject constructor(
    private val repository: DeepSeekSummaryRepository,
    private val tagNoteRepo: TagNoteRepo,
) {

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .format(System.currentTimeMillis())

    /** 入口页四卡徽章的本地统计；只读本地笔记，不发任何请求。 */
    suspend fun hubStats(): AiHubStats = withContext(Dispatchers.IO) {
        hubStatsOf(loadBeans())
    }

    private fun hubStatsOf(beans: List<NoteShowBean>): AiHubStats {
        val now = Calendar.getInstance()
        val monthStart = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthBeans = beans.filter { it.note.createTime >= monthStart }
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val monthTopTag = monthBeans.flatMap { bean ->
            bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                .map { if (it.startsWith("#")) it else "#$it" }.distinct()
        }.groupingBy { it }.eachCount().entries.maxByOrNull { it.value }?.key
        val todoCutoff = System.currentTimeMillis() - 90 * DAY_MS
        val withTodos = beans.filter { it.note.createTime >= todoCutoff }
            .map { bean -> countOpenTodos(bean.note.content) }
            .filter { it > 0 }
        val oldCutoff = System.currentTimeMillis() - 90 * DAY_MS
        return AiHubStats(
            month = now.get(Calendar.MONTH) + 1,
            monthNoteCount = monthBeans.size,
            monthActiveDays = monthBeans
                .map { dayFormat.format(it.note.createTime) }.distinct().size,
            monthTopTag = monthTopTag,
            todoNoteCount = withTodos.size,
            todoItemCount = withTodos.sum(),
            oldNoteCount = beans.count {
                it.note.createTime < oldCutoff &&
                    insightMeaningLength(it.note.content) >= 18
            },
            lastYearTodayCount = beans.count { bean ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = bean.note.createTime
                }
                cal.get(Calendar.YEAR) < now.get(Calendar.YEAR) &&
                    cal.get(Calendar.MONTH) == now.get(Calendar.MONTH) &&
                    cal.get(Calendar.DAY_OF_MONTH) == now.get(Calendar.DAY_OF_MONTH)
            },
            totalTags = beans.flatMap { bean ->
                bean.tagList.map { it.tag.removePrefix("#").trim() }
                    .filter { it.isNotBlank() }
            }.distinct().size,
        )
    }

    /** 本地选出今天的候选洞察（文案为空）；无足够真实素材时返回 null，不编造。 */
    suspend fun pickCandidate(frequency: AiInsightFrequency): AiInsight? =
        withContext(Dispatchers.IO) {
            val beans = loadBeans()
            if (beans.size < MIN_NOTES) return@withContext null
            val candidates = listOfNotNull(
                followUpCandidate(beans),
                themeCandidate(beans),
                habitCandidate(beans),
                reunionCandidate(beans),
            )
            if (candidates.isEmpty()) return@withContext null
            when (frequency) {
                AiInsightFrequency.OFF -> null
                AiInsightFrequency.IMPORTANT_ONLY ->
                    candidates.filter { it.important }.maxByOrNull { score(it) }
                AiInsightFrequency.DAILY -> {
                    val ranked = candidates.sortedByDescending { score(it) }
                    val pool = ranked.take(minOf(3, ranked.size))
                    pool[dayOfYear() % pool.size]
                }
            }
        }

    /** 缓存洞察的引用笔记若已被删除则剔除；全没了返回 null 让上层重新生成。 */
    suspend fun validateCached(insight: AiInsight): AiInsight? = withContext(Dispatchers.IO) {
        val aliveIds = loadBeans().map { it.note.noteId }.toSet()
        val alive = insight.references.filter { it.noteId in aliveIds }
        if (alive.isEmpty()) null else insight.copy(references = alive)
    }

    /**
     * 用所选 AI 通道把候选事实写成「发现 + 反问」。只发送候选笔记片段与本地统计；
     * 返回文案若含事实里没有的数字则视为编造并拒绝（上层回退本地文案）。
     */
    suspend fun enrichWithAi(candidate: AiInsight): AiInsight {
        val facts = factsText(candidate)
        val excerpts = candidate.references.joinToString("\n\n") { ref ->
            "【${formatDate(ref.createTime)}】${ref.title}\n${ref.excerpt}"
        }
        val raw = repository.generateInsightText(facts, excerpts)
        val (headline, question) = parseInsightText(raw)
            ?: error("AI 洞察文案格式无效")
        val allowedNumbers = Regex("\\d+").findAll(facts).map { it.value }.toSet()
        val usedNumbers = Regex("\\d+").findAll("$headline $question").map { it.value }.toSet()
        if (!usedNumbers.all { it in allowedNumbers }) error("AI 洞察文案含未经证实的数字")
        return candidate.copy(headline = headline, question = question, fromAi = true)
    }

    /** 生成前统计所选时间段：总篇数、跨度、真实高频标签（碎片飞入用），纯本地。 */
    suspend fun insightRangeInfo(range: AiInsightRange): AiInsightRangeInfo =
        withContext(Dispatchers.IO) {
            val end = System.currentTimeMillis()
            val start = end - range.days * DAY_MS
            val inRange = loadBeans().filter { it.note.createTime >= start }
            AiInsightRangeInfo(
                range = range,
                totalCount = inRange.size,
                startTime = start,
                endTime = end,
                fragments = topTagsOf(inRange, 4),
            )
        }

    private fun topTagsOf(beans: List<NoteShowBean>, limit: Int): List<String> =
        beans.flatMap { bean ->
            bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                .map { if (it.startsWith("#")) it else "#$it" }.distinct()
        }.groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.take(limit).map { it.key }

    /**
     * 深度洞察：按所选时间段（近 30 天 / 90 天 / 半年 / 一年）翻阅笔记，
     * 本地算真实统计（总篇数、各月篇数、高频标签频次），再按月分层抽样精读，
     * 只把抽样原文 + 本地统计发给所选 AI 通道，生成 600–900 字结构化报告
     * （核心洞察 + 按月时间线 + 3 个模式带原话 + 盲区 + 反思问题）。
     * 素材不足明确报错、格式不完整只重试一次，都不编造。
     */
    suspend fun generateDeepInsight(range: AiInsightRange): DeepAiInsight {
        val input = withContext(Dispatchers.IO) {
            val end = System.currentTimeMillis()
            val start = end - range.days * DAY_MS
            val inRange = loadBeans().filter { it.note.createTime >= start }
            val meaningful = inRange.filter { insightMeaningLength(it.note.content) >= 12 }
                .ifEmpty { inRange.filter { insightMeaningLength(it.note.content) >= 6 } }
            if (meaningful.size < 3) {
                error("这段时间可用于洞察的笔记还不够，至少需要 3 条有内容的记录，可以换一个更长的时间段")
            }
            // 按月分层抽样：每月随机取若干条（换一条时抽样不同），
            // 并保证时段首尾各有一条，时间线对照才有依据。
            val cap = when (range) {
                AiInsightRange.DAYS_30 -> 24
                AiInsightRange.DAYS_90 -> 30
                AiInsightRange.HALF_YEAR -> 36
                AiInsightRange.YEAR -> 40
            }
            val byMonth = meaningful.groupBy { monthKey(it.note.createTime) }.toSortedMap()
            val perMonth = maxOf(2, (cap + byMonth.size - 1) / byMonth.size)
            val picked = linkedMapOf<Long, NoteShowBean>()
            val sortedAll = meaningful.sortedBy { it.note.createTime }
            picked[sortedAll.first().note.noteId] = sortedAll.first()
            picked[sortedAll.last().note.noteId] = sortedAll.last()
            byMonth.values.forEach { monthBeans ->
                monthBeans.shuffled().take(perMonth).forEach { bean ->
                    if (picked.size < cap) picked[bean.note.noteId] = bean
                }
            }
            val sampled = picked.values.sortedBy { it.note.createTime }
            val monthCounts = inRange.groupBy { monthKey(it.note.createTime) }.toSortedMap()
            val tagCounts = inRange.flatMap { bean ->
                bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                    .map { if (it.startsWith("#")) it else "#$it" }.distinct()
            }.groupingBy { it }.eachCount().entries
                .sortedByDescending { it.value }.take(8)
            val rangeLabel = when (range) {
                AiInsightRange.DAYS_30 -> "近 30 天"
                AiInsightRange.DAYS_90 -> "近 90 天"
                AiInsightRange.HALF_YEAR -> "近半年"
                AiInsightRange.YEAR -> "近一年"
            }
            val stats = buildString {
                append("所选时间段：").append(rangeLabel)
                    .append("（").append(formatDate(start)).append(" 至 ")
                    .append(formatDate(end)).append("）\n")
                append("该时段共记录 ").append(inRange.size)
                    .append(" 篇笔记，本次按月抽样精读 ").append(sampled.size).append(" 篇。\n")
                append("各月篇数：")
                    .append(monthCounts.entries.joinToString("，") { "${it.key} ${it.value.size}篇" })
                    .append("\n")
                if (tagCounts.isNotEmpty()) {
                    append("高频标签（频次只能引用这里的数字）：")
                        .append(tagCounts.joinToString("，") { "${it.key} 出现 ${it.value} 次" })
                }
            }
            val notesText = sampled.joinToString("\n\n---\n\n") { bean ->
                val tags = bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                    .map { if (it.startsWith("#")) it else "#$it" }
                    .distinct().joinToString(" ")
                buildString {
                    append("【").append(formatDate(bean.note.createTime)).append("】")
                    bean.note.noteTitle?.takeIf { it.isNotBlank() }?.let { append(it).append("\n") }
                    if (tags.isNotBlank()) append(tags).append("\n")
                    append(bean.note.content.trim().take(MAX_DEEP_NOTE_CHARS))
                }
            }
            DeepInsightInput(
                rangeLabel = rangeLabel,
                stats = stats,
                notesText = notesText,
                totalCount = inRange.size,
                sampledCount = sampled.size,
                startTime = start,
                endTime = end,
                fragments = topTagsOf(inRange, 4),
            )
        }
        var report = parseDeepInsight(
            repository.generateDeepInsightText(input.rangeLabel, input.stats, input.notesText),
        )
        if (report == null) {
            // 模型偶尔不守分段格式时只重试一次，避免把残缺报告直接展示给用户。
            report = parseDeepInsight(
                repository.generateDeepInsightText(input.rangeLabel, input.stats, input.notesText),
            )
        }
        val parsed = report ?: error("AI 洞察格式不完整，请再试一次")
        return DeepAiInsight(
            title = parsed.title,
            core = parsed.core,
            timeline = parsed.timeline,
            patterns = parsed.patterns,
            blindSpot = parsed.blindSpot,
            question = parsed.question,
            range = range,
            totalCount = input.totalCount,
            sampledCount = input.sampledCount,
            startTime = input.startTime,
            endTime = input.endTime,
            fragments = input.fragments,
        )
    }

    private data class DeepInsightInput(
        val rangeLabel: String,
        val stats: String,
        val notesText: String,
        val totalCount: Int,
        val sampledCount: Int,
        val startTime: Long,
        val endTime: Long,
        val fragments: List<String>,
    )

    private data class ParsedDeepInsight(
        val title: String,
        val core: String,
        val timeline: List<DeepInsightTimelineItem>,
        val patterns: List<DeepInsightPattern>,
        val blindSpot: String,
        val question: String,
    )

    /**
     * 解析深度洞察分段标记（【标题】【核心洞察】【时间线】【模式1..3】【盲区】【反思问题】）。
     * 结构不完整（缺标题/核心/盲区/问题、时间线不足 2 条、模式不足 3 个或缺原话引用、
     * 篇幅明显偏离 600–900 字）返回 null，由上层重试一次。
     */
    private fun parseDeepInsight(raw: String): ParsedDeepInsight? {
        val text = raw.trim()
            .removePrefix("```markdown").removePrefix("```")
            .removeSuffix("```").trim()
        val marker = Regex("【(标题|核心洞察|时间线|模式[123]|盲区|反思问题)】")
        val matches = marker.findAll(text).toList()
        if (matches.isEmpty()) return null
        val sections = mutableMapOf<String, String>()
        matches.forEachIndexed { index, match ->
            val from = match.range.last + 1
            val to = matches.getOrNull(index + 1)?.range?.first ?: text.length
            sections[match.groupValues[1]] = text.substring(from, to).trim()
        }
        fun clean(value: String?): String = value.orEmpty()
            .lineSequence().map { it.trim().trimStart('#', '>', '-', '·').trim() }
            .filter { it.isNotBlank() }.joinToString("\n").trim()
        val title = clean(sections["标题"]).lineSequence().firstOrNull()
            ?.replace("**", "")?.trim().orEmpty()
        val core = clean(sections["核心洞察"]).replace("\n", "")
        val blindSpot = clean(sections["盲区"]).replace("\n", "")
        val question = clean(sections["反思问题"]).lineSequence().firstOrNull()
            ?.replace("**", "")?.trim().orEmpty()
        val timeline = clean(sections["时间线"]).lineSequence()
            .map { it.trim() }.filter { it.isNotBlank() }
            .mapNotNull { line ->
                val sep = line.indexOfFirst { it == '：' || it == ':' }
                if (sep <= 0) {
                    null
                } else {
                    val whenLabel = line.substring(0, sep).trim()
                    val what = line.substring(sep + 1).trim()
                    if (whenLabel.isBlank() || what.isBlank()) null
                    else DeepInsightTimelineItem(whenLabel, what)
                }
            }.take(4).toList()
        val patterns = listOf("模式1", "模式2", "模式3").mapNotNull { key ->
            parseDeepPattern(sections[key])
        }
        val visibleLength = text.replace(Regex("""[#>*\s【】]"""), "").length
        if (title.isBlank() || core.length < 40 || blindSpot.length < 20 ||
            question.isBlank() || timeline.size < 2 || patterns.size < 3 ||
            visibleLength < 380 || visibleLength > 1600
        ) {
            return null
        }
        return ParsedDeepInsight(title, core, timeline, patterns, blindSpot, question)
    }

    /** 解析一个模式段：首行「标题｜频次」，其后说明，引用行带原话与出处。 */
    private fun parseDeepPattern(section: String?): DeepInsightPattern? {
        val lines = section.orEmpty().lineSequence()
            .map { it.trim().trimStart('#', '>', '-', '·').trim() }
            .filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return null
        val header = lines.first().replace(Regex("^模式[123][：:]?\\s*"), "")
        val headerParts = header.split("｜", "|").map { it.trim() }
        val title = headerParts.firstOrNull()?.replace("**", "")?.trim().orEmpty()
        val freq = headerParts.getOrNull(1)?.replace("**", "")?.trim().orEmpty()
        var quote = ""
        var quoteSource = ""
        val bodyLines = mutableListOf<String>()
        lines.drop(1).forEach { line ->
            val isQuote = line.startsWith("引用") || line.startsWith("「") ||
                line.startsWith("“") || line.startsWith("\"")
            if (isQuote && quote.isBlank()) {
                val quoted = Regex("[「“\"](.+?)[」”\"]").find(line)
                quote = quoted?.groupValues?.get(1)?.trim().orEmpty()
                if (quote.isBlank()) {
                    quote = line.removePrefix("引用").trimStart('：', ':').trim()
                }
                quoteSource = Regex("[（(](.+?)[）)]").find(line, quoted?.range?.last ?: 0)
                    ?.groupValues?.get(1)?.trim().orEmpty()
            } else if (!isQuote) {
                bodyLines += line
            }
        }
        val body = bodyLines.joinToString("").trim()
        if (title.isBlank() || body.isBlank() || quote.isBlank()) return null
        return DeepInsightPattern(title, freq, body, quote, quoteSource)
    }

    /**
     * 写给过去一年自己的一封信：取过去 365 天笔记，按月抽样（每月最多 4 条：
     * 最早/最晚 + 内容最充实的两条），附本地真实统计（总数、月份分布、常用标签），
     * 只把抽样原文发给所选 AI 通道。素材太少时明确报错，不编造。
     */
    suspend fun generateYearLetter(): YearLetter {
        val (stats, notesText, sampled, total, months) = withContext(Dispatchers.IO) {
            val cutoff = System.currentTimeMillis() - 365 * DAY_MS
            val yearBeans = loadBeans().filter { it.note.createTime >= cutoff }
            val meaningful = yearBeans.filter { insightMeaningLength(it.note.content) >= 12 }
                .ifEmpty { yearBeans.filter { insightMeaningLength(it.note.content) >= 6 } }
            if (meaningful.size < 5) {
                error("过去一年的笔记还不够写一封信，至少需要 5 条有内容的记录")
            }
            val byMonth = meaningful.groupBy { monthKey(it.note.createTime) }
                .toSortedMap()
            val sampled = byMonth.values.flatMap { monthBeans ->
                val sorted = monthBeans.sortedBy { it.note.createTime }
                val picked = linkedMapOf<Long, NoteShowBean>()
                picked[sorted.first().note.noteId] = sorted.first()
                picked[sorted.last().note.noteId] = sorted.last()
                sorted.sortedByDescending { insightMeaningLength(it.note.content) }
                    .forEach { bean ->
                        if (picked.size < MAX_YEAR_NOTES_PER_MONTH) {
                            picked[bean.note.noteId] = bean
                        }
                    }
                picked.values.sortedBy { it.note.createTime }
            }
            val tagCounts = yearBeans.flatMap { bean ->
                bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                    .map { if (it.startsWith("#")) it else "#$it" }.distinct()
            }.groupingBy { it }.eachCount().entries
                .sortedByDescending { it.value }.take(8)
            val stats = buildString {
                append("时间范围：").append(formatDate(cutoff)).append(" 至 ")
                    .append(formatDate(System.currentTimeMillis())).append("\n")
                append("过去一年共记录 ").append(yearBeans.size).append(" 篇笔记，覆盖 ")
                    .append(byMonth.size).append(" 个月份。\n")
                append("各月篇数：")
                    .append(byMonth.entries.joinToString("，") { "${it.key} ${it.value.size}篇" })
                    .append("\n")
                if (tagCounts.isNotEmpty()) {
                    append("最常出现的标签：")
                        .append(tagCounts.joinToString("，") { "${it.key} ${it.value}篇" })
                }
            }
            val notesText = sampled.joinToString("\n\n---\n\n") { bean ->
                val tags = bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                    .map { if (it.startsWith("#")) it else "#$it" }
                    .distinct().joinToString(" ")
                buildString {
                    append("【").append(formatDate(bean.note.createTime)).append("】")
                    bean.note.noteTitle?.takeIf { it.isNotBlank() }?.let { append(it).append("\n") }
                    if (tags.isNotBlank()) append(tags).append("\n")
                    append(bean.note.content.trim().take(MAX_YEAR_NOTE_CHARS))
                }
            }
            YearLetterInput(stats, notesText, sampled.size, yearBeans.size, byMonth.size)
        }
        val raw = repository.generateYearLetterText(stats, notesText)
        val text = raw.trim()
            .removePrefix("```markdown").removePrefix("```")
            .removeSuffix("```").trim()
        if (text.length < 80) error("这封信生成得太短，请再试一次")
        return YearLetter(
            text = text,
            sampledCount = sampled,
            monthCount = months,
            totalCount = total,
        )
    }

    /**
     * 灵感功能生成：本地先按功能抽真实笔记（素材不足明确报错、不编造），
     * 再把抽样原文交给所选 AI 通道（智谱 / DeepSeek）按克制提示词生成。
     */
    suspend fun generateFeature(kind: AiFeatureKind): AiFeatureResult {
        val (systemPrompt, userText, sampled, maxTokens, stats) = withContext(Dispatchers.IO) {
            val beans = loadBeans()
            when (kind) {
                AiFeatureKind.OLD_NOTE -> {
                    val now = System.currentTimeMillis()
                    val meaningful = beans.filter { insightMeaningLength(it.note.content) >= 18 }
                    val old = meaningful.filter { now - it.note.createTime >= 90 * DAY_MS }
                        .ifEmpty { meaningful.filter { now - it.note.createTime >= 30 * DAY_MS } }
                        .ifEmpty { meaningful }
                    if (old.isEmpty()) error("还没有足够内容的旧笔记，先多记几条再来重逢")
                    val picked = listOf(old.random())
                    FeatureInput(
                        systemPrompt = """
                            你是 IdeaMemo 的笔记助手。用户随机翻到一条自己以前写的笔记。
                            只依据这条笔记本身，用简体中文写三小段，每段一两句、总长 120~180 字：
                            第一段点出这条笔记当时在想什么（具体，不复述原文）；
                            第二段说它为什么值得现在重看（和时间流逝有关，但不要鸡汤、不要抒情套话）；
                            第三段以「🧭」开头，提一个能接着想下去的具体问题。
                            不编造笔记里没有的人、事、日期；不用标题，不用列表。
                        """.trimIndent(),
                        userText = "这是我以前写的一条笔记：\n\n" + notesTextOf(picked),
                        sampled = picked,
                        maxTokens = 420,
                    stats = hubStatsOf(beans),
                    )
                }
                AiFeatureKind.MONTHLY_REVIEW -> {
                    val monthStart = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val monthBeans = beans.filter { it.note.createTime >= monthStart }
                    val meaningful = monthBeans
                        .filter { insightMeaningLength(it.note.content) >= 8 }
                        .ifEmpty { monthBeans }
                    if (meaningful.size < 3) {
                        error("这个月的笔记还不够做回顾，至少需要 3 条有内容的记录")
                    }
                    val sampled = meaningful.sortedBy { it.note.createTime }
                        .let { sorted ->
                            if (sorted.size <= 12) sorted
                            else (0 until 12).map { sorted[it * sorted.size / 12] }
                                .distinctBy { it.note.noteId }
                        }
                    val tagCounts = monthBeans.flatMap { bean ->
                        bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                            .map { if (it.startsWith("#")) it else "#$it" }.distinct()
                    }.groupingBy { it }.eachCount().entries
                        .sortedByDescending { it.value }.take(6)
                    val stats = buildString {
                        append("本月共记录 ").append(monthBeans.size).append(" 篇笔记。")
                        if (tagCounts.isNotEmpty()) {
                            append("最常出现的标签：")
                                .append(tagCounts.joinToString("，") { "${it.key} ${it.value}篇" })
                                .append("。")
                        }
                    }
                    FeatureInput(
                        systemPrompt = """
                            你是 IdeaMemo 的笔记助手，帮用户回顾这个月的笔记。
                            只依据给出的笔记与本地统计，用简体中文写一份克制的月度小结，300~450 字：
                            先用一两句说这个月主要在忙什么、想什么；
                            再分「值得留意的」「还没想完的」两小节（用加粗小标题），各列 2~3 条具体观察；
                            最后以「🧭」开头提一个下个月可以接着想的问题。
                            不编造笔记里没有的事实与数字，不鸡汤，不用夸张修辞。
                        """.trimIndent(),
                        userText = "本地统计（真实数据）：$stats\n\n以下是本月抽样的笔记：\n\n" +
                            notesTextOf(sampled),
                        sampled = sampled,
                        maxTokens = 900,
                    stats = hubStatsOf(beans),
                    )
                }
                AiFeatureKind.TODO_DIGEST -> {
                    val cutoff = System.currentTimeMillis() - 90 * DAY_MS
                    val withTodos = beans.filter { it.note.createTime >= cutoff }
                        .filter { countOpenTodos(it.note.content) > 0 }
                        .take(12)
                    if (withTodos.isEmpty()) {
                        error("近 90 天的笔记里没找到未完成的待办（- [ ] 这类），不用梳理")
                    }
                    FeatureInput(
                        systemPrompt = """
                            你是 IdeaMemo 的笔记助手，帮用户梳理笔记里未完成的待办。
                            只提取笔记中明确写着未完成/待办的事项，用简体中文输出 Markdown 清单：
                            每条一行「- [ ] 事项」，事项后用括号注明出自哪天的笔记（如（06-12））；
                            意思重复的合并成一条；看起来已过时或已被后续笔记完成的，单独放在
                            「可能已过时」小节下并简短说明依据。
                            不新增笔记里没有的事项，不猜截止日期，不加鸡汤和催促语气。
                        """.trimIndent(),
                        userText = "以下是我近 90 天含未完成待办的笔记：\n\n" + notesTextOf(withTodos),
                        sampled = withTodos,
                        maxTokens = 800,
                    stats = hubStatsOf(beans),
                    )
                }
            }
        }
        val raw = repository.generateFeatureText(
            systemPrompt,
            userText,
            maxTokens,
            feature = when (kind) {
                AiFeatureKind.OLD_NOTE -> AiUsageFeature.OLD_NOTE
                AiFeatureKind.MONTHLY_REVIEW -> AiUsageFeature.MONTHLY_REVIEW
                AiFeatureKind.TODO_DIGEST -> AiUsageFeature.TODO_DIGEST
            },
        )
        val text = raw.trim()
            .removePrefix("```markdown").removePrefix("```")
            .removeSuffix("```").trim()
        if (text.length < 20) error("生成得太短，请再试一次")
        return AiFeatureResult(text = text, references = sampled.map { it.toReference() }, stats = stats)
    }

    private data class FeatureInput(
        val systemPrompt: String,
        val userText: String,
        val sampled: List<NoteShowBean>,
        val maxTokens: Int,
        val stats: AiHubStats,
    )

    /** 把抽样笔记拼成发送文本：日期 + 标题 + 标签（带 #）+ 正文截断。 */
    private fun notesTextOf(sampled: List<NoteShowBean>): String =
        sampled.joinToString("\n\n---\n\n") { bean ->
            val tags = bean.tagList.map { it.tag }.filter { it.isNotBlank() }
                .map { if (it.startsWith("#")) it else "#$it" }
                .distinct().joinToString(" ")
            buildString {
                append("【").append(formatDate(bean.note.createTime)).append("】")
                bean.note.noteTitle?.takeIf { it.isNotBlank() }?.let { append(it).append("\n") }
                if (tags.isNotBlank()) append(tags).append("\n")
                append(bean.note.content.trim().take(MAX_FEATURE_NOTE_CHARS))
            }
        }

    /** 把灵感功能结果存为新笔记（带 #AI 标签，与一封信/AI 回答存笔记口径一致）。 */
    suspend fun saveFeatureNote(title: String, text: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = "#AI\n\n# $title\n\n${text.trim()}"
                tagNoteRepo.insertOrUpdate(Note(content = content))
            }.isSuccess
        }

    /** 把生成的信存为新笔记（带 #AI 标签，与 AI 回答存笔记口径一致）。 */
    suspend fun saveYearLetter(text: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val body = text.trim()
            val content = "#AI\n\n# 写给过去一年自己的一封信\n\n$body"
            tagNoteRepo.insertOrUpdate(Note(content = content))
        }.isSuccess
    }

    private data class YearLetterInput(
        val stats: String,
        val notesText: String,
        val sampledCount: Int,
        val totalCount: Int,
        val monthCount: Int,
    )

    /** 去掉链接、图片、标签与待办行后剩余的实质文字长度，用于避开纯清单/纯链接。 */
    private fun insightMeaningLength(content: String): Int {
        val cleaned = content.lineSequence()
            .map { it.trim() }
            .filterNot { line ->
                line.contains("- [ ]") || line.contains("- [x]", ignoreCase = true) ||
                    line.contains("* [ ]") || line.contains("☐") || line.contains("☑")
            }
            .joinToString(" ")
            .replace(Regex("!\\[[^]]*]\\([^)]*\\)"), " ")
            .replace(Regex("https?://\\S+"), " ")
            .replace(Regex("#[^\\s#]+"), " ")
            .replace(Regex("[\\s>*_`~|\\[\\]()-]+"), "")
        return cleaned.length
    }

    private fun monthKey(time: Long): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(time)

    /**
     * 洞察文案能否走 AI：仅智谱 / DeepSeek 已填 Key 时走 AI，
     * 其余情况显示本地规则文案，不编造。
     */
    suspend fun hasApiKey(): Boolean =
        SharedPreferencesUtils.aiChannelReadyNow()

    private fun score(insight: AiInsight): Int = when (insight.type) {
        AiInsightType.FOLLOW_UP -> if (insight.important) 90 else 65
        AiInsightType.THEME -> if (insight.important) 85 else 60
        AiInsightType.HABIT -> 55
        AiInsightType.REUNION -> 45
    }

    private fun loadBeans(): List<NoteShowBean> =
        tagNoteRepo.queryAllNoteShowBeanList()
            .asSequence()
            .filter { !it.note.isDeleted && it.note.content.isNotBlank() }
            .filterNot { bean ->
                bean.tagList.any { it.tag.removePrefix("#").trim() == "AI" } ||
                    bean.note.content.trimStart().startsWith("#AI")
            }
            .sortedByDescending { it.note.createTime }
            .toList()

    private fun followUpCandidate(beans: List<NoteShowBean>): AiInsight? {
        val cutoff = System.currentTimeMillis() - 90 * DAY_MS
        val withTodos = beans.filter { it.note.createTime >= cutoff }
            .map { bean -> bean to countOpenTodos(bean.note.content) }
            .filter { it.second > 0 }
        if (withTodos.isEmpty()) return null
        val itemCount = withTodos.sumOf { it.second }
        val oldest = withTodos.minOf { it.first.note.createTime }
        val important = itemCount >= 3 ||
            System.currentTimeMillis() - oldest > 21 * DAY_MS
        return AiInsight(
            date = today(),
            type = AiInsightType.FOLLOW_UP,
            noteCount = withTodos.size,
            itemCount = itemCount,
            oldestTime = oldest,
            important = important,
            references = withTodos.take(3).map { it.first.toReference() },
        )
    }

    private fun themeCandidate(beans: List<NoteShowBean>): AiInsight? {
        val cutoff = System.currentTimeMillis() - 30 * DAY_MS
        val recent = beans.filter { it.note.createTime >= cutoff }
        val tagCounts = mutableMapOf<String, MutableList<NoteShowBean>>()
        recent.forEach { bean ->
            bean.tagList.map { it.tag }.filter { it.isNotBlank() }.distinct().forEach { raw ->
                val tag = if (raw.startsWith("#")) raw else "#$raw"
                tagCounts.getOrPut(tag) { mutableListOf() }.add(bean)
            }
        }
        val top = tagCounts.entries.maxByOrNull { it.value.size } ?: return null
        if (top.value.size < 3) return null
        return AiInsight(
            date = today(),
            type = AiInsightType.THEME,
            tag = top.key,
            noteCount = top.value.size,
            important = top.value.size >= 5,
            references = top.value.take(3).map { it.toReference() },
        )
    }

    private fun habitCandidate(beans: List<NoteShowBean>): AiInsight? {
        val cutoff = System.currentTimeMillis() - 30 * DAY_MS
        val recent = beans.filter { it.note.createTime >= cutoff }
        if (recent.size < 5) return null
        val byBucket = recent.groupBy { bucketOf(it.note.createTime) }
        val top = byBucket.entries.maxByOrNull { it.value.size } ?: return null
        if (top.value.size * 2 < recent.size) return null
        return AiInsight(
            date = today(),
            type = AiInsightType.HABIT,
            noteCount = top.value.size,
            itemCount = recent.size,
            bucket = top.key,
            important = top.value.size >= 8 && top.value.size * 5 >= recent.size * 3,
            references = top.value.take(3).map { it.toReference() },
        )
    }

    private fun reunionCandidate(beans: List<NoteShowBean>): AiInsight? {
        val now = System.currentTimeMillis()
        val old = beans.filter {
            now - it.note.createTime >= 180 * DAY_MS && it.note.content.trim().length >= 30
        }.ifEmpty {
            beans.filter {
                now - it.note.createTime >= 90 * DAY_MS && it.note.content.trim().length >= 30
            }
        }
        if (old.isEmpty()) return null
        // 按日期种子确定性抽取：同一天刷新不换篇，第二天换一篇。
        val picked = old[(today().hashCode().mod(old.size))]
        return AiInsight(
            date = today(),
            type = AiInsightType.REUNION,
            noteCount = 1,
            oldestTime = picked.note.createTime,
            important = false,
            references = listOf(picked.toReference()),
        )
    }

    private fun countOpenTodos(content: String): Int =
        content.lineSequence().count { line ->
            val text = line.trim()
            text.contains("- [ ]") || text.contains("* [ ]") ||
                text.contains("☐") || text.contains("TODO") || text.contains("待办")
        }

    private fun bucketOf(time: Long): Int {
        val hour = Calendar.getInstance().apply { timeInMillis = time }
            .get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> 0
            in 12..17 -> 1
            in 18..22 -> 2
            else -> 3
        }
    }

    private fun dayOfYear(): Int =
        Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

    private fun factsText(insight: AiInsight): String = when (insight.type) {
        AiInsightType.FOLLOW_UP ->
            "类型：值得跟进。近90天有${insight.noteCount}篇笔记含未完成待办，共${insight.itemCount}条，" +
                "最早一篇记于${formatDate(insight.oldestTime)}。"
        AiInsightType.THEME ->
            "类型：主题浮现。近30天标签${insight.tag}下有${insight.noteCount}篇笔记，是近期最常出现的主题。"
        AiInsightType.HABIT -> {
            val bucketName = listOf("早上", "下午", "晚上", "深夜")
                .getOrElse(insight.bucket) { "某个时段" }
            "类型：习惯发现。近30天共记录${insight.itemCount}篇，其中${insight.noteCount}篇记于$bucketName。"
        }
        AiInsightType.REUNION ->
            "类型：旧笔记重逢。引用笔记记于${formatDate(insight.oldestTime)}，是用户较早写下的一篇。"
    }

    private fun parseInsightText(raw: String): Pair<String, String>? {
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        val headline = lines.firstOrNull { it.startsWith("发现") }
            ?.replace(Regex("^发现[:：]\\s*"), "").orEmpty().trim()
            .ifBlank { lines.getOrNull(0).orEmpty() }
        val question = lines.firstOrNull { it.startsWith("反问") }
            ?.replace(Regex("^反问[:：]\\s*"), "").orEmpty().trim()
            .ifBlank { lines.getOrNull(1).orEmpty() }
        if (headline.isBlank() || question.isBlank()) return null
        if (headline.length > 120 || question.length > 120) return null
        return headline to question
    }

    private fun formatDate(time: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(time)

    private fun NoteShowBean.toReference(): NoteReference {
        val body = note.content.replace(Regex("\\s+"), " ").trim()
        val title = note.noteTitle?.takeIf { it.isNotBlank() }
            ?: body.lineSequence().firstOrNull { it.isNotBlank() }
                ?.trim()?.trimStart('#')?.trim()?.take(40)
            ?: ""
        return NoteReference(
            noteId = note.noteId,
            title = title,
            createTime = note.createTime,
            tags = tagList.map { it.tag }.filter { it.isNotBlank() }
                .map { if (it.startsWith("#")) it else "#$it" }
                .distinct().take(3),
            excerpt = body.take(300),
        )
    }

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
        const val MIN_NOTES = 3
        const val MAX_DEEP_NOTE_CHARS = 320
        const val MAX_FEATURE_NOTE_CHARS = 700
        const val MAX_YEAR_NOTES_PER_MONTH = 4
        const val MAX_YEAR_NOTE_CHARS = 420
    }
}

data class AiInsightUiState(
    val insight: AiInsight? = null,
    val frequency: AiInsightFrequency = AiInsightFrequency.DAILY,
    val deepInsight: DeepAiInsight? = null,
    val deepInsightLoading: Boolean = false,
    val deepInsightError: String? = null,
    /** 当前所选时间段的本地统计（信封场景篇数/碎片）；null 表示尚未读完。 */
    val insightRangeInfo: AiInsightRangeInfo? = null,
    val yearLetter: YearLetter? = null,
    val yearLetterLoading: Boolean = false,
    val yearLetterError: String? = null,
    val yearLetterSaved: Boolean = false,
    /** 入口页卡片动态徽章统计；null 表示尚未读完本地笔记。 */
    val hubStats: AiHubStats? = null,
)

/**
 * 洞察卡状态：频率/关闭/「不感兴趣」当天不再推/每日缓存都在这里收口。
 * 无 Key、未开启薪火走不到这里（首屏守卫）、请求失败时显示本地规则文案；
 * 素材不足或频率关闭时 insight 为 null，卡片整张不显示。
 */
@HiltViewModel
class AiInsightViewModel @Inject constructor(
    private val engine: AiInsightEngine,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiInsightUiState())
    val uiState: StateFlow<AiInsightUiState> = _uiState.asStateFlow()

    private var prefs: AiInsightPrefs? = null
    private var refreshJob: Job? = null
    private var deepInsightJob: Job? = null
    private var yearLetterJob: Job? = null
    /** 已处理过的 (日期, 频率, 关闭日期, 缓存日期) 组合，避免 prefs 流重复触发请求。 */
    private var handledKey: String? = null

    init {
        refreshHubStats()
        viewModelScope.launch {
            AiInsightStore.prefs.collect { stored ->
                prefs = stored
                _uiState.value = _uiState.value.copy(frequency = stored.frequency)
                refresh()
            }
        }
    }

    /** 入口页每次进入刷新四卡徽章（本地统计，无网络）。 */
    fun refreshHubStats() {
        viewModelScope.launch {
            runCatching { engine.hubStats() }.onSuccess { stats ->
                _uiState.value = _uiState.value.copy(hubStats = stats)
            }
        }
    }

    fun setFrequency(frequency: AiInsightFrequency) {
        viewModelScope.launch { AiInsightStore.setFrequency(frequency) }
    }

    /** 「不感兴趣」：收起卡片且当天不再推（持久化日期）。 */
    fun dismissToday() {
        _uiState.value = _uiState.value.copy(insight = null)
        viewModelScope.launch { AiInsightStore.dismissToday(engine.today()) }
    }

    /** 切换洞察时间段时刷新本地统计（总篇数/标签碎片），不发请求。 */
    fun loadInsightRangeInfo(range: AiInsightRange) {
        viewModelScope.launch {
            runCatching { engine.insightRangeInfo(range) }.onSuccess { info ->
                if (_uiState.value.insightRangeInfo?.range != range ||
                    _uiState.value.insightRangeInfo != info
                ) {
                    _uiState.value = _uiState.value.copy(insightRangeInfo = info)
                }
            }
        }
    }

    /** 点击「开始洞察」/「换一条」时按所选时间段重新抽样生成深度报告；不并发请求。 */
    fun generateDeepInsight(range: AiInsightRange) {
        if (deepInsightJob?.isActive == true) return
        _uiState.value = _uiState.value.copy(
            deepInsight = null,
            deepInsightLoading = true,
            deepInsightError = null,
        )
        deepInsightJob = viewModelScope.launch {
            try {
                val result = engine.generateDeepInsight(range)
                _uiState.value = _uiState.value.copy(
                    deepInsight = result,
                    deepInsightLoading = false,
                    deepInsightError = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _uiState.value = _uiState.value.copy(
                    deepInsightLoading = false,
                    deepInsightError = t.message?.takeIf { it.isNotBlank() }
                        ?: "AI 洞察生成失败，请稍后重试",
                )
            }
        }
    }

    /** 离开洞察页时取消未完成请求并清掉本次报告，下次进页回到信封待开启。 */
    fun clearDeepInsight() {
        deepInsightJob?.cancel()
        deepInsightJob = null
        _uiState.value = _uiState.value.copy(
            deepInsight = null,
            deepInsightLoading = false,
            deepInsightError = null,
        )
    }

    /** 点击「一封信」/「重新写」时按月抽样全年笔记生成；重复点击不并发请求。 */
    fun generateYearLetter() {
        if (yearLetterJob?.isActive == true) return
        _uiState.value = _uiState.value.copy(
            yearLetter = null,
            yearLetterLoading = true,
            yearLetterError = null,
            yearLetterSaved = false,
        )
        yearLetterJob = viewModelScope.launch {
            try {
                val result = engine.generateYearLetter()
                _uiState.value = _uiState.value.copy(
                    yearLetter = result,
                    yearLetterLoading = false,
                    yearLetterError = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _uiState.value = _uiState.value.copy(
                    yearLetterLoading = false,
                    yearLetterError = t.message?.takeIf { it.isNotBlank() }
                        ?: "这封信生成失败，请稍后重试",
                )
            }
        }
    }

    /** 关闭信件弹窗时取消未完成请求并清掉本次结果。 */
    fun clearYearLetter() {
        yearLetterJob?.cancel()
        yearLetterJob = null
        _uiState.value = _uiState.value.copy(
            yearLetter = null,
            yearLetterLoading = false,
            yearLetterError = null,
            yearLetterSaved = false,
        )
    }

    /** 把信存为笔记；成功后按钮变「已存为笔记」防重复存。 */
    fun saveYearLetter(onResult: (Boolean) -> Unit) {
        val letter = _uiState.value.yearLetter ?: run { onResult(false); return }
        if (_uiState.value.yearLetterSaved) { onResult(true); return }
        viewModelScope.launch {
            val saved = engine.saveYearLetter(letter.text)
            if (saved) _uiState.value = _uiState.value.copy(yearLetterSaved = true)
            onResult(saved)
        }
    }

    /** 首屏进入/Key 配置变化时调用；同一天同状态不重复请求。 */
    fun refresh(force: Boolean = false) {
        val stored = prefs ?: return
        val today = engine.today()
        val key = "$today|${stored.frequency}|${stored.dismissedDate}|${stored.cached?.date}|${stored.failedDate}"
        if (!force && key == handledKey) return
        // 外部强制刷新（Key 刚配置）不打断正在进行的生成，避免重复请求扣费
        if (force && refreshJob?.isActive == true) return
        handledKey = key
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val insight = resolveInsight(stored, today)
            // 解析期间设置可能已变，只接受与当前 prefs 一致的结果
            if (prefs == stored) {
                _uiState.value = _uiState.value.copy(insight = insight)
            }
        }
    }

    private suspend fun resolveInsight(stored: AiInsightPrefs, today: String): AiInsight? {
        if (stored.frequency == AiInsightFrequency.OFF) return null
        if (stored.dismissedDate == today) return null
        stored.cached?.takeIf { it.date == today }?.let { cached ->
            if (stored.frequency == AiInsightFrequency.IMPORTANT_ONLY && !cached.important) {
                return null
            }
            engine.validateCached(cached)?.let { return it }
        }
        val candidate = engine.pickCandidate(stored.frequency) ?: return null
        if (!engine.hasApiKey() || stored.failedDate == today) {
            return candidate
        }
        return try {
            engine.enrichWithAi(candidate).also { AiInsightStore.cache(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            AiInsightStore.markFailed(today)
            candidate
        }
    }
}

data class AiFeatureUiState(
    val result: AiFeatureResult? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

/** 灵感功能结果页状态：进页生成一次，可换一条/重试，可存为笔记；离开取消未完成请求。 */
@HiltViewModel
class AiFeatureViewModel @Inject constructor(
    private val engine: AiInsightEngine,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiFeatureUiState())
    val uiState: StateFlow<AiFeatureUiState> = _uiState.asStateFlow()

    private var job: Job? = null
    private var kind: AiFeatureKind? = null

    fun generate(kind: AiFeatureKind) {
        if (job?.isActive == true) return
        this.kind = kind
        _uiState.value = AiFeatureUiState(loading = true)
        job = viewModelScope.launch {
            try {
                val result = engine.generateFeature(kind)
                _uiState.value = AiFeatureUiState(result = result)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _uiState.value = AiFeatureUiState(
                    error = t.message?.takeIf { it.isNotBlank() } ?: "生成失败，请稍后重试",
                )
            }
        }
    }

    fun regenerate() {
        kind?.let { generate(it) }
    }

    fun save(title: String, onResult: (Boolean) -> Unit) {
        val result = _uiState.value.result ?: run { onResult(false); return }
        if (_uiState.value.saved) { onResult(true); return }
        viewModelScope.launch {
            val saved = engine.saveFeatureNote(title, result.text)
            if (saved) _uiState.value = _uiState.value.copy(saved = true)
            onResult(saved)
        }
    }

    override fun onCleared() {
        job?.cancel()
        super.onCleared()
    }
}
