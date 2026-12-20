package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.LocalMemosState
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.TitleBar
import com.moriafly.salt.ui.UnstableSaltApi
import java.text.DateFormatSymbols
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(UnstableSaltApi::class)
@Composable
fun StatisticsPage(navController: NavHostController) {
    val noteState = LocalMemosState.current
    val memos = noteState.notes

    val stats = remember(memos) { buildStats(memos) }

    // 选中的统计月份（yyyy-MM），默认最近有记录的月份
    var selectedMonth by remember(stats.availableMonths) {
        mutableStateOf(stats.availableMonths.firstOrNull() ?: currentMonthKey())
    }
    val monthStat = remember(selectedMonth, stats) {
        stats.monthly[selectedMonth] ?: emptyMonthStat(selectedMonth)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = { navController.popBackStack() },
            text = stringResource(id = R.string.statistics)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item { PoeticHeader(stats.firstNoteDateStr, stats.daysPassed) }
            item {
                OverviewCard(
                    stat = monthStat,
                    availableMonths = stats.availableMonths,
                    selectedMonth = selectedMonth,
                    onMonthSelected = { selectedMonth = it }
                )
            }
            item { DailyTrendCard(stat = monthStat) }
            item { HeatmapCard() }
            item { YearlyWordTrendCard(monthlyChars = stats.yearlyMonthlyChars) }
            item { InsightsCard(stats.insights) }
            item { TagDistributionSection(stats.topTags) }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 数据模型                                                                     */
/* -------------------------------------------------------------------------- */

private data class DayCount(val day: Int, val count: Int)

private data class MonthStat(
    val key: String,
    val year: Int,
    val month: Int,
    val totalNotes: Int,
    val totalChars: Int,
    val days: List<DayCount>,
    val peakDayNotes: Int,
    val peakDayChars: Int,
    val activeDays: Int,
    val averageNotes: Float
)

private data class Insights(
    val currentStreak: Int,
    val longestStreak: Int,
    val totalActiveDays: Int,
    val dailyAvgChars: Int,
    val totalNotes: Int,
    val totalChars: Int,
    val commonTime: String,
    val activeWeekday: String
)

private data class DashboardStats(
    val availableMonths: List<String>,
    val monthly: Map<String, MonthStat>,
    val yearlyMonthlyChars: List<Int>,
    val insights: Insights,
    val topTags: List<Pair<String, Int>>,
    val firstNoteDateStr: String,
    val daysPassed: Int
)

private fun emptyMonthStat(key: String): MonthStat {
    val parts = key.split("-")
    return MonthStat(
        key = key,
        year = parts.getOrNull(0)?.toIntOrNull() ?: 1970,
        month = parts.getOrNull(1)?.toIntOrNull() ?: 1,
        totalNotes = 0, totalChars = 0, days = emptyList(),
        peakDayNotes = 0, peakDayChars = 0, activeDays = 0, averageNotes = 0f
    )
}

private fun currentMonthKey(): String =
    SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

private fun noteChars(note: com.ldlywt.note.bean.NoteShowBean): Int =
    (note.note.noteTitle?.length ?: 0) + note.note.content.length

private fun buildStats(memos: List<com.ldlywt.note.bean.NoteShowBean>): DashboardStats {
    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    val cal = Calendar.getInstance()

    // 全局按天聚合
    val dayCountMap = mutableMapOf<String, Int>()
    val dayCharMap = mutableMapOf<String, Int>()
    val monthNotesMap = mutableMapOf<String, Int>()
    val monthCharsMap = mutableMapOf<String, Int>()
    val monthDayNotes = mutableMapOf<String, MutableMap<Int, Int>>()
    val monthDayChars = mutableMapOf<String, MutableMap<Int, Int>>()
    val hourMap = mutableMapOf<Int, Int>()
    val weekdayMap = mutableMapOf<Int, Int>()
    val yearMap = mutableMapOf<Int, Int>()
    val thisYear = Calendar.getInstance().get(Calendar.YEAR)

    memos.forEach { bean ->
        val time = bean.note.createTime
        val date = Date(time)
        val dayKey = dayFmt.format(date)
        val monthKey = monthFmt.format(date)
        val chars = noteChars(bean)

        dayCountMap[dayKey] = dayCountMap.getOrDefault(dayKey, 0) + 1
        dayCharMap[dayKey] = dayCharMap.getOrDefault(dayKey, 0) + chars
        monthNotesMap[monthKey] = monthNotesMap.getOrDefault(monthKey, 0) + 1
        monthCharsMap[monthKey] = monthCharsMap.getOrDefault(monthKey, 0) + chars

        cal.timeInMillis = time
        val dom = cal.get(Calendar.DAY_OF_MONTH)
        monthDayNotes.getOrPut(monthKey) { mutableMapOf() }[dom] =
            monthDayNotes.getOrPut(monthKey) { mutableMapOf() }.getOrDefault(dom, 0) + 1
        monthDayChars.getOrPut(monthKey) { mutableMapOf() }[dom] =
            monthDayChars.getOrPut(monthKey) { mutableMapOf() }.getOrDefault(dom, 0) + chars
        hourMap[cal.get(Calendar.HOUR_OF_DAY)] =
            hourMap.getOrDefault(cal.get(Calendar.HOUR_OF_DAY), 0) + 1
        weekdayMap[cal.get(Calendar.DAY_OF_WEEK)] =
            weekdayMap.getOrDefault(cal.get(Calendar.DAY_OF_WEEK), 0) + 1
        if (cal.get(Calendar.YEAR) == thisYear) {
            val m = cal.get(Calendar.MONTH) + 1
            yearMap[m] = yearMap.getOrDefault(m, 0) + chars
        }
    }

    // 每月统计
    val monthly = monthNotesMap.keys.associateWith { key ->
        val cal0 = Calendar.getInstance()
        val parts = key.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: thisYear
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        cal0.clear()
        cal0.set(y, m - 1, 1)
        val daysInMonth = cal0.getActualMaximum(Calendar.DAY_OF_MONTH)
        val notes = monthDayNotes[key] ?: emptyMap()
        val chars = monthDayChars[key] ?: emptyMap()
        val days = (1..daysInMonth).map { DayCount(it, notes[it] ?: 0) }
        val noteCount = monthNotesMap[key] ?: 0
        MonthStat(
            key = key, year = y, month = m,
            totalNotes = noteCount,
            totalChars = monthCharsMap[key] ?: 0,
            days = days,
            peakDayNotes = chars.keys.maxOfOrNull { notes[it] ?: 0 } ?: 0,
            peakDayChars = chars.values.maxOfOrNull { it } ?: 0,
            activeDays = notes.count { it.value > 0 },
            averageNotes = if (daysInMonth > 0) noteCount / daysInMonth.toFloat() else 0f
        )
    }

    // 连续天数
    val activeDates = dayCountMap.keys.sorted()
    fun toDayNumber(key: String): Int {
        val p = key.split("-")
        val c = Calendar.getInstance()
        c.clear()
        c.set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt())
        return (c.timeInMillis / (1000 * 60 * 60 * 24)).toInt()
    }
    var longest = 0
    if (activeDates.isNotEmpty()) {
        var streak = 1
        for (i in 1 until activeDates.size) {
            streak = if (toDayNumber(activeDates[i]) - toDayNumber(activeDates[i - 1]) == 1) streak + 1 else 1
            longest = maxOf(longest, streak)
        }
        longest = maxOf(longest, 1)
    }
    // 当前连续：今天有记录则从今天算，否则从最近有记录的一天算
    var current = 0
    val todayKey = dayFmt.format(Date())
    val anchor = if (dayCountMap.containsKey(todayKey)) todayKey else activeDates.lastOrNull()
    if (anchor != null) {
        var num = toDayNumber(anchor)
        while (true) {
            val c = Calendar.getInstance()
            c.timeInMillis = num.toLong() * 1000 * 60 * 60 * 24
            // 使用正午避免时区导致日期偏移
            c.set(Calendar.HOUR_OF_DAY, 12)
            val key = dayFmt.format(Date(c.timeInMillis))
            if (dayCountMap.containsKey(key)) {
                current++
                num--
            } else break
        }
    }

    val totalNotes = memos.size
    val totalChars = memos.sumOf { noteChars(it) }
    val activeDaysCount = dayCountMap.size
    val commonHour = hourMap.maxByOrNull { it.value }?.key
    val commonTime = if (commonHour != null) String.format(Locale.getDefault(), "%02d:00", commonHour) else "--"
    val activeWeekday = weekdayMap.maxByOrNull { it.value }?.key?.let {
        DateFormatSymbols(Locale.getDefault()).shortWeekdays.getOrNull(it).orEmpty()
    } ?: "--"

    // 归一化标签：统一去掉开头的 #，避免「#使用指南」与「使用指南」被当成两个标签；
    // 每条笔记内去重，过滤空标签。
    val tagMap = mutableMapOf<String, Int>()
    memos.forEach { bean ->
        bean.tagList
            .map { it.tag.trim().removePrefix("#").trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { key ->
                tagMap[key] = tagMap.getOrDefault(key, 0) + 1
            }
    }
    val topTags = tagMap.toList().sortedByDescending { it.second }.take(6)

    val firstNoteTime = memos.minOfOrNull { it.note.createTime } ?: System.currentTimeMillis()
    val firstNoteDateStr = DateFormat.getDateInstance(DateFormat.LONG, Locale.getDefault()).format(Date(firstNoteTime))
    val daysPassed = ((System.currentTimeMillis() - firstNoteTime) / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)

    return DashboardStats(
        availableMonths = monthNotesMap.keys.sortedDescending(),
        monthly = monthly,
        yearlyMonthlyChars = (1..12).map { yearMap[it] ?: 0 },
        insights = Insights(
            currentStreak = current,
            longestStreak = longest,
            totalActiveDays = activeDaysCount,
            dailyAvgChars = if (activeDaysCount > 0) totalChars / activeDaysCount else 0,
            totalNotes = totalNotes,
            totalChars = totalChars,
            commonTime = commonTime,
            activeWeekday = activeWeekday
        ),
        topTags = topTags,
        firstNoteDateStr = firstNoteDateStr,
        daysPassed = daysPassed
    )
}

/* -------------------------------------------------------------------------- */
/* 页面区块                                                                     */
/* -------------------------------------------------------------------------- */

@OptIn(UnstableSaltApi::class)
@Composable
private fun PoeticHeader(firstNoteDateStr: String, daysPassed: Int) {
    RoundedColumn {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            val recordedDaysText = stringResource(id = R.string.stats_recorded_days, daysPassed.toString())
            val startIndex = recordedDaysText.indexOf(daysPassed.toString())
            Text(
                text = buildAnnotatedString {
                    if (startIndex != -1) {
                        append(recordedDaysText.substring(0, startIndex))
                        withStyle(SpanStyle(color = SaltTheme.colors.highlight, fontWeight = FontWeight.Bold, fontSize = 20.sp)) {
                            append(daysPassed.toString())
                        }
                        append(recordedDaysText.substring(startIndex + daysPassed.toString().length))
                    } else {
                        append(recordedDaysText)
                    }
                },
                style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(id = R.string.stats_started_on, firstNoteDateStr),
                style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(id = R.string.stats_poetic_content),
                style = SaltTheme.textStyles.main.copy(
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                    color = SaltTheme.colors.text.copy(alpha = 0.65f),
                    fontStyle = FontStyle.Italic
                ),
                maxLines = 3
            )
        }
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun OverviewCard(
    stat: MonthStat,
    availableMonths: List<String>,
    selectedMonth: String,
    onMonthSelected: (String) -> Unit
) {
    RoundedColumn {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.stats_overview),
                    style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
                )
                var expanded by remember { mutableStateOf(false) }
                Box {
                    androidx.compose.material3.TextButton(onClick = { expanded = true }) {
                        Text(
                            text = String.format(Locale.getDefault(), "%d-%02d", stat.year, stat.month),
                            style = SaltTheme.textStyles.sub.copy(color = SaltTheme.colors.highlight)
                        )
                    }
                    PopupMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        availableMonths.forEach { key ->
                            PopupMenuItem(
                                text = key,
                                onClick = {
                                    expanded = false
                                    onMonthSelected(key)
                                }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                BigStat(
                    value = stat.totalNotes.toString(),
                    label = stringResource(R.string.stats_record_count),
                    modifier = Modifier.weight(1f)
                )
                BigStat(
                    value = formatCount(stat.totalChars),
                    label = stringResource(R.string.stats_word_count),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                BigStat(
                    value = stat.peakDayNotes.toString(),
                    label = stringResource(R.string.stats_peak_day_notes),
                    modifier = Modifier.weight(1f)
                )
                BigStat(
                    value = formatCount(stat.peakDayChars),
                    label = stringResource(R.string.stats_peak_day_chars),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BigStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = SaltTheme.textStyles.main.copy(
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.highlight
            )
        )
        Text(
            text = label,
            style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, color = SaltTheme.colors.subText)
        )
    }
}

private fun formatCount(n: Int): String =
    if (n >= 10000) String.format(Locale.getDefault(), "%.1fk", n / 1000f) else n.toString()

@OptIn(UnstableSaltApi::class)
@Composable
private fun DailyTrendCard(stat: MonthStat) {
    RoundedColumn {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = stringResource(R.string.stats_daily_trend),
                    style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = String.format(Locale.getDefault(), "%d/%02d", stat.year, stat.month),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (stat.days.isEmpty()) {
                Box(
                    modifier = Modifier.height(140.dp).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "--", style = SaltTheme.textStyles.sub)
                }
            } else {
                val accent = SaltTheme.colors.highlight
                val grid = SaltTheme.colors.subText.copy(alpha = 0.25f)
                val maxVal = (stat.days.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
                val avg = stat.averageNotes
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val leftPadding = 4.dp.toPx()
                    val bottomPadding = 18.dp.toPx()
                    val chartHeight = size.height - bottomPadding
                    val n = stat.days.size
                    val slot = (size.width - leftPadding * 2) / n
                    val barWidth = (slot * 0.55f).coerceAtMost(14.dp.toPx())

                    // 横向网格线
                    for (i in 0..3) {
                        val y = chartHeight * i / 3f
                        drawLine(
                            color = grid,
                            start = Offset(leftPadding, y),
                            end = Offset(size.width - leftPadding, y),
                            strokeWidth = 1f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f))
                        )
                    }
                    // 柱状
                    stat.days.forEachIndexed { index, dc ->
                        val x = leftPadding + slot * index + (slot - barWidth) / 2f
                        val barH = if (dc.count > 0) (dc.count.toFloat() / maxVal) * chartHeight * 0.88f else 2f
                        drawLine(
                            color = if (dc.count > 0) accent else grid,
                            start = Offset(x + barWidth / 2f, chartHeight),
                            end = Offset(x + barWidth / 2f, chartHeight - barH),
                            strokeWidth = barWidth,
                            cap = StrokeCap.Round
                        )
                    }
                    // 均值虚线
                    if (avg > 0f) {
                        val avgY = chartHeight - (avg / maxVal) * chartHeight * 0.88f
                        drawLine(
                            color = accent,
                            start = Offset(leftPadding, avgY),
                            end = Offset(size.width - leftPadding, avgY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(1, 5, 10, 15, 20, 25, stat.days.size).distinct().forEach { d ->
                        Text(text = d.toString(), style = SaltTheme.textStyles.sub.copy(fontSize = 10.sp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.stats_average) + ": " + String.format(Locale.getDefault(), "%.1f", avg),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp, color = SaltTheme.colors.highlight)
                )
            }
        }
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun HeatmapCard() {
    RoundedColumn {
        Column(modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 8.dp).fillMaxWidth()) {
            Text(
                text = stringResource(R.string.stats_heatmap),
                style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
            )
        }
        // 复用侧边栏的 GitHub 风格热力图（kizitonwose/calendar）
        HeatContent()
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun YearlyWordTrendCard(monthlyChars: List<Int>) {
    RoundedColumn {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = stringResource(R.string.stats_yearly_word_trend),
                    style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Calendar.getInstance().get(Calendar.YEAR).toString(),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val accent = SaltTheme.colors.highlight
            val grid = SaltTheme.colors.subText.copy(alpha = 0.2f)
            val maxVal = (monthlyChars.maxOrNull() ?: 0).coerceAtLeast(1)
            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                val pad = 6.dp.toPx()
                val bottom = 20.dp.toPx()
                val h = size.height - bottom
                val w = size.width - pad * 2
                // 网格
                for (i in 0..3) {
                    val y = h * i / 3f
                    drawLine(grid, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
                }
                val step = if (monthlyChars.size > 1) w / (monthlyChars.size - 1) else 0f
                val points = monthlyChars.mapIndexed { i, v ->
                    Offset(pad + step * i, h - (v.toFloat() / maxVal) * h * 0.9f)
                }
                if (points.isNotEmpty()) {
                    // 渐变填充
                    val fill = Path().apply {
                        moveTo(points.first().x, h)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, h)
                        close()
                    }
                    drawPath(
                        path = fill,
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0f)),
                            startY = 0f, endY = h
                        )
                    )
                    // 折线
                    val line = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path = line, color = accent, style = Stroke(width = 2.dp.toPx()))
                    // 数据点
                    points.forEach { p ->
                        drawCircle(color = accent, radius = 3.dp.toPx(), center = p)
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                (1..12).forEach { m ->
                    Text(text = m.toString(), style = SaltTheme.textStyles.sub.copy(fontSize = 9.sp))
                }
            }
        }
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun InsightsCard(insights: Insights) {
    RoundedColumn {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Text(
                text = stringResource(R.string.stats_insights),
                style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            val items = listOf(
                stringResource(R.string.stats_current_streak) to insights.currentStreak.toString(),
                stringResource(R.string.stats_total_active_days) to insights.totalActiveDays.toString(),
                stringResource(R.string.stats_daily_avg_chars) to formatCount(insights.dailyAvgChars),
                stringResource(R.string.stats_longest_streak) to insights.longestStreak.toString(),
                stringResource(R.string.stats_record_count) to formatCount(insights.totalNotes),
                stringResource(R.string.stats_word_count) to formatCount(insights.totalChars),
                stringResource(R.string.stats_common_time) to insights.commonTime,
                stringResource(R.string.stats_active_weekday) to insights.activeWeekday
            )
            items.chunked(2).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { (label, value) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SaltTheme.colors.subBackground)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp, color = SaltTheme.colors.subText)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = value,
                                style = SaltTheme.textStyles.main.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SaltTheme.colors.highlight
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun TagDistributionSection(topTags: List<Pair<String, Int>>) {
    RoundedColumn {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Text(
                text = stringResource(R.string.all_tag),
                style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (topTags.isEmpty()) {
                Text(text = "--", style = SaltTheme.textStyles.sub)
            } else {
                val maxCount = topTags.first().second.coerceAtLeast(1)
                topTags.forEach { (tag, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${tag.removePrefix("#")}",
                            modifier = Modifier.width(88.dp),
                            maxLines = 1,
                            style = SaltTheme.textStyles.main.copy(fontSize = 13.sp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(SaltTheme.colors.subBackground)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(count.toFloat() / maxCount)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(SaltTheme.colors.highlight)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = count.toString(),
                            modifier = Modifier.width(28.dp),
                            style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}
