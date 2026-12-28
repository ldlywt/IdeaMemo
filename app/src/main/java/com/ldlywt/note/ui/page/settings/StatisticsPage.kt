package com.ldlywt.note.ui.page.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.AnimatedCountText
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.TopicUtils
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

private enum class PeriodMode { MONTH, YEAR, ALL }

private data class StatBar(
    val label: String,
    val count: Int,
    val isCurrent: Boolean,
    val isFuture: Boolean,
    val isWeekend: Boolean = false,
)

private data class TrendPoint(val label: String, val count: Int)

/** 标签词云一项：[rawTag] 为库中原值（跳转 TagDetail 用），[displayTag] 为去 # 的展示名。 */
private data class TagStat(val rawTag: String, val displayTag: String, val count: Int)

private data class HeatDay(val date: LocalDate, val count: Int, val isFuture: Boolean, val isToday: Boolean)

/** 你的纪录：全部时间口径，不随本月/本年/全部切换（卡片上以「全部」徽章标明）。 */
private data class Records(
    val peakDayCount: Int,
    val peakDayText: String?,
    val longestStreak: Int,
    val longestNoteChars: Int,
    val longestNoteText: String?,
    val busiestMonthText: String?,
    val busiestMonthCount: Int,
)

private data class PeriodStats(
    val noteCount: Int,
    val activeDays: Int,
    val tagCount: Int,
    /** 环比百分比；上一周期为 0 篇时无法计算，为 null（不显示徽章、不编造）。 */
    val deltaPercent: Int?,
    val sinceText: String,
    val updatedAt: String,
    val bars: List<StatBar>,
    val barTotal: Int,
    val barAvg: Float,
    val trend: List<TrendPoint>,
    val trendRangeLabel: String,
    val topTags: List<TagStat>,
    /** 全部标签出现次数总和（同一笔记内同标签只计一次），作标签占比分母。 */
    val tagOccurrenceTotal: Int,
    /** 本期字数：标题 + 正文长度，与回顾页口径一致。 */
    val totalChars: Int,
    /** 当前连续记录天数（全部时间，今天未记则从昨天起数，与抽屉口径一致）。 */
    val currentStreak: Int,
    /** 本期已走过的天数（本月至今 / 本年至今 / 首次记录至今），作活跃率分母。 */
    val periodDays: Int,
    /** 本期最活跃星期（1=周一 … 7=周日）及篇数；本期无记录为 null。 */
    val peakWeekday: Pair<Int, Int>?,
    /** 本期四个时段篇数：凌晨 0–6 / 上午 6–12 / 下午 12–18 / 晚上 18–24。 */
    val slotCounts: List<Int>,
    /** 记录构成（每篇只计一次）：纯文字 / 影像 / 语音 / 其他附件。 */
    val composition: List<Int>,
    /** 近 26 周热力图：26 列周 × 7 行（周一至周日），固定窗口不随周期切换。 */
    val heatWeeks: List<List<HeatDay>>,
    val heatNoteCount: Int,
    val heatActiveDays: Int,
    val records: Records,
)

private data class StatsPalette(
    /** 强调色跟随用户主题（LocalAppPalette.primary），禁止写死绿/橙。 */
    val brand: Color,
    val muted: Color,
    val soft: Color,
    val onBrand: Color,
    val track: Color,
    /** 热力图 4 级色阶，跟随主题（LocalAppPalette.heat）。 */
    val heat: List<Color>,
    val surface: Color,
    val pageBg: Color,
    val divider: Color,
    val text: Color,
    val subText: Color,
    val isDark: Boolean,
)

@Composable
private fun rememberStatsPalette(): StatsPalette {
    val appPalette = LocalAppPalette.current
    val dark = appPalette.isDark
    return StatsPalette(
        brand = appPalette.primary,
        muted = appPalette.muted,
        soft = appPalette.soft,
        onBrand = appPalette.onStrong,
        track = appPalette.track,
        heat = appPalette.heat,
        // 白卡圆角随密度 token；深色走主题次级底
        surface = if (dark) SaltTheme.colors.subBackground else Color.White,
        pageBg = SaltTheme.colors.background,
        divider = SaltTheme.colors.subText.copy(alpha = if (dark) 0.14f else 0.10f),
        text = SaltTheme.colors.text,
        subText = SaltTheme.colors.subText,
        isDark = dark,
    )
}

/**
 * 语义分色固定色组（明暗适配，与抽屉/AI 页同源色值）：
 * 湖蓝 / 青 / 金 / 紫 / 粉，用于叙事卡、词云与构成图分色；
 * 主强调仍跟随 LocalAppPalette，不被这组颜色替代。
 */
private fun statsSemanticColors(isDark: Boolean): List<Color> = if (isDark) {
    listOf(
        Color(0xFF5AB0E6),
        Color(0xFF3CC9D1),
        Color(0xFFF2C14E),
        Color(0xFFA986FF),
        Color(0xFFF29BC0),
    )
} else {
    listOf(
        Color(0xFF1E7FB8),
        Color(0xFF0E8E96),
        Color(0xFFB97A0F),
        Color(0xFF7B4FD6),
        Color(0xFFD64B7D),
    )
}

/** 环比下降的语义色（明暗适配）。 */
private fun statsNegativeColor(isDark: Boolean): Color =
    if (isDark) Color(0xFFD98E8E) else Color(0xFFA85D5D)

/**
 * 洞察页（原统计页改版）：记录画像 → 三张叙事卡 → 记录趋势 → 近 26 周热力图 →
 * #标签词云 → 记录构成 → 时段分布 → 你的纪录。
 * 画像/叙事/趋势/词云/构成/时段随本月/本年/全部切换；热力图固定近 26 周、
 * 纪录为全部时间，均在卡片徽章上标明口径。全部数字来自本地真实笔记，不编造。
 * 路由仍为 Screen.Statistics，仅 UI 文案改「洞察」，避免导航大改。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun StatisticsPage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val noteState = LocalMemosState.current
    val memos = noteState.notes
    val context = LocalContext.current
    var periodMode by remember { mutableStateOf(PeriodMode.MONTH) }
    val stats = remember(memos, periodMode) {
        buildPeriodStats(memos, periodMode) { month ->
            context.getString(R.string.insight_month_label, month)
        }
    }
    val palette = rememberStatsPalette()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.sectionGap, vertical = tokens.sectionGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { navController.debouncedPopBackStack() },
                modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = palette.text,
                )
            }
            Spacer(Modifier.width(tokens.spaceXs))
            Text(
                text = stringResource(id = R.string.statistics),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            PeriodTabs(
                selected = periodMode,
                onSelect = { periodMode = it },
                palette = palette,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(tokens.spaceM),
            contentPadding = PaddingValues(horizontal = tokens.spaceL, vertical = tokens.spaceXs),
        ) {
            item { Box(modifier = Modifier.motionEnter(index = 0, kind = MotionEnterKind.Up, durationMs = Motion.Card)) { ProfileCard(stats = stats, periodMode = periodMode, palette = palette) } }
            item { Box(modifier = Modifier.motionEnter(index = 1, kind = MotionEnterKind.Up, durationMs = Motion.Card)) { NarrativeCards(stats = stats, palette = palette) } }
            item { Box(modifier = Modifier.motionEnter(index = 2, kind = MotionEnterKind.Up, durationMs = Motion.Card)) { TrendSectionCard(stats = stats, periodMode = periodMode, palette = palette) } }
            item { Box(modifier = Modifier.motionEnter(index = 3, kind = MotionEnterKind.Up, durationMs = Motion.Card)) { Heatmap26Card(stats = stats, palette = palette) } }
            item {
                TagCloudCard(
                    stats = stats,
                    palette = palette,
                    onTagClick = { rawTag -> navController.navigate(Screen.TagDetail(rawTag)) },
                )
            }
            item { CompositionCard(stats = stats, periodMode = periodMode, palette = palette) }
            item { TimeSlotCard(stats = stats, periodMode = periodMode, palette = palette) }
            item { RecordsCard(stats = stats, palette = palette) }
            item { Spacer(Modifier.height(tokens.spaceM)) }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 按所选时间范围聚合全部数据（真实计算；热力图与纪录另取固定窗口/全部时间）        */
