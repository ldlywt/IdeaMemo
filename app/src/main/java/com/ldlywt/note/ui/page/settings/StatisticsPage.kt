package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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

private data class StatBar(val label: String, val count: Int, val isCurrent: Boolean, val isFuture: Boolean)

private data class TrendPoint(val label: String, val count: Int)

private data class PeriodStats(
    val noteCount: Int,
    val activeDays: Int,
    val tagCount: Int,
    val deltaPercent: Int,
    val sinceText: String,
    val updatedAt: String,
    val bars: List<StatBar>,
    val barTotal: Int,
    val barAvg: Float,
    val trend: List<TrendPoint>,
    val trendRangeLabel: String,
    val topTags: List<Pair<String, Int>>,
    val heatmapRange: ClosedRange<LocalDate>?,
)

private data class StatsPalette(
    val brand: Color,
    val softGreen: Color,
    val track: Color,
    val surface: Color,
    val pageBg: Color,
    val divider: Color,
    val text: Color,
    val subText: Color,
)

@Composable
private fun rememberStatsPalette(): StatsPalette {
    val bg = SaltTheme.colors.background
    val appPalette = LocalAppPalette.current
    val dark = appPalette.isDark
    return if (dark) {
        StatsPalette(
            brand = appPalette.primary,
            softGreen = appPalette.muted.copy(alpha = 0.72f),
            track = appPalette.track,
            surface = SaltTheme.colors.subBackground,
            pageBg = bg,
            divider = SaltTheme.colors.subText.copy(alpha = 0.14f),
            text = SaltTheme.colors.text,
            subText = SaltTheme.colors.subText,
        )
    } else {
        StatsPalette(
            brand = appPalette.primary,
            softGreen = appPalette.heat[0],
            track = appPalette.track,
            surface = Color.White,
            pageBg = bg,
            divider = Color(0xFFE7EDE8),
            text = SaltTheme.colors.text,
            subText = SaltTheme.colors.subText,
        )
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
fun StatisticsPage(navController: NavHostController) {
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
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { navController.debouncedPopBackStack() },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = palette.text,
                )
            }
            Spacer(Modifier.width(4.dp))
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        ) {
            item { SummaryCard(stats = stats, periodMode = periodMode, palette = palette) }
            item { BarCard(stats = stats, periodMode = periodMode, palette = palette) }
            item { TrendCard(stats = stats, periodMode = periodMode, palette = palette) }
            item { TagDistributionCard(topTags = stats.topTags, palette = palette) }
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
    val deltaPercent = if (prevCount == 0) 100 else ((noteCount - prevCount) * 100f / prevCount).roundToInt()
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(1.dp, palette.divider, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 18.dp),
        content = content,
    )
}

@Composable
private fun PeriodTabs(
    selected: PeriodMode,
    onSelect: (PeriodMode) -> Unit,
    palette: StatsPalette,
) {
    val modes = listOf(
        PeriodMode.MONTH to R.string.stats_period_month,
        PeriodMode.YEAR to R.string.stats_period_year,
        PeriodMode.ALL to R.string.stats_period_all,
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.track)
            .border(1.dp, palette.divider, RoundedCornerShape(50))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        modes.forEach { (mode, labelRes) ->
            val active = mode == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) palette.brand else Color.Transparent)
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(labelRes),
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) Color.White else palette.subText,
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
    val countLabel = when (periodMode) {
        PeriodMode.MONTH -> R.string.stats_month_added
        PeriodMode.YEAR -> R.string.stats_year_added
        PeriodMode.ALL -> R.string.stats_total_notes
    }
    val deltaText = when (periodMode) {
        PeriodMode.MONTH -> stringResource(R.string.stats_vs_last_month, formatDelta(stats.deltaPercent))
        PeriodMode.YEAR -> stringResource(R.string.stats_vs_last_year, formatDelta(stats.deltaPercent))
        PeriodMode.ALL -> stringResource(R.string.stats_since, stats.sinceText)
    }

    StatCard(palette) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            SummaryNumber(
                value = stats.noteCount.toString(),
                label = stringResource(countLabel),
                accent = false,
                palette = palette,
                modifier = Modifier.weight(1f),
            )
            SummaryNumber(
                value = stats.activeDays.toString(),
                label = stringResource(R.string.stats_active_days_label),
                accent = true,
                palette = palette,
                modifier = Modifier.weight(1f),
            )
            SummaryNumber(
                value = stats.tagCount.toString(),
                label = stringResource(R.string.stats_tag_total),
                accent = false,
                palette = palette,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = deltaText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = palette.brand,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.track)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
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
private fun SummaryNumber(
    value: String,
    label: String,
    accent: Boolean,
    palette: StatsPalette,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = if (accent) palette.brand else palette.text,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.subText,
        )
    }
}

