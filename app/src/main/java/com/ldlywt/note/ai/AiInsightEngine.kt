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

/** 洞察本地持久化：频率、「不感兴趣」日期、当日 AI 洞察缓存、失败尝试日期。 */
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

    /**
     * 洞察文案能否走 AI：洞察是打开 AI 页时自动生成的，不占用体验通道
     * 45 秒限速与每日次数（留给用户主动提问），故仅智谱 / DeepSeek 已填 Key 时走 AI，
     * 其余情况显示本地规则文案，不编造。
     */
    suspend fun hasApiKey(): Boolean =
        SharedPreferencesUtils.aiChannelNow() != AiChannel.POLLINATIONS &&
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
    }
}

data class AiInsightUiState(
    val insight: AiInsight? = null,
    val frequency: AiInsightFrequency = AiInsightFrequency.DAILY,
)

/**
 * 洞察卡状态：频率/关闭/「不感兴趣」当天不再推/每日缓存都在这里收口。
 * 无 Key / 体验通道、未开启薪火走不到这里（首屏守卫）、请求失败时显示本地规则文案；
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
    /** 已处理过的 (日期, 频率, 关闭日期, 缓存日期) 组合，避免 prefs 流重复触发请求。 */
    private var handledKey: String? = null

    init {
        viewModelScope.launch {
            AiInsightStore.prefs.collect { stored ->
                prefs = stored
                _uiState.value = _uiState.value.copy(frequency = stored.frequency)
                refresh()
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
