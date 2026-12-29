package com.ldlywt.note.ui.page.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.kizitonwose.calendar.compose.CalendarLayoutInfo
import com.kizitonwose.calendar.compose.HeatMapCalendar
import com.kizitonwose.calendar.compose.heatmapcalendar.HeatMapCalendarState
import com.kizitonwose.calendar.compose.heatmapcalendar.HeatMapWeek
import com.kizitonwose.calendar.compose.heatmapcalendar.rememberHeatMapCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.CalendarMonth
import com.kizitonwose.calendar.core.firstDayOfWeekFromLocale
import com.kizitonwose.calendar.core.yearMonth
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.home.displayText
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.breathing
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class Level {
    Zero, One, Two, Three, Four
}

@Composable
private fun Level.color(): Color {
    val palette = LocalAppPalette.current
    return when (this) {
        Level.Zero -> if (palette.isDark) Color(0xFF2E3330) else Color(0xFFEBEDF0)
        Level.One -> palette.heat[0]
        Level.Two -> palette.heat[1]
        Level.Three -> palette.heat[2]
        Level.Four -> palette.heat[3]
    }
}

@Composable
fun HeatContent(activeRange: ClosedRange<LocalDate>? = null) {
    val tokens = LocalDensityTokens.current
    val noteViewModel = LocalMemosViewModel.current

    val endDate = remember { LocalDate.now() }
    // GitHub only shows contributions for the past 12 months
    val startDate = remember { endDate.minusMonths(12) }
    var selection by remember { mutableStateOf<Pair<LocalDate, Level>?>(null) }
    // 点亮编排只在首屏播（整图 ≤900ms），横滑后新格子不再重播
    val heatStartMs = remember { System.currentTimeMillis() }

    Column(
        modifier = Modifier
            .padding(horizontal = tokens.spaceM)
            .fillMaxWidth()
    ) {
        val state = rememberHeatMapCalendarState(
            startMonth = startDate.yearMonth,
            endMonth = endDate.yearMonth,
            firstVisibleMonth = endDate.yearMonth,
            firstDayOfWeek = firstDayOfWeekFromLocale(),
        )
        HeatMapCalendar(
            modifier = Modifier.padding(vertical = tokens.sectionGap),
            state = state,
            contentPadding = PaddingValues(end = tokens.spaceS - 2.dp),
            dayContent = { day, week ->
                val inRange = activeRange == null || day.date in activeRange
                val level = if (inRange) (noteViewModel.levelMemosMap[day.date] ?: Level.Zero) else Level.Zero
                Day(
                    day = day,
                    startDate = startDate,
                    endDate = endDate,
                    week = week,
                    level = level,
                    selected = selection?.first == day.date,
                    animateLight = System.currentTimeMillis() - heatStartMs < Motion.Heat,
                ) { clicked ->
                    selection = Pair(clicked, noteViewModel.levelMemosMap[clicked] ?: Level.Zero)
                }
            },
            weekHeader = { WeekHeader(it) },
            monthHeader = { MonthHeader(it, endDate, state) },
        )
        CalendarInfo(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.End),
        )
    }
}

@Composable
private fun CalendarInfo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = stringResource(R.string.drawer_heat_less), maxLines = 1, softWrap = false, style = SaltTheme.textStyles.sub.copy(fontSize = 10.sp))
        Level.values().forEach { level ->
            LevelBox(level.color())
        }
        Text(text = stringResource(R.string.drawer_heat_more), maxLines = 1, softWrap = false, style = SaltTheme.textStyles.sub.copy(fontSize = 10.sp))
    }
}

private val daySize = 15.dp