/* -------------------------------------------------------------------------- */

private fun buildPeriodStats(
    memos: List<NoteShowBean>,
    mode: PeriodMode,
    monthLabel: (Int) -> String,
): PeriodStats {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val start = when (mode) {
        PeriodMode.MONTH -> today.withDayOfMonth(1)
        PeriodMode.YEAR -> LocalDate.of(today.year, 1, 1)
        PeriodMode.ALL -> LocalDate.MIN
    }
    val endExclusive = today.plusDays(1)
    val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

    // 本期聚合
    val dayCounts = mutableMapOf<LocalDate, Int>()
    val monthCounts = mutableMapOf<YearMonth, Int>()
    val yearCounts = mutableMapOf<Int, Int>()
    val tagCountMap = mutableMapOf<String, Int>()
    val tagRawMap = mutableMapOf<String, String>()
    val weekdayCounts = IntArray(8) // 下标 1=周一 … 7=周日
    val slotCounts = IntArray(4)
    val composition = IntArray(4)
    var totalChars = 0
    var latestTime = 0L
    var earliestTime = Long.MAX_VALUE

    // 全部时间聚合（热力图 / 纪录 / 当前连续）
    val allDayCounts = mutableMapOf<LocalDate, Int>()
    val allMonthCounts = mutableMapOf<YearMonth, Int>()
    var longestNoteChars = 0
    var longestNoteTime = 0L
    var firstTime = Long.MAX_VALUE

    memos.forEach { bean ->
        val note = bean.note
        val time = note.createTime
        val dateTime = Instant.ofEpochMilli(time).atZone(zone)
        val date = dateTime.toLocalDate()
        val chars = (note.noteTitle?.length ?: 0) + note.content.length

        allDayCounts[date] = allDayCounts.getOrDefault(date, 0) + 1
        val allYearMonth = YearMonth.from(date)
        allMonthCounts[allYearMonth] = allMonthCounts.getOrDefault(allYearMonth, 0) + 1
        if (chars > longestNoteChars) {
            longestNoteChars = chars
            longestNoteTime = time
        }
        if (time < firstTime) firstTime = time

        if (date < start || date >= endExclusive) return@forEach
        dayCounts[date] = dayCounts.getOrDefault(date, 0) + 1
        val yearMonth = YearMonth.from(date)
        monthCounts[yearMonth] = monthCounts.getOrDefault(yearMonth, 0) + 1
        yearCounts[date.year] = yearCounts.getOrDefault(date.year, 0) + 1
        if (time > latestTime) latestTime = time
        if (time < earliestTime) earliestTime = time
        totalChars += chars
        weekdayCounts[date.dayOfWeek.value]++
        slotCounts[(dateTime.hour / 6).coerceIn(0, 3)]++
        // 构成每篇只计一次：影像（图片/视频）> 语音 > 其他附件 > 纯文字
        val attachments = note.attachments.filter { !it.isEmpty() }
        when {
            attachments.any { it.type == Attachment.Type.IMAGE || it.type == Attachment.Type.VIDEO } ->
                composition[1]++
            attachments.any { it.type == Attachment.Type.AUDIO } -> composition[2]++
            attachments.isNotEmpty() -> composition[3]++
            else -> composition[0]++
        }
        bean.tagList
            .map { it.tag.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.removePrefix("#").trim() }
            .forEach { raw ->
                val tag = raw.removePrefix("#").trim()
                if (tag.isBlank()) return@forEach
                tagCountMap[tag] = tagCountMap.getOrDefault(tag, 0) + 1
                if (!tagRawMap.containsKey(tag)) tagRawMap[tag] = raw
            }
    }

    val noteCount = dayCounts.values.sum()
    val prevCount = when (mode) {
        PeriodMode.MONTH -> memos.countInRange(start.minusMonths(1), start, zone)
        PeriodMode.YEAR -> memos.countInRange(start.minusYears(1), start, zone)
        PeriodMode.ALL -> 0
    }
    // 上一周期 0 篇时环比无从计算，改为 null 不显示，避免编造
    val deltaPercent = if (prevCount == 0) null else ((noteCount - prevCount) * 100f / prevCount).roundToInt()
    val sinceMillis = if (earliestTime != Long.MAX_VALUE) earliestTime else System.currentTimeMillis()
    val sinceText = dateFormat.format(Date(sinceMillis))
    val updatedAt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        .format(Date(if (latestTime > 0L) latestTime else System.currentTimeMillis()))
    val periodDays = when (mode) {
        PeriodMode.MONTH -> today.dayOfMonth
        PeriodMode.YEAR -> today.dayOfYear
        PeriodMode.ALL -> if (firstTime == Long.MAX_VALUE) 0 else {
            val firstDate = Instant.ofEpochMilli(firstTime).atZone(zone).toLocalDate()
            (ChronoUnit.DAYS.between(firstDate, today) + 1).toInt().coerceAtLeast(1)
        }
    }

    val bars: List<StatBar>
    val barTotal: Int
    val barAvg: Float
    when (mode) {
        PeriodMode.MONTH -> {
            val symbols = DateFormatSymbols(Locale.getDefault()).shortWeekdays
            val weekdayOrder = intArrayOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY,
            )
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
            bars = weekdayOrder.mapIndexed { index, weekday ->
                val date = monday.plusDays(index.toLong())
                // 本周可能跨月：上月末几天的记录不在本期 dayCounts 里，柱子按全部时间取数，
                // 保证「本周记录」与柱顶数字真实；卡片汇总仍以本周柱子合计为准。
                StatBar(
                    label = symbols.getOrNull(weekday).orEmpty(),
                    count = allDayCounts[date] ?: 0,
                    isCurrent = date == today,
                    isFuture = date > today,
                    isWeekend = index >= 5,
                )
            }
            val elapsed = today.dayOfWeek.value.coerceAtMost(7)
            barTotal = bars.sumOf { it.count }
            barAvg = if (elapsed > 0) barTotal / elapsed.toFloat() else 0f
        }
        PeriodMode.YEAR -> {
            bars = (1..12).map { month ->
                StatBar(
                    label = monthLabel(month),
                    count = monthCounts[YearMonth.of(today.year, month)] ?: 0,
                    isCurrent = month == today.monthValue,
                    isFuture = month > today.monthValue,
                )
            }
            barTotal = bars.sumOf { it.count }
            barAvg = if (today.monthValue > 0) barTotal / today.monthValue.toFloat() else 0f
        }
        PeriodMode.ALL -> {
            val years = if (yearCounts.isEmpty()) {
                listOf(today.year)
            } else {
                (yearCounts.keys.minOrNull()!!..today.year).toList().takeLast(8)
            }
            bars = years.map { year ->
                StatBar(
                    label = year.toString(),
                    count = yearCounts[year] ?: 0,
                    isCurrent = year == today.year,
                    isFuture = false,
                )
            }
            barTotal = bars.sumOf { it.count }
            val span = (years.lastOrNull() ?: today.year) - (years.firstOrNull() ?: today.year) + 1
            barAvg = if (span > 0) barTotal / span.toFloat() else 0f
        }
    }

    val trend: List<TrendPoint>
    val trendRangeLabel: String
    when (mode) {
        PeriodMode.MONTH -> {
            // 近 6 周跨月，同样按全部时间日计数取数，避免月初时前几周被截断成 0
            trend = (5 downTo 0).map { back ->
                val weekEnd = today.minusWeeks(back.toLong())
                val weekStart = weekEnd.minusDays(6)
                val count = allDayCounts.filterKeys { it in weekStart..weekEnd }.values.sum()
                TrendPoint("${weekStart.monthValue}/${weekStart.dayOfMonth}", count)
            }
            trendRangeLabel = ""
        }
        PeriodMode.YEAR -> {
            trend = (5 downTo 0).map { back ->
                val ym = YearMonth.from(today).minusMonths(back.toLong())
                // 近 6 个月可能跨年，按全部时间月计数取数
                TrendPoint(monthLabel(ym.monthValue), allMonthCounts[ym] ?: 0)
            }
            trendRangeLabel = today.year.toString()
        }
        PeriodMode.ALL -> {
            trend = (5 downTo 0).map { back ->
                val year = today.year - back
                TrendPoint(year.toString(), yearCounts[year] ?: 0)
            }
            trendRangeLabel = ""
        }
    }

    // 近 26 周热力图：以本周一为最后一列起点，向前 25 周
    val currentMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val heatStartMonday = currentMonday.minusWeeks(25)
    var heatNoteCount = 0
    var heatActiveDays = 0
    val heatWeeks = (0 until 26).map { weekIndex ->
        (0 until 7).map { dayIndex ->
            val date = heatStartMonday.plusDays((weekIndex * 7 + dayIndex).toLong())
            val count = if (date > today) 0 else allDayCounts[date] ?: 0
            if (date <= today) {
                heatNoteCount += count
                if (count > 0) heatActiveDays++
            }
            HeatDay(date = date, count = count, isFuture = date > today, isToday = date == today)
        }
    }

    // 当前连续：今天未记则从昨天起数（与抽屉 computeStreakDays 同口径）
    val allDates = allDayCounts.keys
    var streakCursor = if (today in allDates) today else today.minusDays(1)
    var currentStreak = 0
    while (streakCursor in allDates) {
        currentStreak++
        streakCursor = streakCursor.minusDays(1)
    }
    // 最长连续（全部时间）
    var longestStreak = 0
    var runningStreak = 0
    var previousDate: LocalDate? = null
    allDates.sorted().forEach { date ->
        runningStreak = if (previousDate != null && ChronoUnit.DAYS.between(previousDate, date) == 1L) {
            runningStreak + 1
        } else {
            1
        }
        if (runningStreak > longestStreak) longestStreak = runningStreak
        previousDate = date
    }

    val peakDay = allDayCounts.maxByOrNull { it.value }
    val busiestMonth = allMonthCounts.maxByOrNull { it.value }
    val records = Records(
        peakDayCount = peakDay?.value ?: 0,
        peakDayText = peakDay?.key?.let { dateFormat.format(Date.from(it.atStartOfDay(zone).toInstant())) },
        longestStreak = longestStreak,
        longestNoteChars = longestNoteChars,
        longestNoteText = if (longestNoteTime > 0L) dateFormat.format(Date(longestNoteTime)) else null,
        busiestMonthText = busiestMonth?.key?.let { "${it.year}/${it.monthValue}" },
        busiestMonthCount = busiestMonth?.value ?: 0,
    )

    val peakWeekday = if (noteCount == 0) {
        null
    } else {
        val best = (1..7).maxByOrNull { weekdayCounts[it] } ?: 1
        best to weekdayCounts[best]
    }

    return PeriodStats(
        noteCount = noteCount,
        activeDays = dayCounts.size,
        tagCount = tagCountMap.size,
        deltaPercent = deltaPercent,
        sinceText = sinceText,
        updatedAt = updatedAt,
        bars = bars,
        barTotal = barTotal,
        barAvg = barAvg,
        trend = trend,
        trendRangeLabel = trendRangeLabel,
        topTags = tagCountMap.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(24)
            .map { TagStat(rawTag = tagRawMap[it.key] ?: it.key, displayTag = it.key, count = it.value) },
        tagOccurrenceTotal = tagCountMap.values.sum(),
        totalChars = totalChars,
        currentStreak = currentStreak,
        periodDays = periodDays,
        peakWeekday = peakWeekday,
        slotCounts = slotCounts.toList(),
        composition = composition.toList(),
        heatWeeks = heatWeeks,
        heatNoteCount = heatNoteCount,
        heatActiveDays = heatActiveDays,
        records = records,
    )
}

