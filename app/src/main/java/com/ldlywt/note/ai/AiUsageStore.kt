package com.ldlywt.note.ai

import android.content.Context
import com.ldlywt.note.App
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import java.util.TimeZone

/**
 * AI token 用量逐笔记录（只存本机，不改 Room schema、不参与任何备份/同步）。
 *
 * - 每次 AI 调用读响应 usage 字段落一笔：时间 / 通道 / 模型 / 功能 /
 *   输入 / 输出 / 缓存命中 token；拿不到 usage 的调用不记、不编造数字。
 * - 花费按 DeepSeek Flash 官方单价逐笔估算（见 [AiUsagePricing]），
 *   智谱免费通道只记量、花费用恒为 0。
 * - 本地 JSON（SharedPreferences）存储，损坏时兜底为空，不崩溃；
 *   最多保留最近 [MAX_RECORDS] 笔且不超过 [RETENTION_DAYS] 天。
 */
@Serializable
data class AiUsageRecord(
    val time: Long,
    /** 通道：[AiChannel.name]。 */
    val channel: String,
    val model: String,
    /** 功能 key，见 [AiUsageFeature]。 */
    val feature: String,
    val promptTokens: Long,
    val completionTokens: Long,
    /** 输入中缓存命中的 token（DeepSeek prompt_cache_hit_tokens 等），无则 0。 */
    val cacheHitTokens: Long = 0,
) {
    val totalTokens: Long get() = promptTokens + completionTokens

    /** 本笔估算花费（人民币元）；智谱免费通道恒为 0。 */
    val costYuan: Double
        get() = if (channel == AiChannel.DEEPSEEK.name) {
            AiUsagePricing.deepSeekCostYuan(time, promptTokens, cacheHitTokens, completionTokens)
        } else {
            0.0
        }
}

/** 功能归类 key：统计页按此分组展示，未知 key 归「其他」。 */
object AiUsageFeature {
    const val CHAT = "chat"
    const val SUMMARY = "summary"
    const val INSIGHT = "insight"
    const val DEEP_INSIGHT = "deep_insight"
    const val YEAR_LETTER = "year_letter"
    const val TAG = "tag"
    const val OLD_NOTE = "old_note"
    const val MONTHLY_REVIEW = "monthly_review"
    const val TODO_DIGEST = "todo_digest"
    const val IMAGE_CARD = "image_card"
    const val SEMANTIC = "semantic"
    const val TEST = "test"
    const val OTHER = "other"

    /** Skill 功能 key 前缀：skill:<slug>，与 AiSkillId.slug 对应。 */
    fun skill(slug: String): String = "skill:$slug"
}

/**
 * DeepSeek Flash 官方单价（人民币 / 百万 token，2026-12 核对官方定价页）：
 * 非高峰 缓存命中 ¥0.02 / 未命中 ¥1 / 输出 ¥4；高峰翻倍。
 * 高峰时段：周一至周五 UTC 01:00–04:00、06:00–10:00
 * （北京时间 09:00–12:00、14:00–18:00），中国法定节假日全天非高峰
 * （本地无节假日表，节假日按高峰估算，结果为估算值、仅供参考）。
 */
object AiUsagePricing {
    private const val OFF_PEAK_CACHE_HIT = 0.02
    private const val OFF_PEAK_CACHE_MISS = 1.0
    private const val OFF_PEAK_OUTPUT = 4.0

    fun isPeak(timeMillis: Long): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = timeMillis
        }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        if (day == Calendar.SATURDAY || day == Calendar.SUNDAY) return false
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour in 1..3 || hour in 6..9
    }

    fun deepSeekCostYuan(
        timeMillis: Long,
        promptTokens: Long,
        cacheHitTokens: Long,
        completionTokens: Long,
    ): Double {
        val hit = cacheHitTokens.coerceIn(0, promptTokens.coerceAtLeast(0))
        val miss = (promptTokens - hit).coerceAtLeast(0)
        val factor = if (isPeak(timeMillis)) 2.0 else 1.0
        return factor * (
            hit * OFF_PEAK_CACHE_HIT +
                miss * OFF_PEAK_CACHE_MISS +
                completionTokens.coerceAtLeast(0) * OFF_PEAK_OUTPUT
            ) / 1_000_000.0
    }
}

object AiUsageStore {
    private const val PREFS = "ai_usage_store"
    private const val KEY_RECORDS = "records"
    private const val MAX_RECORDS = 5000
    private const val RETENTION_DAYS = 180L

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()

    /** 数据版本：记录/清空后递增，UI 订阅后重读聚合。 */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun prefs() = App.instance.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun records(): List<AiUsageRecord> = synchronized(lock) { readLocked() }

    private fun readLocked(): List<AiUsageRecord> {
        val raw = prefs().getString(KEY_RECORDS, null) ?: return emptyList()
        // 损坏兜底：解析失败当空处理，不崩溃、不把坏数据带进统计
        return runCatching { json.decodeFromString<List<AiUsageRecord>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun writeLocked(records: List<AiUsageRecord>) {
        runCatching {
            prefs().edit().putString(KEY_RECORDS, json.encodeToString(records)).apply()
        }
        _version.value += 1
    }

    /** 落一笔用量；token 全为 0 视为无 usage，不记。 */
    fun record(
        channel: AiChannel,
        model: String,
        feature: String,
        promptTokens: Long,
        completionTokens: Long,
        cacheHitTokens: Long = 0,
        time: Long = System.currentTimeMillis(),
    ) {
        if (promptTokens <= 0 && completionTokens <= 0) return
        synchronized(lock) {
            val cutoff = time - RETENTION_DAYS * 24 * 60 * 60 * 1000
            val next = (readLocked() + AiUsageRecord(
                time = time,
                channel = channel.name,
                model = model,
                feature = feature,
                promptTokens = promptTokens.coerceAtLeast(0),
                completionTokens = completionTokens.coerceAtLeast(0),
                cacheHitTokens = cacheHitTokens.coerceAtLeast(0),
            )).filter { it.time >= cutoff }
                .sortedBy { it.time }
                .takeLast(MAX_RECORDS)
            writeLocked(next)
        }
    }

    fun clear() {
        synchronized(lock) {
            prefs().edit().remove(KEY_RECORDS).apply()
            _version.value += 1
        }
    }
}