@Composable
private fun Day(
    day: CalendarDay,
    startDate: LocalDate,
    endDate: LocalDate,
    week: HeatMapWeek,
    level: Level,
    selected: Boolean = false,
    animateLight: Boolean = false,
    onClick: (LocalDate) -> Unit,
) {
    val weekDates = week.days.map { it.date }
    if (day.date in startDate..endDate) {
        // 按周逐列点亮：列延迟 45ms + 行延迟 30ms，颜色越深弹性越明显（整图 ≤900ms）
        val column = java.time.temporal.ChronoUnit.WEEKS.between(startDate, day.date)
            .toInt().coerceAtLeast(0)
        val row = day.date.dayOfWeek.value - 1
        LevelBox(
            color = level.color(),
            isToday = day.date == endDate,
            selected = selected,
            enterDelayMs = ((column % 14) * 45 + row * 30).toLong(),
            animateLight = animateLight,
        ) { onClick(day.date) }
    } else if (weekDates.contains(startDate)) {
        LevelBox(Color.Transparent)
    }
}

@Composable
private fun LevelBox(
    color: Color,
    isToday: Boolean = false,
    selected: Boolean = false,
    enterDelayMs: Long = 0L,
    animateLight: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val todayBorder = LocalAppPalette.current.primary
    // 选中日放大一圈（弹簧），今天呼吸光点
    val selectedScale by animateFloatAsState(
        targetValue = if (selected) 1.35f else 1f,
        animationSpec = Motion.cardSpring(),
        label = "heatSelectedScale",
    )
    val animatedColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
        label = "heatColor",
    )
    Box(
        modifier = Modifier
            .motionEnter(
                kind = MotionEnterKind.Heat,
                durationMs = 450,
                delayMs = enterDelayMs,
                enabled = animateLight,
            )
            .then(if (isToday) Modifier.breathing(scaleTo = 1.15f, periodMs = 1600) else Modifier)
            .graphicsLayer { scaleX = selectedScale; scaleY = selectedScale }
            .size(daySize) // Must set a size on the day.
            .padding(2.dp)
            .clip(RoundedCornerShape(3.5.dp))
            .background(color = animatedColor)
            .then(
                if (isToday || selected) {
                    Modifier.border(1.5.dp, todayBorder, RoundedCornerShape(3.5.dp))
                } else {
                    Modifier
                }
            )
            .clickable(enabled = onClick != null) { onClick?.invoke() },
    )
}

@Composable
private fun WeekHeader(dayOfWeek: DayOfWeek) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .height(daySize) // Must set a height on the day of week so it aligns with the day.
            .padding(horizontal = tokens.spaceXs),
    ) {
        Text(
            text = dayOfWeek.displayText(),
            modifier = Modifier.align(Alignment.Center),
            color = SaltTheme.colors.subText,
            fontSize = 8.sp,
        )
    }
}

@Composable
private fun MonthHeader(
    calendarMonth: CalendarMonth,
    endDate: LocalDate,
    state: HeatMapCalendarState,
) {
    val density = LocalDensity.current
    val firstFullyVisibleMonth by remember {
        // Find the first index with at most one box out of bounds.
        derivedStateOf { getMonthWithYear(state.layoutInfo, daySize, density) }
    }
    if (calendarMonth.weekDays.first().first().date <= endDate) {
        val month = calendarMonth.yearMonth
        val title = if (month == firstFullyVisibleMonth) {
            month.displayText(short = true)
        } else {
            month.month.displayText()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 1.dp, start = 2.dp),
        ) {
            Text(text = title, fontSize = 10.sp, color = SaltTheme.colors.subText)
        }
    }
}

// Find the first index with at most one box out of bounds.
private fun getMonthWithYear(
    layoutInfo: CalendarLayoutInfo,
    daySize: Dp,
    density: Density,
): YearMonth? {
    val visibleItemsInfo = layoutInfo.visibleMonthsInfo
    return when {
        visibleItemsInfo.isEmpty() -> null
        visibleItemsInfo.count() == 1 -> visibleItemsInfo.first().month.yearMonth
        else -> {
            val firstItem = visibleItemsInfo.first()
            val daySizePx = with(density) { daySize.toPx() }
            if (
                firstItem.size < daySizePx * 3 || // Ensure the Month + Year text can fit.
                firstItem.offset < layoutInfo.viewportStartOffset && // Ensure the week row size - 1 is visible.
                (layoutInfo.viewportStartOffset - firstItem.offset > daySizePx)
            ) {
                visibleItemsInfo[1].month.yearMonth
            } else {
                firstItem.month.yearMonth
            }
        }
    }
}