private fun List<NoteShowBean>.countInRange(from: LocalDate, toExclusive: LocalDate, zone: ZoneId): Int {
    var count = 0
    forEach { bean ->
        val date = Instant.ofEpochMilli(bean.note.createTime).atZone(zone).toLocalDate()
        if (date >= from && date < toExclusive) count++
    }
    return count
}

/** 占比文案：≥10% 取整，<10% 保留一位小数，避免小占比被四舍五入成 0%。 */
private fun formatShare(share: Float): String =
    if (share >= 9.95f) "${share.roundToInt()}%"
    else String.format(Locale.getDefault(), "%.1f%%", share)

private fun shareOf(part: Int, total: Int): String =
    if (total > 0) formatShare(part * 100f / total) else "0%"

private fun formatNumber(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

/** 画像小指标用紧凑数字（12.3k / 1.2M），避免大字数挤压 32dp 图标块旁的列宽；完整数字在画像句中。 */
private fun formatCompactNumber(value: Int): String = when {
    value >= 1_000_000 -> trimCompact(value / 1_000_000f) + "M"
    value >= 10_000 -> trimCompact(value / 1_000f) + "k"
    else -> formatNumber(value)
}

private fun trimCompact(value: Float): String {
    val text = String.format(Locale.getDefault(), "%.1f", value)
    return text.removeSuffix(".0").removeSuffix(",0")
}

private fun formatDelta(value: Int): String = (if (value > 0) "+" else "") + value + "%"

/** 星期全名（1=周一 … 7=周日），按系统语言。 */
private fun weekdayName(weekday: Int): String {
    val calendarWeekday = when (weekday) {
        1 -> Calendar.MONDAY
        2 -> Calendar.TUESDAY
        3 -> Calendar.WEDNESDAY
        4 -> Calendar.THURSDAY
        5 -> Calendar.FRIDAY
        6 -> Calendar.SATURDAY
        else -> Calendar.SUNDAY
    }
    return DateFormatSymbols(Locale.getDefault()).weekdays.getOrNull(calendarWeekday).orEmpty()
}

/* -------------------------------------------------------------------------- */
/* 通用卡片与分段控件（图标块 36 / 行高 56，均读密度 token）              */
/* -------------------------------------------------------------------------- */

@Composable
private fun StatCard(
    palette: StatsPalette,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(tokens.groupCardCorner), clip = false)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(palette.surface)
            .padding(horizontal = tokens.spaceL + 2.dp, vertical = tokens.spaceL + 2.dp),
        content = content,
    )
}

