package com.ldlywt.note.ai

import java.time.LocalDate
import java.time.ZoneId

/**
 * 从用户提问里解析出的参考范围：默认全部笔记，
 * 只有输入明确提到时间（最近7天 / 一个月 / 半年 / 本月 / 去年…）
 * 或标签（#工作 / 工作标签…）时才收窄。不弹框让用户选范围。
 *
 * [startMillis]/[endMillis] 为创建时间区间 [start, end)，null 表示不限制；
 * [tags] 为命中的标签名（带 #，父标签含子标签，匹配口径见 ViewModel）；
 * [label] 供消息来源行与发给 AI 的上下文说明展示，如「最近7天 · #工作」。
 */
data class AiScopeIntent(
    val startMillis: Long? = null,
    val endMillis: Long? = null,
    val tags: List<String> = emptyList(),
    val label: String = "全部笔记",
) {
    /** 是否收窄过范围（没收窄 = 全部笔记）。 */
    val isNarrowed: Boolean get() = startMillis != null || endMillis != null || tags.isNotEmpty()
}

object AiScopeIntentParser {

    private const val DAY_MS = 24L * 60 * 60 * 1000

    /**
     * 解析 [input] 的范围意图。[availableTags] 为现有标签名（带或不带 # 均可），
     * 只认真实存在的标签，避免把普通词误判成标签范围。
     */
    fun parse(
        input: String,
        availableTags: Collection<String>,
        nowMillis: Long = System.currentTimeMillis(),
    ): AiScopeIntent {
        val text = input.trim()
        if (text.isEmpty()) return AiScopeIntent()
        val tags = parseTags(text, availableTags)
        val time = parseTime(text, nowMillis)
        val labelParts = buildList {
            if (time != null) add(time.label)
            addAll(tags)
        }
        return AiScopeIntent(
            startMillis = time?.startMillis,
            endMillis = time?.endMillis,
            tags = tags,
            label = if (labelParts.isEmpty()) "全部笔记" else labelParts.joinToString(" · "),
        )
    }

    private data class TimeScope(val startMillis: Long?, val endMillis: Long?, val label: String)

    /**
     * 多范围对比（「对比最近7天和上个月」「今年和去年有什么变化」）：
     * 按连接词拆段逐段解析，命中两个以上范围时取并集区间，
     * 不能只取先命中的一边。非对比句走单范围解析，避免顺带提到的
     * 时间词（如「昨天说要总结最近一个月」）把范围撑大。
     */
    private fun parseTime(text: String, nowMillis: Long): TimeScope? {
        val contrastWords = listOf(
            "对比", "對比", "比较", "比較", "相比", "区别", "區別", "变化", "變化",
            "versus", " vs ", " vs.", "difference between", "compare",
        )
        if (contrastWords.any { it in text.lowercase() }) {
            val segments = text.split(
                Regex("""对比|對比|比较|比較|相比|和|與|与|跟|、|，|,|versus| vs\.? """, RegexOption.IGNORE_CASE),
            )
            val scopes = segments
                .mapNotNull { parseTimeSingle(it.trim(), nowMillis) }
                .distinctBy { it.label }
            if (scopes.size >= 2) {
                return TimeScope(
                    startMillis = scopes.mapNotNull { it.startMillis }.minOrNull(),
                    // 任一范围到现在（end 为 null）则并集也到现在
                    endMillis = if (scopes.any { it.endMillis == null }) {
                        null
                    } else {
                        scopes.mapNotNull { it.endMillis }.maxOrNull()
                    },
                    label = scopes.joinToString(" + ") { it.label },
                )
            }
        }
        return parseTimeSingle(text, nowMillis)
    }