@Composable
private fun BarCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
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
            Text(
                text = summaryText,
                fontSize = 11.sp,
                color = palette.subText,
            )
        }
        Spacer(Modifier.height(20.dp))
        val maxCount = (stats.bars.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            horizontalArrangement = Arrangement.spacedBy(if (stats.bars.size > 7) 4.dp else 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            stats.bars.forEach { bar ->
                val barHeight = when {
                    bar.isFuture || bar.count == 0 -> 8.dp
                    else -> (96.dp * (bar.count.toFloat() / maxCount)).coerceAtLeast(14.dp)
                }
                val barColor = when {
                    bar.isFuture -> palette.track.copy(alpha = 0.55f)
                    bar.count == 0 -> palette.track
                    bar.isCurrent || bar.count == maxCount -> palette.brand
                    else -> palette.softGreen
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(barColor),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (stats.bars.size > 7) 4.dp else 10.dp),
        ) {
            stats.bars.forEach { bar ->
                Text(
                    text = bar.label,
                    modifier = Modifier.weight(1f),
                    fontSize = if (stats.bars.size > 7) 9.sp else 11.sp,
                    fontWeight = if (bar.isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (bar.isCurrent) palette.brand else palette.subText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TrendCard(stats: PeriodStats, periodMode: PeriodMode, palette: StatsPalette) {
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
            Text(
                text = rangeLabel,
                fontSize = 11.sp,
                color = palette.subText,
            )
        }
        Spacer(Modifier.height(16.dp))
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
            if (points.isNotEmpty()) {
                val fillPath = Path().apply {
                    moveTo(points.first().x, chartHeight)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, chartHeight)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.softGreen.copy(alpha = 0.45f), palette.softGreen.copy(alpha = 0.02f)),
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
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                points.forEachIndexed { index, point ->
                    if (index == points.lastIndex) {
                        drawCircle(color = palette.brand, radius = 4.dp.toPx(), center = point)
                    } else {
                        drawCircle(color = palette.surface, radius = 3.5.dp.toPx(), center = point)
                        drawCircle(color = palette.brand, radius = 2.dp.toPx(), center = point)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            trend.forEach { point ->
                Text(
                    text = point.label,
                    fontSize = 11.sp,
                    color = palette.subText,
                )
            }
        }
    }
}

@Composable
private fun TagDistributionCard(topTags: List<Pair<String, Int>>, palette: StatsPalette) {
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
            Text(
                text = stringResource(R.string.stats_top_n, 5),
                fontSize = 11.sp,
                color = palette.subText,
            )
        }
        Spacer(Modifier.height(14.dp))
        val displayTags = topTags.take(5)
        if (displayTags.isEmpty()) {
            Text(text = "--", fontSize = 12.sp, color = palette.subText)
        } else {
            val maxCount = displayTags.first().second.coerceAtLeast(1)
            displayTags.forEach { (tag, count) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = TopicUtils.displayTag(tag),
                        modifier = Modifier.width(84.dp),
                        fontSize = 12.sp,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val ratio = count.toFloat() / maxCount
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.track),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.brand.copy(alpha = 0.38f + 0.62f * ratio)),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = count.toString(),
                        modifier = Modifier.width(28.dp),
                        fontSize = 12.sp,
                        color = palette.subText,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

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
            Text(
                text = stringResource(
                    when (periodMode) {
                        PeriodMode.MONTH -> R.string.stats_period_month
                        PeriodMode.YEAR -> R.string.stats_period_year
                        PeriodMode.ALL -> R.string.stats_period_all
                    }
                ),
                fontSize = 11.sp,
                color = palette.subText,
            )
        }
        HeatContent(activeRange = range)
    }
}