/** 圆角方形浅底图标块（36dp）+ 同色线性图标。 */
@Composable
private fun StatIconChip(icon: ImageVector, accent: Color, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .size(tokens.iconBox)
            .clip(RoundedCornerShape(tokens.iconBoxCorner))
            .background(accent.copy(alpha = if (palette.isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(tokens.iconGlyph),
        )
    }
}

/** 区块标题右侧的浅底小徽章（口径/周期等元信息）。 */
@Composable
private fun MetaPill(text: String, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = palette.brand,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.soft)
            .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs),
    )
}

@Composable
private fun CardTitleRow(title: String, pillText: String?, palette: StatsPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (pillText != null) {
            Spacer(Modifier.weight(1f))
            MetaPill(text = pillText, palette = palette)
        }
    }
}

@Composable
private fun PeriodTabs(
    selected: PeriodMode,
    onSelect: (PeriodMode) -> Unit,
    palette: StatsPalette,
) {
    val tokens = LocalDensityTokens.current
    val modes = listOf(
        PeriodMode.MONTH to R.string.stats_period_month,
        PeriodMode.YEAR to R.string.stats_period_year,
        PeriodMode.ALL to R.string.stats_period_all,
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.soft)
            .padding(tokens.spaceXs - 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        modes.forEach { (mode, labelRes) ->
            val active = mode == selected
            val tabBg by animateColorAsState(
                targetValue = if (active) palette.brand else Color.Transparent,
                animationSpec = tween(Motion.Tab, easing = Motion.StandardEasing),
                label = "statsPeriodBg",
            )
            Box(
                modifier = Modifier
                    .heightIn(min = tokens.touchTargetMin - 10.dp)
                    .clip(RoundedCornerShape(50))
                    // 选中：主题色实心；未选中：透明透出容器浅底（320ms 过渡）
                    .background(tabBg)
                    .motionClickable { onSelect(mode) }
                    .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS - 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) palette.onBrand else palette.subText,
                )
            }
        }
    }
}

private fun periodLabelRes(mode: PeriodMode): Int = when (mode) {
    PeriodMode.MONTH -> R.string.stats_period_month
    PeriodMode.YEAR -> R.string.stats_period_year
    PeriodMode.ALL -> R.string.stats_period_all
}

/* -------------------------------------------------------------------------- */
/* 记录画像                                                                     */
/* -------------------------------------------------------------------------- */

