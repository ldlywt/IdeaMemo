package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.LocalOffer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class PeriodMode { MONTH, YEAR, ALL }

private data class StatBar(
    val label: String,
    val count: Int,
    val isCurrent: Boolean,
    val isFuture: Boolean,
    val isWeekend: Boolean = false,
)

private data class TrendPoint(val label: String, val count: Int)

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
    val topTags: List<Pair<String, Int>>,
    /** 全部标签出现次数总和（同一笔记内同标签只计一次），作标签占比分母。 */
    val tagOccurrenceTotal: Int,
    val heatmapRange: ClosedRange<LocalDate>?,
)

private data class StatsPalette(
    /** 强调色跟随用户主题（LocalAppPalette.primary），禁止写死绿/橙。 */
    val brand: Color,
    val muted: Color,
    val soft: Color,
    val onBrand: Color,
    val track: Color,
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
        // 白卡圆角 20；深色走主题次级底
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
 * 湖蓝 / 青 / 金 / 紫 / 粉，依次用于标签分布 Top5 与数字卡图标。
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

@OptIn(UnstableSaltApi::class)
@Composable
fun StatisticsPage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val noteState = LocalMemosState.current
    val memos = noteState.notes
    var periodMode by remember { mutableStateOf(PeriodMode.MONTH) }
    val stats = remember(memos, periodMode) { buildPeriodStats(memos, periodMode) }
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
            item { SummaryCard(stats = stats, periodMode = periodMode, palette = palette) }
            item { BarCard(stats = stats, periodMode = periodMode, palette = palette) }
            item { TrendCard(stats = stats, periodMode = periodMode, palette = palette) }
            item {
                TagDistributionCard(
                    topTags = stats.topTags,
                    totalOccurrences = stats.tagOccurrenceTotal,
                    palette = palette,
                )
            }
            item { HeatmapCard(range = stats.heatmapRange, periodMode = periodMode, palette = palette) }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 按所选时间范围聚合全部数据                                                     */
/* -------------------------------------------------------------------------- */

private fun buildPeriodStats(memos: List<NoteShowBean>, mode: PeriodMode): PeriodStats {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val start = when (mode) {
        PeriodMode.MONTH -> today.withDayOfMonth(1)
        PeriodMode.YEAR -> LocalDate.of(today.year, 1, 1)
        PeriodMode.ALL -> LocalDate.MIN
    }
    val endExclusive = today.plusDays(1)

    val dayCounts = mutableMapOf<LocalDate, Int>()
    val monthCounts = mutableMapOf<YearMonth, Int>()
    val yearCounts = mutableMapOf<Int, Int>()
    val tagSet = mutableSetOf<String>()
    val tagCountMap = mutableMapOf<String, Int>()
    var latestTime = 0L
    var earliestTime = Long.MAX_VALUE

    memos.forEach { bean ->
        val time = bean.note.createTime
        val date = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
        if (date < start || date >= endExclusive) return@forEach
        dayCounts[date] = dayCounts.getOrDefault(date, 0) + 1
        val yearMonth = YearMonth.from(date)
        monthCounts[yearMonth] = monthCounts.getOrDefault(yearMonth, 0) + 1
        yearCounts[date.year] = yearCounts.getOrDefault(date.year, 0) + 1
        if (time > latestTime) latestTime = time
        if (time < earliestTime) earliestTime = time
        bean.tagList
            .map { it.tag.trim().removePrefix("#").trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { tag ->
                tagSet.add(tag)
                tagCountMap[tag] = tagCountMap.getOrDefault(tag, 0) + 1
            }
    }

    val noteCount = dayCounts.values.sum()
    val prevCount = when (mode) {
        PeriodMode.MONTH -> memos.countInRange(start.minusMonths(1), start, zone)
        PeriodMode.YEAR -> memos.countInRange(start.minusYears(1), start, zone)
        PeriodMode.ALL -> 0
    }
    // 上一周期 0 篇时环比无从计算（原实现写死 +100%），改为 null 不显示，避免编造
    val deltaPercent = if (prevCount == 0) null else ((noteCount - prevCount) * 100f / prevCount).roundToInt()
    val sinceMillis = if (earliestTime != Long.MAX_VALUE) earliestTime else System.currentTimeMillis()
    val sinceText = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date(sinceMillis))
    val updatedAt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        .format(Date(if (latestTime > 0L) latestTime else System.currentTimeMillis()))

    val bars: List<StatBar>
    val barTotal: Int
    val barAvg: Float
    when (mode) {
        PeriodMode.MONTH -> {
            val symbols = DateFormatSymbols(Locale.getDefault()).shortWeekdays
            val weekdayOrder = intArrayOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
            bars = weekdayOrder.mapIndexed { index, weekday ->
                val date = monday.plusDays(index.toLong())
                StatBar(
                    label = symbols.getOrNull(weekday).orEmpty(),
                    count = dayCounts[date] ?: 0,
                    isCurrent = date == today,
                    isFuture = date > today,
                    isWeekend = index >= 5,
                )
            }
            val elapsed = (today.dayOfWeek.value).coerceAtMost(7)
            barTotal = bars.sumOf { it.count }
            barAvg = if (elapsed > 0) barTotal / elapsed.toFloat() else 0f
        }
        PeriodMode.YEAR -> {
            bars = (1..12).map { month ->
                StatBar(
                    label = "${month}月",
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
            trend = (5 downTo 0).map { back ->
                val weekEnd = today.minusWeeks(back.toLong())
                val weekStart = weekEnd.minusDays(6)
                val count = dayCounts.filterKeys { it in weekStart..weekEnd }.values.sum()
                TrendPoint("${weekStart.monthValue}/${weekStart.dayOfMonth}", count)
            }
            trendRangeLabel = ""
        }
        PeriodMode.YEAR -> {
            trend = (5 downTo 0).map { back ->
                val ym = YearMonth.from(today).minusMonths(back.toLong())
                TrendPoint("${ym.monthValue}月", monthCounts[ym] ?: 0)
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

    return PeriodStats(
        noteCount = noteCount,
        activeDays = dayCounts.size,
        tagCount = tagSet.size,
        deltaPercent = deltaPercent,
        sinceText = sinceText,
        updatedAt = updatedAt,
        bars = bars,
        barTotal = barTotal,
        barAvg = barAvg,
        trend = trend,
        trendRangeLabel = trendRangeLabel,
        topTags = tagCountMap.toList().sortedByDescending { it.second }.take(5),
        tagOccurrenceTotal = tagCountMap.values.sum(),
        heatmapRange = when (mode) {
            PeriodMode.MONTH -> today.withDayOfMonth(1)..today
            PeriodMode.YEAR -> LocalDate.of(today.year, 1, 1)..today
            PeriodMode.ALL -> null
        },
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

/* -------------------------------------------------------------------------- */
/* 通用卡片与分段控件                                                             */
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

/** 圆角方形浅底图标块（边长随密度）+ 同色线性图标（统一设计语言）。 */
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

/** 区块标题右侧的浅底小徽章（共 X 篇 · 日均 / Top 5 / 周期等元信息）。 */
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
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    // 选中：主题色实心；未选中：透明透出容器浅底
                    .background(if (active) palette.brand else Color.Transparent)
                    .clickable { onSelect(mode) }
                    .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS - 1.dp),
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

/* -------------------------------------------------------------------------- */
/* 各区块                                                                       */
/* -------------------------------------------------------------------------- */

@Composable
private fun SummaryCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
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
        PeriodMode.MONTH -> delta?.let {
            stringResource(R.string.stats_vs_last_month, formatDelta(it))
        }
        PeriodMode.YEAR -> delta?.let {
            stringResource(R.string.stats_vs_last_year, formatDelta(it))
        }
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryNumber(
                icon = Icons.AutoMirrored.Outlined.EventNote,
                accent = palette.brand,
                value = stats.noteCount.toString(),
                label = stringResource(countLabel),
                palette = palette,
                modifier = Modifier.weight(1f),
            )
            SummaryDivider(palette)
            SummaryNumber(
                icon = Icons.Outlined.DateRange,
                accent = semantic[2],
                value = stats.activeDays.toString(),
                label = stringResource(R.string.stats_active_days_label),
                palette = palette,
                modifier = Modifier.weight(1f),
            )
            SummaryDivider(palette)
            SummaryNumber(
                icon = Icons.Outlined.LocalOffer,
                accent = semantic[3],
                value = stats.tagCount.toString(),
                label = stringResource(R.string.stats_tag_total),
                palette = palette,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(tokens.spaceL + 2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (badgeText != null) {
                Text(
                    text = badgeArrow + badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColor,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            badgeColor.copy(alpha = if (palette.isDark) 0.18f else 0.10f)
                        )
                        .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.stats_updated_at, stats.updatedAt),
                fontSize = 11.sp,
                color = palette.subText,
            )
        }
    }
}

private fun formatDelta(value: Int): String = (if (value > 0) "+" else "") + value + "%"

@Composable
private fun SummaryDivider(palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(tokens.toolbarHeight + 8.dp)
            .background(palette.divider),
    )
}

@Composable
private fun SummaryNumber(
    icon: ImageVector,
    accent: Color,
    value: String,
    label: String,
    palette: StatsPalette,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalDensityTokens.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        StatIconChip(icon = icon, accent = accent, palette = palette)
        Spacer(Modifier.height(tokens.sectionGap))
        Text(
            text = value,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = palette.text,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.subText,
            maxLines = 1,
        )
    }
}

@Composable
private fun BarCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val titleRes = when (periodMode) {
        PeriodMode.MONTH -> R.string.stats_week_record
        PeriodMode.YEAR -> R.string.stats_year_months
        PeriodMode.ALL -> R.string.stats_all_years
    }
    val summaryText = when (periodMode) {
        PeriodMode.MONTH -> stringResource(R.string.stats_week_summary, stats.barTotal, stats.barAvg)
        PeriodMode.YEAR -> stringResource(R.string.stats_year_summary, stats.barTotal, stats.barAvg)
        PeriodMode.ALL -> stringResource(R.string.stats_all_summary, stats.barTotal, stats.barAvg)
    }
    StatCard(palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(titleRes),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
            Spacer(Modifier.weight(1f))
            MetaPill(text = summaryText, palette = palette)
        }
        Spacer(Modifier.height(tokens.spaceXl))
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
                .height(112.dp),
            horizontalArrangement = Arrangement.spacedBy(columnSpacing),
            verticalAlignment = Alignment.Bottom,
        ) {
            stats.bars.forEach { bar ->
                val barHeight = when {
                    bar.isFuture || bar.count == 0 -> 6.dp
                    else -> (88.dp * (bar.count.toFloat() / maxCount)).coerceAtLeast(12.dp)
                }
                // 当前周期（今天/本月/本年）主题色渐变实色高亮，其余浅一档
                val barBrush = when {
                    bar.isFuture -> Brush.verticalGradient(
                        listOf(palette.track.copy(alpha = 0.5f), palette.track.copy(alpha = 0.5f))
                    )
                    bar.count == 0 -> Brush.verticalGradient(
                        listOf(palette.track, palette.track)
                    )
                    bar.isCurrent -> Brush.verticalGradient(
                        listOf(palette.brand, palette.muted)
                    )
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
                        modifier = Modifier.height(16.dp),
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
}

@Composable
private fun TrendCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
    val tokens = LocalDensityTokens.current
    val titleRes = when (periodMode) {
        PeriodMode.MONTH -> R.string.stats_last_6_weeks
        PeriodMode.YEAR -> R.string.stats_recent_months
        PeriodMode.ALL -> R.string.stats_last_6_years
    }
    val rangeLabel = when (periodMode) {
        PeriodMode.MONTH -> stringResource(R.string.stats_period_month)
        PeriodMode.YEAR -> stats.trendRangeLabel
        PeriodMode.ALL -> stringResource(R.string.stats_period_all)
    }
    StatCard(palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(titleRes),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
            Spacer(Modifier.weight(1f))
            MetaPill(text = rangeLabel, palette = palette)
        }
        Spacer(Modifier.height(tokens.spaceL))
        val trend = stats.trend
        val maxCount = (trend.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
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
                    y = chartHeight - topInset - (point.count.toFloat() / maxCount) * (chartHeight - topInset) * 0.86f,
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
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = linePath,
                    color = palette.brand,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                points.forEachIndexed { index, point ->
                    if (index == points.lastIndex) {
                        // 末点放大：光晕 + 白圈 + 实心点
                        drawCircle(
                            color = palette.brand.copy(alpha = 0.16f),
                            radius = 9.dp.toPx(),
                            center = point,
                        )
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
                )
            }
        }
    }
}

@Composable
private fun TagDistributionCard(
    topTags: List<Pair<String, Int>>,
    totalOccurrences: Int,
    palette: StatsPalette,
) {
    val tokens = LocalDensityTokens.current
    StatCard(palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.stats_tag_distribution),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
            Spacer(Modifier.weight(1f))
            MetaPill(text = stringResource(R.string.stats_top_n, 5), palette = palette)
        }
        Spacer(Modifier.height(tokens.rowPaddingH))
        val displayTags = topTags.take(5)
        if (displayTags.isEmpty()) {
            Text(text = "--", fontSize = 12.sp, color = palette.subText)
        } else {
            val maxCount = displayTags.first().second.coerceAtLeast(1)
            val semantic = statsSemanticColors(palette.isDark)
            displayTags.forEachIndexed { index, (tag, count) ->
                val accent = semantic[index % semantic.size]
                // 占比按全部标签出现次数总和真实计算；条宽仍相对第一名缩放便于比较
                val share = if (totalOccurrences > 0) count * 100f / totalOccurrences else 0f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = tokens.spaceS - 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = TopicUtils.displayTag(tag),
                        modifier = Modifier.width(76.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val ratio = count.toFloat() / maxCount
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(50))
                            // 轨道浅灰圆角（中性灰，明暗适配）
                            .background(
                                palette.subText.copy(alpha = if (palette.isDark) 0.18f else 0.12f)
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(9.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(accent, accent.copy(alpha = 0.72f))
                                    )
                                ),
                        )
                    }
                    Spacer(Modifier.width(tokens.sectionGap))
                    Text(
                        text = formatShare(share),
                        modifier = Modifier.width(44.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                    )
                    Text(
                        text = count.toString(),
                        modifier = Modifier.width(30.dp),
                        fontSize = 12.sp,
                        color = palette.subText,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 占比文案：≥10% 取整，<10% 保留一位小数，避免小占比被四舍五入成 0%。 */
private fun formatShare(share: Float): String =
    if (share >= 9.95f) "${share.roundToInt()}%"
    else String.format(Locale.getDefault(), "%.1f%%", share)

@OptIn(UnstableSaltApi::class)
@Composable
private fun HeatmapCard(range: ClosedRange<LocalDate>?, periodMode: PeriodMode, palette: StatsPalette) {
    StatCard(palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.stats_heatmap),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
            Spacer(Modifier.weight(1f))
            MetaPill(
                text = stringResource(
                    when (periodMode) {
                        PeriodMode.MONTH -> R.string.stats_period_month
                        PeriodMode.YEAR -> R.string.stats_period_year
                        PeriodMode.ALL -> R.string.stats_period_all
                    }
                ),
                palette = palette,
            )
        }
        HeatContent(activeRange = range)
    }
}