    private fun parseTimeSingle(text: String, nowMillis: Long): TimeScope? {
        val lower = text.lowercase()
        // 明确说全部/所有：不收窄（哪怕同句还提了别的时间词，以全部为准）
        if (listOf("全部笔记", "全部筆記", "所有笔记", "所有筆記", "全部的笔记", "全部的筆記", "所有的笔记", "所有的筆記", "不限时间", "不限時間", "all notes", "all my notes")
                .any { it in lower }
        ) {
            return null
        }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun dayStart(date: LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()
        fun lastDays(days: Long, label: String) =
            TimeScope(nowMillis - days * DAY_MS, null, label)

        // 「最近/近 N 天|周|个月|年」与「N 天|个月内」，N 支持阿拉伯数字与中文数字
        Regex("""(?:最近|近|过去|過去|前)\s*([0-9]+|[一二两兩三四五六七八九十百]+)\s*(天|日|週|周|星期|個月|个月|月|年)""")
            .find(text)?.let { match ->
                val amount = parseAmount(match.groupValues[1]) ?: return@let
                if (amount <= 0) return@let
                val unit = match.groupValues[2]
                val days = when (unit) {
                    "天", "日" -> amount
                    "週", "周", "星期" -> amount * 7
                    "個月", "个月", "月" -> amount * 30
                    else -> amount * 365
                }
                val label = when {
                    days == 7L -> "最近7天"
                    days == 30L -> "最近一个月"
                    days == 90L -> "最近三个月"
                    days == 180L -> "最近半年"
                    days == 365L -> "最近一年"
                    else -> "最近${amount}$unit"
                }
                return lastDays(days, label)
            }
        Regex("""([0-9]+|[一二两兩三四五六七八九十百]+)\s*(天|日|個月|个月|月)(?:内|內)""")
            .find(text)?.let { match ->
                val amount = parseAmount(match.groupValues[1]) ?: return@let
                if (amount <= 0) return@let
                val unit = match.groupValues[2]
                val days = if (unit == "個月" || unit == "个月" || unit == "月") amount * 30 else amount
                return lastDays(days, "最近${amount}$unit")
            }
        // 裸说法：「总结一个月的笔记 / 7天笔记 / 三个月的记录」，
        // 时长后直接跟笔记类名词时按最近该时长理解
        Regex("""([0-9]+|[一二两兩三四五六七八九十百]+)\s*(天|日|週|周|星期|個月|个月|月|年)(?:的)?(?:笔记|筆記|记录|記錄|内容|內容|日记|日記)""")
            .find(text)?.let { match ->
                val amount = parseAmount(match.groupValues[1]) ?: return@let
                if (amount <= 0) return@let
                val unit = match.groupValues[2]
                val days = when (unit) {
                    "天", "日" -> amount
                    "週", "周", "星期" -> amount * 7
                    "個月", "个月", "月" -> amount * 30
                    else -> amount * 365
                }
                val label = when {
                    days == 7L -> "最近7天"
                    days == 30L -> "最近一个月"
                    days == 90L -> "最近三个月"
                    days == 180L -> "最近半年"
                    days == 365L -> "最近一年"
                    else -> "最近${amount}$unit"
                }
                return lastDays(days, label)
            }
        // English: last/past N days|weeks|months|years
        Regex("""(?:last|past)\s+([0-9]+)\s+(day|week|month|year)s?""").find(lower)?.let { match ->
            val amount = match.groupValues[1].toLongOrNull() ?: return@let
            if (amount <= 0) return@let
            val days = when (match.groupValues[2]) {
                "day" -> amount
                "week" -> amount * 7
                "month" -> amount * 30
                else -> amount * 365
            }
            return lastDays(days, "最近${days}天")
        }

        // 裸「一个月 / 一周」（总结一个月的笔记已在上面命中，这里兜底无名词跟随的说法）；
        // 负向回顾避免「十一个月 / 十一周」被截成一个月/一周
        if (Regex("""(?<![0-9一二两兩三四五六七八九十百下])(?:一个月|一個月)""").containsMatchIn(text)) {
            return lastDays(30, "最近一个月")
        }
        // 「上一周/下一周」不走裸一周，留给下面固定说法按上周区间处理
        if (Regex("""(?<![0-9一二两兩三四五六七八九十百上下])(?:一周|一週)""").containsMatchIn(text)) {
            return lastDays(7, "最近7天")
        }

        // 固定说法（顺序：先长后短，避免「上个月」被「月」类规则抢先；此处均为整词包含）
        val fixed: List<Pair<List<String>, () -> TimeScope>> = listOf(
            listOf("前天") to {
                TimeScope(dayStart(today.minusDays(2)), dayStart(today.minusDays(1)), "前天")
            },
            listOf("昨天", "昨日", "yesterday") to {
                TimeScope(dayStart(today.minusDays(1)), dayStart(today), "昨天")
            },
            listOf("今天", "今日", "today") to {
                TimeScope(dayStart(today), null, "今天")
            },
            listOf("上周", "上週", "上个星期", "上個星期", "上一周", "上一週", "last week") to {
                TimeScope(nowMillis - 14 * DAY_MS, nowMillis - 7 * DAY_MS, "上周")
            },
            listOf("本周", "本週", "这周", "這週", "这一周", "這一週", "本星期", "这个星期", "這個星期", "最近一周", "最近一週", "近一周", "近一週", "一周内", "一週內", "this week") to {
                lastDays(7, "最近7天")
            },
            listOf("上个月", "上個月", "上月", "last month") to {
                val first = today.withDayOfMonth(1)
                TimeScope(dayStart(first.minusMonths(1)), dayStart(first), "上个月")
            },
            listOf("本月", "这个月", "這個月", "当月", "當月", "this month") to {
                TimeScope(dayStart(today.withDayOfMonth(1)), null, "本月")
            },
            listOf("最近一个月", "最近一個月", "近一个月", "近一個月", "一个月内", "一個月內", "最近一月", "近一月") to {
                lastDays(30, "最近一个月")
            },
            listOf("最近三个月", "最近三個月", "近三个月", "近三個月", "三个月内", "三個月內", "最近3个月", "最近3個月", "近3个月", "近3個月") to {
                lastDays(90, "最近三个月")
            },
            listOf("半个月", "半個月", "半月内", "半月內") to {
                lastDays(15, "最近半个月")
            },
            listOf("半年", "六个月", "六個月", "6个月", "6個月", "half year") to {
                lastDays(180, "最近半年")
            },
            listOf(
                "前几天", "前幾天", "这几天", "這幾天", "近几天", "近幾天",
                "最近几天", "最近幾天", "last few days", "past few days",
            ) to {
                lastDays(7, "最近几天")
            },
            listOf("去年", "last year") to {
                val first = LocalDate.of(today.year - 1, 1, 1)
                TimeScope(dayStart(first), dayStart(first.plusYears(1)), "去年")
            },
            listOf("今年", "本年", "this year") to {
                TimeScope(dayStart(LocalDate.of(today.year, 1, 1)), null, "今年")
            },
            listOf("最近一年", "近一年", "一年内", "一年內", "最近1年", "近1年") to {
                lastDays(365, "最近一年")
            },
            // 只说「最近/近期」：按最近一个月理解（与原预设「我最近最关注什么」口径一致）
            listOf("最近", "近期", "近来", "近來", "recently", "lately") to {
                lastDays(30, "最近一个月")
            },
        )
        for ((keywords, scope) in fixed) {
            if (keywords.any { it in lower }) return scope()
        }
        return null
    }

    /** 中文/阿拉伯数字转 Long（支持到百位，如十五、二十、三十五）；解析不了返回 null。 */
    private fun parseAmount(raw: String): Long? {
        raw.toLongOrNull()?.let { return it }
        val digits = mapOf(
            '一' to 1L, '二' to 2L, '两' to 2L, '兩' to 2L, '三' to 3L, '四' to 4L,
            '五' to 5L, '六' to 6L, '七' to 7L, '八' to 8L, '九' to 9L,
        )
        var result = 0L
        var current = 0L
        for (ch in raw) {
            when {
                ch in digits -> current = digits.getValue(ch)
                ch == '十' -> {
                    result += (if (current == 0L) 1L else current) * 10
                    current = 0
                }
                ch == '百' -> {
                    result += (if (current == 0L) 1L else current) * 100
                    current = 0
                }
                else -> return null
            }
        }
        return (result + current).takeIf { it > 0 }
    }

    /**
     * 标签意图：只认真实存在的标签，且要有明确标记——
     * 输入里写 #标签、「标签」二字紧邻标签名（工作标签 / 标签工作 / 标签为工作），
     * 或标签名被引号包住。普通句子里顺带出现的同名词不收窄，避免误判。
     */
    private fun parseTags(text: String, availableTags: Collection<String>): List<String> {
        if (availableTags.isEmpty()) return emptyList()
        val normalized = availableTags
            .map { it.trim().removePrefix("#").trim().trim('/') }
            .filter { it.isNotBlank() }
            .flatMap { tag ->
                // 祖先标签也作候选：只有 #工作/项目 时问「#工作」也要能收窄，
                // ViewModel 的父标签匹配会把子标签笔记一并纳入
                val parts = tag.split('/').filter { it.isNotBlank() }
                parts.indices.map { i -> parts.subList(0, i + 1).joinToString("/") }
            }
            .distinct()
            // 长标签优先，避免 #工作/项目 只命中父标签 #工作 后重复计入
            .sortedByDescending { it.length }
        val matched = mutableListOf<String>()
        for (tag in normalized) {
            if (matched.any { tag == it.removePrefix("#") || tag.startsWith(it.removePrefix("#") + "/") }) {
                continue
            }
            // #标签 后不能紧跟 / 或文字，避免 #工作/项目、#工作笔记 误命中父标签 #工作
            val explicit = Regex("#" + Regex.escape(tag) + """(?![\w/\u4e00-\u9fa5])""")
                .containsMatchIn(text)
            val adjacent = listOf(
                "${tag}标签", "${tag}標籤", "标签$tag", "標籤$tag", "标签为$tag", "標籤為$tag", "标签是$tag", "標籤是$tag", "标签：$tag", "標籤：$tag", "标签:$tag", "標籤:$tag",
                "「$tag」", "『$tag』", "\"$tag\"", "“$tag”",
            ).any { it in text }
            if (explicit || adjacent) {
                matched += "#$tag"
            }
        }
        return matched
    }
}