@Composable
private fun ProfileCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val countLabel = when (periodMode) {
        PeriodMode.MONTH -> R.string.stats_month_added
        PeriodMode.YEAR -> R.string.stats_year_added
        PeriodMode.ALL -> R.string.stats_total_notes
    }
    // 环比口径随周期切换：本月较上月 / 本年较去年 / 全部显示起始日期；
    // 上一周期为 0 篇算不出环比时不显示徽章（不编造）。
    val delta = stats.deltaPercent
    val badgeText = when (periodMode) {
        PeriodMode.MONTH -> delta?.let { stringResource(R.string.stats_vs_last_month, formatDelta(it)) }
        PeriodMode.YEAR -> delta?.let { stringResource(R.string.stats_vs_last_year, formatDelta(it)) }
        PeriodMode.ALL -> stringResource(R.string.stats_since, stats.sinceText)
    }
    val deltaValue = delta ?: 0
    val badgeColor = when {
        periodMode == PeriodMode.ALL || delta == null || deltaValue == 0 -> palette.subText
        deltaValue > 0 -> palette.brand
        else -> statsNegativeColor(palette.isDark)
    }
    val badgeArrow = when {
        periodMode == PeriodMode.ALL || delta == null || deltaValue == 0 -> ""
        deltaValue > 0 -> "↑ "
        else -> "↓ "
    }
    val semantic = statsSemanticColors(palette.isDark)

    StatCard(palette) {
        CardTitleRow(
            title = stringResource(R.string.insight_profile),
            pillText = stringResource(periodLabelRes(periodMode)),
            palette = palette,
        )
        Spacer(Modifier.height(tokens.spaceM))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    // 大数字滚动计数 800ms
                    AnimatedCountText(
                        value = stats.noteCount,
                        color = palette.text,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        format = { formatNumber(it) },
                    )
                    Spacer(Modifier.width(tokens.spaceS))
                    Text(
                        text = stringResource(countLabel),
                        fontSize = 12.sp,
                        color = palette.subText,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                if (badgeText != null) {
                    Spacer(Modifier.height(tokens.spaceS))
                    Text(
                        text = badgeArrow + badgeText,
                        modifier = Modifier.motionEnter(
                            kind = MotionEnterKind.Pop, durationMs = Motion.Chip, delayMs = 500L
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeColor.copy(alpha = if (palette.isDark) 0.18f else 0.10f))
                            .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(tokens.toolbarHeight + tokens.spaceL)
                    .background(palette.divider),
            )
            Spacer(Modifier.width(tokens.spaceM))
            Column(modifier = Modifier.weight(1.15f)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    ProfileMetric(
                        icon = Icons.Outlined.DateRange,
                        accent = semantic[2],
                        value = stats.activeDays.toString(),
                        label = stringResource(R.string.stats_active_days_label),
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                    ProfileMetric(
                        icon = Icons.Outlined.LocalOffer,
                        accent = semantic[3],
                        value = stats.tagCount.toString(),
                        label = stringResource(R.string.stats_tag_total),
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(tokens.spaceM))
                Row(modifier = Modifier.fillMaxWidth()) {
                    ProfileMetric(
                        icon = Icons.Outlined.TextFields,
                        accent = semantic[0],
                        value = formatCompactNumber(stats.totalChars),
                        label = stringResource(R.string.insight_period_chars),
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                    ProfileMetric(
                        icon = Icons.Outlined.Whatshot,
                        accent = palette.brand,
                        value = stats.currentStreak.toString(),
                        label = stringResource(R.string.insight_current_streak),
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(tokens.spaceM))
        Text(
            text = if (stats.noteCount == 0) {
                stringResource(R.string.insight_empty_period)
            } else {
                stringResource(
                    R.string.insight_profile_sentence,
                    stats.noteCount,
                    stats.activeDays,
                    formatNumber(stats.totalChars),
                )
            },
            fontSize = 13.sp,
            color = palette.subText,
        )
        Spacer(Modifier.height(tokens.spaceS))
        Text(
            text = stringResource(R.string.stats_updated_at, stats.updatedAt),
            fontSize = 11.sp,
            color = palette.subText.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun ProfileMetric(
    icon: ImageVector,
    accent: Color,
    value: String,
    label: String,
    palette: StatsPalette,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalDensityTokens.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        StatIconChip(icon = icon, accent = accent, palette = palette)
        Spacer(Modifier.width(tokens.spaceS))
        Column {
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
                maxLines = 1,
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = palette.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 三张叙事卡：记录节奏 / 关注主题 / 坚持（句子与证据都来自本期真实统计）            */
/* -------------------------------------------------------------------------- */

@Composable
private fun NarrativeCards(stats: PeriodStats, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val semantic = statsSemanticColors(palette.isDark)
    Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceM)) {
        // 1. 记录节奏：最常记录的时段 + 最活跃的星期
        val peakSlotIndex = stats.slotCounts.indices.maxByOrNull { stats.slotCounts[it] } ?: 3
        val peakSlotCount = stats.slotCounts.getOrElse(peakSlotIndex) { 0 }
        NarrativeCard(
            icon = Icons.Outlined.Schedule,
            accent = palette.brand,
            label = stringResource(R.string.insight_narrative_rhythm),
            sentence = if (stats.noteCount == 0) {
                stringResource(R.string.insight_rhythm_empty)
            } else {
                stringResource(R.string.insight_rhythm_sentence, stringResource(slotNameRes(peakSlotIndex)))
            },
            evidence = stats.peakWeekday?.takeIf { stats.noteCount > 0 }?.let { peakWeekday ->
                stringResource(
                    R.string.insight_rhythm_evidence,
                    peakSlotCount,
                    shareOf(peakSlotCount, stats.noteCount),
                    weekdayName(peakWeekday.first),
                    peakWeekday.second,
                )
            },
            palette = palette,
        )
        // 2. 关注主题：本期最常出现的标签
        val topTag = stats.topTags.firstOrNull()
        NarrativeCard(
            icon = Icons.Outlined.LocalOffer,
            accent = semantic[3],
            label = stringResource(R.string.insight_narrative_focus),
            sentence = if (topTag == null) {
                stringResource(R.string.insight_focus_empty)
            } else {
                stringResource(
                    R.string.insight_focus_sentence,
                    TopicUtils.displayTag(topTag.displayTag),
                )
            },
            evidence = topTag?.let {
                stringResource(
                    R.string.insight_focus_evidence,
                    it.count,
                    shareOf(it.count, stats.tagOccurrenceTotal),
                    stats.tagCount,
                )
            },
            palette = palette,
        )
        // 3. 坚持：当前连续天数 + 本期活跃率
        NarrativeCard(
            icon = Icons.Outlined.Whatshot,
            accent = semantic[2],
            label = stringResource(R.string.insight_narrative_persist),
            sentence = when {
                stats.noteCount == 0 && stats.currentStreak == 0 ->
                    stringResource(R.string.insight_persist_empty)
                stats.currentStreak >= 2 ->
                    stringResource(R.string.insight_persist_sentence, stats.currentStreak)
                else ->
                    stringResource(R.string.insight_persist_sentence_days, stats.activeDays)
            },
            evidence = if (stats.periodDays > 0) {
                stringResource(
                    R.string.insight_persist_evidence,
                    stats.activeDays,
                    stats.periodDays,
                    shareOf(stats.activeDays, stats.periodDays),
                )
            } else {
                null
            },
            palette = palette,
        )
    }
}

@Composable
private fun NarrativeCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    sentence: String,
    evidence: String?,
    palette: StatsPalette,
) {
    val tokens = LocalDensityTokens.current
    StatCard(palette) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = tokens.rowMinHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatIconChip(icon = icon, accent = accent, palette = palette)
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = sentence,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text,
                )
                if (evidence != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = evidence,
                        fontSize = 12.sp,
                        color = palette.subText,
                    )
                }
            }
        }
    }
}

private fun slotNameRes(slotIndex: Int): Int = when (slotIndex) {
    0 -> R.string.insight_slot_dawn
    1 -> R.string.insight_slot_morning
    2 -> R.string.insight_slot_afternoon
    else -> R.string.insight_slot_night
}

private fun slotRangeText(slotIndex: Int): String = when (slotIndex) {
    0 -> "0:00–6:00"
    1 -> "6:00–12:00"
    2 -> "12:00–18:00"
    else -> "18:00–24:00"
}

/* -------------------------------------------------------------------------- */
/* 记录趋势：周期柱状（本周/本年每月/历年）+ 折线（近 6 周/月/年）同卡呈现          */
/* -------------------------------------------------------------------------- */

@Composable
private fun TrendSectionCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val barTitleRes = when (periodMode) {
        PeriodMode.MONTH -> R.string.stats_week_record
        PeriodMode.YEAR -> R.string.stats_year_months
        PeriodMode.ALL -> R.string.stats_all_years
    }
    val summaryText = when (periodMode) {
        PeriodMode.MONTH -> stringResource(R.string.stats_week_summary, stats.barTotal, stats.barAvg)
        PeriodMode.YEAR -> stringResource(R.string.stats_year_summary, stats.barTotal, stats.barAvg)
        PeriodMode.ALL -> stringResource(R.string.stats_all_summary, stats.barTotal, stats.barAvg)
    }
    val trendTitleRes = when (periodMode) {
        PeriodMode.MONTH -> R.string.stats_last_6_weeks
        PeriodMode.YEAR -> R.string.stats_recent_months
        PeriodMode.ALL -> R.string.stats_last_6_years
    }
    StatCard(palette) {
        CardTitleRow(
            title = stringResource(R.string.insight_trend),
            pillText = summaryText,
            palette = palette,
        )
        Spacer(Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(barTitleRes),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.subText,
        )
        Spacer(Modifier.height(tokens.spaceS))
        BarChart(stats = stats, periodMode = periodMode, palette = palette)
        Spacer(Modifier.height(tokens.spaceM))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.divider),
        )
        Spacer(Modifier.height(tokens.spaceM))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.TrendingUp,
                contentDescription = null,
                tint = palette.brand,
                modifier = Modifier.size(tokens.iconGlyph),
            )
            Spacer(Modifier.width(tokens.spaceS))
            Text(
                text = stringResource(trendTitleRes),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.subText,
            )
            if (stats.trendRangeLabel.isNotEmpty()) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = stats.trendRangeLabel,
                    fontSize = 11.sp,
                    color = palette.subText,
                )
            }
        }
        Spacer(Modifier.height(tokens.spaceS))
        TrendChart(stats = stats, palette = palette)
    }
}

@Composable
private fun BarChart(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val maxCount = (stats.bars.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    // 柱子收窄居中：本周 22dp / 历年 20dp / 本年 12 根 14dp
    val barWidth = when {
        stats.bars.size > 8 -> 14.dp
        stats.bars.size == 7 -> 22.dp
        else -> 20.dp
    }
    val columnSpacing = if (stats.bars.size > 7) 4.dp else 10.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp),
        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
        verticalAlignment = Alignment.Bottom,
    ) {
        stats.bars.forEachIndexed { barIndex, bar ->
            val targetBarHeight = when {
                bar.isFuture || bar.count == 0 -> 6.dp
                else -> (80.dp * (bar.count.toFloat() / maxCount)).coerceAtLeast(12.dp)
            }
            // 柱状图从底部生长 800ms，逐柱错峰 70ms
            val barHeight by animateDpAsState(
                targetValue = targetBarHeight,
                animationSpec = tween(
                    Motion.Count,
                    delayMillis = barIndex * 70,
                    easing = Motion.EaseOut,
                ),
                label = "statBarHeight",
            )
            // 当前周期（今天/本月/本年）主题色渐变实色高亮，其余浅一档
            val barBrush = when {
                bar.isFuture -> Brush.verticalGradient(
                    listOf(palette.track.copy(alpha = 0.5f), palette.track.copy(alpha = 0.5f))
                )
                bar.count == 0 -> Brush.verticalGradient(listOf(palette.track, palette.track))
                bar.isCurrent -> Brush.verticalGradient(listOf(palette.brand, palette.muted))
                else -> Brush.verticalGradient(
                    listOf(palette.brand.copy(alpha = 0.48f), palette.brand.copy(alpha = 0.26f))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                // 柱顶数值；未来日期不显示（还没发生，不占位造数）
                Text(
                    text = if (bar.isFuture) "" else bar.count.toString(),
                    modifier = Modifier
                        .motionEnter(
                            index = barIndex,
                            kind = MotionEnterKind.Fade,
                            durationMs = Motion.Standard,
                            delayMs = 300L,
                            staggerStepMs = 70,
                        )
                        .height(16.dp),
                    fontSize = if (stats.bars.size > 8) 9.sp else 11.sp,
                    fontWeight = if (bar.isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = if (bar.isCurrent) palette.brand else palette.subText,
                    maxLines = 1,
                )
                Spacer(Modifier.height(tokens.spaceXs))
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(barHeight)
                        .clip(
                            RoundedCornerShape(
                                topStart = 8.dp,
                                topEnd = 8.dp,
                                bottomStart = 3.dp,
                                bottomEnd = 3.dp,
                            )
                        )
                        .background(barBrush),
                )
            }
        }
    }
    Spacer(Modifier.height(tokens.sectionGap))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
    ) {
        stats.bars.forEach { bar ->
            Text(
                text = bar.label,
                modifier = Modifier.weight(1f),
                fontSize = if (stats.bars.size > 7) 9.sp else 11.sp,
                fontWeight = if (bar.isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    bar.isCurrent -> palette.brand
                    // 周末与未来日期标签弱化
                    bar.isWeekend || bar.isFuture -> palette.subText.copy(alpha = 0.55f)
                    else -> palette.subText
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (periodMode == PeriodMode.MONTH) {
        Spacer(Modifier.height(tokens.spaceS - 2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(columnSpacing),
        ) {
            stats.bars.forEach { bar ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bar.isCurrent) {
                        Text(
                            text = stringResource(R.string.calendar_today),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.brand,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.soft)
                                .padding(horizontal = tokens.spaceS - 2.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendChart(stats: PeriodStats, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val trend = stats.trend
    // 折线绘制进度 800ms（按点数逐段揭晓）
    var trendStarted by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { trendStarted = true }
    val trendProgress by animateFloatAsState(
        targetValue = if (trendStarted) 1f else 0f,
        animationSpec = tween(Motion.Count, easing = Motion.EaseOut),
        label = "trendProgress",
    )
    val maxCount = (trend.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp),
    ) {
        val pad = 8.dp.toPx()
        val bottom = 8.dp.toPx()
        val chartHeight = size.height - bottom
        val usableWidth = size.width - pad * 2
        val step = if (trend.size > 1) usableWidth / (trend.size - 1) else 0f
        val topInset = 10.dp.toPx()
        val points = trend.mapIndexed { index, point ->
            Offset(
                x = pad + step * index,
                y = chartHeight - topInset -
                    (point.count.toFloat() / maxCount) * (chartHeight - topInset) * 0.86f,
            )
        }
        // 淡网格线（仅样式，不改变数据口径）
        repeat(3) { index ->
            val y = topInset + (chartHeight - topInset) * index / 2f
            drawLine(
                color = palette.divider,
                start = Offset(pad, y),
                end = Offset(size.width - pad, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
        if (points.isNotEmpty()) {
            val fillPath = Path().apply {
                moveTo(points.first().x, chartHeight)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, chartHeight)
                close()
            }
            // 面积渐变填充：主题色由上至下淡出
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.brand.copy(alpha = 0.30f),
                        palette.brand.copy(alpha = 0.02f),
                    ),
                    startY = 0f,
                    endY = chartHeight,
                ),
            )
            val visiblePoints = points.take(
                (points.size * trendProgress).toInt().coerceAtLeast(1)
            )
            val linePath = Path().apply {
                moveTo(visiblePoints.first().x, visiblePoints.first().y)
                visiblePoints.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = linePath,
                color = palette.brand,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            visiblePoints.forEachIndexed { index, point ->
                if (index == points.lastIndex) {
                    // 末点放大：光晕 + 白圈 + 实心点
                    drawCircle(color = palette.brand.copy(alpha = 0.16f), radius = 9.dp.toPx(), center = point)
                    drawCircle(color = palette.surface, radius = 5.5.dp.toPx(), center = point)
                    drawCircle(color = palette.brand, radius = 4.dp.toPx(), center = point)
                } else {
                    drawCircle(color = palette.surface, radius = 4.dp.toPx(), center = point)
                    drawCircle(color = palette.brand, radius = 2.2.dp.toPx(), center = point)
                }
            }
        }
    }
    Spacer(Modifier.height(tokens.spaceS))
    Row(modifier = Modifier.fillMaxWidth()) {
        trend.forEachIndexed { index, point ->
            val isLast = index == trend.lastIndex
            Text(
                text = point.label,
                modifier = Modifier.weight(1f),
                fontSize = 11.sp,
                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                color = if (isLast) palette.brand else palette.subText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    // 折线各点篇数（真实值，避免只能靠高度猜）
    Row(modifier = Modifier.fillMaxWidth()) {
        trend.forEachIndexed { index, point ->
            val isLast = index == trend.lastIndex
            Text(
                text = point.count.toString(),
                modifier = Modifier.weight(1f),
                fontSize = 10.sp,
                color = if (isLast) palette.brand else palette.subText.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 近 26 周热力图（固定窗口，色阶跟随主题；点格子看当天篇数）                       */
/* -------------------------------------------------------------------------- */

@Composable
private fun Heatmap26Card(stats: PeriodStats, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    var selected by remember(stats.heatWeeks) {
        mutableStateOf(stats.heatWeeks.lastOrNull()?.firstOrNull { it.isToday })
    }
    StatCard(palette) {
        CardTitleRow(
            title = stringResource(R.string.insight_heatmap_26),
            pillText = stringResource(
                R.string.insight_heatmap_summary,
                stats.heatNoteCount,
                stats.heatActiveDays,
            ),
            palette = palette,
        )
        Spacer(Modifier.height(tokens.spaceM))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gap = 2.dp
            val cell = ((maxWidth - gap * 25) / 26).coerceAtLeast(6.dp)
            Column {
                // 月份标：该周周一所在月与上一周不同时标出（文字可溢出格宽显示）
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    stats.heatWeeks.forEachIndexed { index, week ->
                        val monday = week.first().date
                        val prevMonday = stats.heatWeeks.getOrNull(index - 1)?.first()?.date
                        val showMonth = index == 0 || prevMonday == null ||
                            monday.monthValue != prevMonday.monthValue || monday.year != prevMonday.year
                        Box(modifier = Modifier.width(cell)) {
                            if (showMonth) {
                                Text(
                                    text = stringResource(R.string.insight_month_label, monday.monthValue),
                                    fontSize = 8.sp,
                                    color = palette.subText,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(tokens.spaceXs))
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    stats.heatWeeks.forEachIndexed { weekIndex, week ->
                        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                            week.forEachIndexed { dayIndex, day ->
                                val isSelected = selected?.date == day.date
                                Box(
                                    modifier = Modifier
                                        // 热力格逐列点亮（列 30ms + 行 20ms，整图 ≤900ms）
                                        .motionEnter(
                                            kind = MotionEnterKind.Heat,
                                            durationMs = 450,
                                            delayMs = (weekIndex * 30 + dayIndex * 20).toLong(),
                                        )
                                        .size(cell)
                                        .clip(RoundedCornerShape(2.5.dp))
                                        .background(heatCellColor(day, palette))
                                        .then(
                                            if (day.isToday || isSelected) {
                                                Modifier.border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = palette.brand,
                                                    shape = RoundedCornerShape(2.5.dp),
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable(enabled = !day.isFuture) { selected = day },
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(tokens.spaceM))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selected?.let {
                    stringResource(
                        R.string.insight_heatmap_selected,
                        "${it.date.year}/${it.date.monthValue}/${it.date.dayOfMonth}",
                        it.count,
                    )
                } ?: "",
                fontSize = 11.sp,
                color = palette.subText,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.drawer_heat_less),
                fontSize = 10.sp,
                color = palette.subText,
                maxLines = 1,
            )
            Spacer(Modifier.width(tokens.spaceXs))
            listOf(
                heatZeroColor(palette),
                palette.heat.getOrElse(0) { palette.muted },
                palette.heat.getOrElse(1) { palette.muted },
                palette.heat.getOrElse(2) { palette.brand },
                palette.heat.getOrElse(3) { palette.brand },
            ).forEach { color ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(color),
                )
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = stringResource(R.string.drawer_heat_more),
                fontSize = 10.sp,
                color = palette.subText,
                maxLines = 1,
            )
        }
    }
}

private fun heatZeroColor(palette: StatsPalette): Color =
    if (palette.isDark) Color(0xFF2E3330) else Color(0xFFEBEDF0)

/** 热力分级与日历/抽屉一致：0 / 1–2 / 3–4 / 5–7 / 8+ 篇。未来日期透明不造数。 */
private fun heatCellColor(day: HeatDay, palette: StatsPalette): Color = when {
    day.isFuture -> Color.Transparent
    day.count <= 0 -> heatZeroColor(palette)
    day.count < 3 -> palette.heat.getOrElse(0) { palette.muted }
    day.count < 5 -> palette.heat.getOrElse(1) { palette.muted }
    day.count < 8 -> palette.heat.getOrElse(2) { palette.brand }
    else -> palette.heat.getOrElse(3) { palette.brand }
}

/* -------------------------------------------------------------------------- */
/* #标签词云：字号随本期出现次数缩放，点标签进标签详情                             */
/* -------------------------------------------------------------------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagCloudCard(
    stats: PeriodStats,
    palette: StatsPalette,
    onTagClick: (String) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    StatCard(palette) {
        CardTitleRow(
            title = stringResource(R.string.insight_tag_cloud),
            pillText = stringResource(R.string.insight_tag_cloud_pill, stats.tagCount),
            palette = palette,
        )
        Spacer(Modifier.height(tokens.spaceM))
        if (stats.topTags.isEmpty()) {
            Text(
                text = stringResource(R.string.insight_no_tags),
                fontSize = 12.sp,
                color = palette.subText,
            )
        } else {
            val maxCount = stats.topTags.first().count.coerceAtLeast(1)
            val semantic = statsSemanticColors(palette.isDark)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
            ) {
                stats.topTags.forEachIndexed { index, tag ->
                    val ratio = sqrt(tag.count.toFloat() / maxCount)
                    val accent = if (index == 0) palette.brand else semantic[(index - 1) % semantic.size]
                    val fontSize = (12f + 8f * ratio).sp
                    Row(
                        modifier = Modifier
                            .heightIn(min = tokens.touchTargetMin - 12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = if (palette.isDark) 0.18f else 0.10f))
                            .clickable { onTagClick(tag.rawTag) }
                            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = TopicUtils.displayTag(tag.displayTag),
                            fontSize = fontSize,
                            fontWeight = if (index < 3) FontWeight.Bold else FontWeight.Medium,
                            color = accent,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(tokens.spaceXs))
                        Text(
                            text = tag.count.toString(),
                            fontSize = 10.sp,
                            color = accent.copy(alpha = 0.75f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 记录构成：环图 + 图例行（行高 44），每篇只计一次                                */
/* -------------------------------------------------------------------------- */

@Composable
private fun CompositionCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val semantic = statsSemanticColors(palette.isDark)
    val labels = listOf(
        R.string.insight_composition_text,
        R.string.insight_composition_media,
        R.string.insight_composition_audio,
        R.string.insight_composition_file,
    )
    val colors = listOf(palette.brand, semantic[0], semantic[3], semantic[2])
    StatCard(palette) {
        CardTitleRow(
            title = stringResource(R.string.insight_composition),
            pillText = stringResource(periodLabelRes(periodMode)),
            palette = palette,
        )
        Spacer(Modifier.height(tokens.spaceM))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 16.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    // 轨道
                    drawArc(
                        color = palette.track,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke),
                    )
                    if (stats.noteCount > 0) {
                        var startAngle = -90f
                        stats.composition.forEachIndexed { index, count ->
                            if (count <= 0) return@forEachIndexed
                            val sweep = 360f * count / stats.noteCount
                            // 段间留 2° 缝隙便于分辨（仅样式，不改变占比口径）
                            drawArc(
                                color = colors[index],
                                startAngle = startAngle + 1f,
                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt),
                            )
                            startAngle += sweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatNumber(stats.noteCount),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.insight_unit_notes_label),
                        fontSize = 11.sp,
                        color = palette.subText,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(tokens.spaceL))
            Column(modifier = Modifier.weight(1f)) {
                labels.forEachIndexed { index, labelRes ->
                    val count = stats.composition.getOrElse(index) { 0 }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = tokens.rowMinHeight),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors[index]),
                        )
                        Spacer(Modifier.width(tokens.spaceS))
                        Text(
                            text = stringResource(labelRes),
                            fontSize = 13.sp,
                            color = palette.text,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = count.toString(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.text,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(tokens.spaceS))
                        Text(
                            text = shareOf(count, stats.noteCount),
                            fontSize = 12.sp,
                            color = palette.subText,
                            maxLines = 1,
                            modifier = Modifier.width(44.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(tokens.spaceS))
        Text(
            text = stringResource(R.string.insight_composition_note),
            fontSize = 11.sp,
            color = palette.subText.copy(alpha = 0.8f),
        )
    }
}

/* -------------------------------------------------------------------------- */
/* 时段分布：四时段横条，峰值时段主题色高亮                                       */
/* -------------------------------------------------------------------------- */

@Composable
private fun TimeSlotCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val peakIndex = stats.slotCounts.indices.maxByOrNull { stats.slotCounts[it] } ?: -1
    val maxCount = (stats.slotCounts.maxOrNull() ?: 0).coerceAtLeast(1)
    StatCard(palette) {
        CardTitleRow(
            title = stringResource(R.string.insight_time_distribution),
            pillText = if (stats.noteCount > 0 && peakIndex >= 0) {
                stringResource(R.string.insight_peak_slot, stringResource(slotNameRes(peakIndex)))
            } else {
                stringResource(periodLabelRes(periodMode))
            },
            palette = palette,
        )
        Spacer(Modifier.height(tokens.spaceS))
        (0 until 4).forEach { index ->
            val count = stats.slotCounts.getOrElse(index) { 0 }
            val isPeak = index == peakIndex && count > 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = tokens.rowMinHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.width(64.dp)) {
                    Text(
                        text = stringResource(slotNameRes(index)),
                        fontSize = 13.sp,
                        fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                        color = if (isPeak) palette.brand else palette.text,
                        maxLines = 1,
                    )
                    Text(
                        text = slotRangeText(index),
                        fontSize = 10.sp,
                        color = palette.subText,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.subText.copy(alpha = if (palette.isDark) 0.18f else 0.12f)),
                ) {
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(count.toFloat() / maxCount)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isPeak) {
                                        Brush.horizontalGradient(listOf(palette.brand, palette.muted))
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                palette.brand.copy(alpha = 0.45f),
                                                palette.brand.copy(alpha = 0.30f),
                                            )
                                        )
                                    }
                                ),
                        )
                    }
                }
                Spacer(Modifier.width(tokens.sectionGap))
                Text(
                    text = count.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPeak) palette.brand else palette.text,
                    maxLines = 1,
                    modifier = Modifier.width(32.dp),
                    textAlign = TextAlign.End,
                )
                Text(
                    text = shareOf(count, stats.noteCount),
                    fontSize = 12.sp,
                    color = palette.subText,
                    maxLines = 1,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 你的纪录（全部时间）                                                          */
/* -------------------------------------------------------------------------- */

@Composable
private fun RecordsCard(stats: PeriodStats, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val semantic = statsSemanticColors(palette.isDark)
    val records = stats.records
    val hasAny = records.peakDayCount > 0
    StatCard(palette) {
        CardTitleRow(
            title = stringResource(R.string.insight_records),
            pillText = stringResource(R.string.stats_period_all),
            palette = palette,
        )
        Spacer(Modifier.height(tokens.spaceS))
        RecordRow(
            icon = Icons.AutoMirrored.Outlined.EventNote,
            accent = palette.brand,
            label = stringResource(R.string.insight_record_peak_day),
            value = if (hasAny) {
                stringResource(R.string.insight_unit_notes, records.peakDayCount)
            } else {
                "--"
            },
            subText = records.peakDayText,
            palette = palette,
        )
        RecordDivider(palette)
        RecordRow(
            icon = Icons.Outlined.Whatshot,
            accent = semantic[2],
            label = stringResource(R.string.insight_record_longest_streak),
            value = if (hasAny) {
                stringResource(R.string.insight_unit_days, records.longestStreak)
            } else {
                "--"
            },
            subText = null,
            palette = palette,
        )
        RecordDivider(palette)
        RecordRow(
            icon = Icons.Outlined.TextFields,
            accent = semantic[0],
            label = stringResource(R.string.insight_record_longest_note),
            value = if (hasAny) {
                stringResource(R.string.insight_unit_chars, formatNumber(records.longestNoteChars))
            } else {
                "--"
            },
            subText = records.longestNoteText,
            palette = palette,
        )
        RecordDivider(palette)
        RecordRow(
            icon = Icons.Outlined.EmojiEvents,
            accent = semantic[3],
            label = stringResource(R.string.insight_record_busiest_month),
            value = records.busiestMonthText ?: "--",
            subText = if (hasAny) {
                stringResource(R.string.insight_unit_notes, records.busiestMonthCount)
            } else {
                null
            },
            palette = palette,
        )
    }
}

@Composable
private fun RecordDivider(palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = tokens.rowDividerIndent)
            .height(1.dp)
            .background(palette.divider),
    )
}

@Composable
private fun RecordRow(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    subText: String?,
    palette: StatsPalette,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = tokens.rowMinHeight)
            .padding(vertical = tokens.spaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatIconChip(icon = icon, accent = accent, palette = palette)
        Spacer(Modifier.width(tokens.rowIconGap))
        Text(
            text = label,
            fontSize = 14.sp,
            color = palette.text,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
                maxLines = 1,
            )
            if (subText != null) {
                Text(
                    text = subText,
                    fontSize = 11.sp,
                    color = palette.subText,
                    maxLines = 1,
                )
            }
        }
    }
}
