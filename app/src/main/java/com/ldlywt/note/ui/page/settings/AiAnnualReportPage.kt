package com.ldlywt.note.ui.page.settings

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.motion.LocalReducedMotion
import com.ldlywt.note.ui.motion.gentleSway
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 年度总结报告（严格按设计稿 ideamemo-nian-du-zong-jie-bao-gao）：
 * 8 页横滑——封面 / 总量大数字 / 365 天热力图 / 标签星球 / 深夜时刻 /
 * 记忆回放 / 一封信（奶油纸面）/ 结尾橙色海报。
 * 深暖底 + 主题橙（默认橙）+ 极简线条图标；数字滚动、卡片浮动、柱状生长；
 * 右上角总览 2 列缩略跳转，末页系统分享。全部数字来自真实笔记，
 * 本地统计不发模型、不需要 Key（薪火门控在 AiProGate）。
 * 今年无笔记时回退到最近有笔记的一年；完全无笔记显示空状态封面。
 */

// 设计稿固定深暖色阶（不随深浅模式变，报告本身就是一张海报）
private val AnnualBg = Color(0xFF171009)
private val AnnualBg2 = Color(0xFF241609)
private val AnnualCard = Color(0xFF2A1B10)
private val AnnualCardLine = Color(0xFF45301C)
private val AnnualCream = Color(0xFFFFF6EA)
private val AnnualMuted = Color(0xFFC9A98C)
private val AnnualFaint = Color(0xFF8A6F52)
private val AnnualPaper = Color(0xFFFFF3DF)
private val AnnualInk = Color(0xFF3A2614)

private data class AnnualStats(
    val year: Int,
    val notes: List<NoteShowBean>,
    val totalWords: Int,
    val activeDays: Int,
    val tagCounts: List<Pair<String, Int>>,
    val imageCount: Int,
    val monthly: List<Int>,
    val busiestMonth: Int,
    val dayCounts: Map<LocalDate, Int>,
    val longestStreak: Int,
    val busiestDay: Pair<LocalDate, Int>?,
    val hourly: List<Int>,
    val peakHour: Int,
)

/** 今年优先；今年无笔记回退最近有笔记的年份（报告不编造空年数据）。 */
internal fun annualReportYear(notes: List<NoteShowBean>): Int {
    val zone = ZoneId.systemDefault()
    val years = notes.asSequence()
        .filter { !it.note.isDeleted && it.note.parentNoteId == null }
        .map { Instant.ofEpochMilli(it.note.createTime).atZone(zone).year }
        .toList()
    val current = LocalDate.now().year
    return if (current in years || years.isEmpty()) current else years.max()
}

private fun computeAnnualStats(all: List<NoteShowBean>, year: Int): AnnualStats {
    val zone = ZoneId.systemDefault()
    val notes = all.filter {
        !it.note.isDeleted && it.note.parentNoteId == null &&
            Instant.ofEpochMilli(it.note.createTime).atZone(zone).year == year
    }.sortedBy { it.note.createTime }
    val dates = notes.map {
        Instant.ofEpochMilli(it.note.createTime).atZone(zone).toLocalDate()
    }
    val dayCounts = dates.groupingBy { it }.eachCount()
    val monthly = (1..12).map { m -> dates.count { it.monthValue == m } }
    val hourly = (0..23).map { h ->
        notes.count { Instant.ofEpochMilli(it.note.createTime).atZone(zone).hour == h }
    }
    // 标签规范名：去前导 # 再统一展示，#碎碎记 与 碎碎记 合并计数
    val tagCounts = notes.flatMap { bean ->
        bean.tagList.map { it.tag.trim().trimStart('#') }
            .filter { it.isNotBlank() }.distinct()
    }.groupingBy { it }.eachCount().entries
        .sortedByDescending { it.value }.map { it.key to it.value }
    var streak = 0
    var best = 0
    var cursor = LocalDate.of(year, 1, 1)
    val end = LocalDate.of(year, 12, 31)
    while (!cursor.isAfter(end)) {
        if ((dayCounts[cursor] ?: 0) > 0) {
            streak++
            if (streak > best) best = streak
        } else streak = 0
        cursor = cursor.plusDays(1)
    }
    return AnnualStats(
        year = year,
        notes = notes,
        totalWords = notes.sumOf { (it.note.noteTitle?.length ?: 0) + it.note.content.length },
        activeDays = dayCounts.size,
        tagCounts = tagCounts,
        imageCount = notes.sumOf { bean ->
            bean.note.attachments.count { it.type == Attachment.Type.IMAGE }
        },
        monthly = monthly,
        busiestMonth = (monthly.indices.maxByOrNull { monthly[it] } ?: 0) + 1,
        dayCounts = dayCounts,
        longestStreak = best,
        busiestDay = dayCounts.maxByOrNull { it.value }?.let { it.key to it.value },
        hourly = hourly,
        peakHour = hourly.indices.maxByOrNull { hourly[it] } ?: 0,
    )
}

@Composable
fun AiAnnualReportPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        AnnualReportContent(navController)
    }
}

@Composable
private fun AnnualReportContent(navController: NavHostController) {
    val allNotes = LocalMemosState.current.notes
    val stats = remember(allNotes) {
        computeAnnualStats(allNotes, annualReportYear(allNotes))
    }
    val pagerState = rememberPagerState(pageCount = { 8 })
    val scope = rememberCoroutineScope()
    var showOverview by remember { mutableStateOf(false) }
    val accent = LocalAppPalette.current.strong

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AnnualBg2, AnnualBg))),
    ) {
        // 背景浮动光晕（设计稿卡片浮动感）
        AnnualGlow(accent)
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏：关闭 / 标题 / 总览
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnnualRoundButton(Icons.Outlined.Close, stringResource(R.string.ai_annual_close)) {
                    navController.debouncedPopBackStack()
                }
                Text(
                    text = stringResource(R.string.ai_annual_title, stats.year),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AnnualCream,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                AiHelpButton(
                    AiHelpKind.Annual,
                    size = 42.dp,
                    containerColor = AnnualCard,
                    tintColor = AnnualCream,
                )
                Spacer(modifier = Modifier.width(12.dp))
                AnnualRoundButton(Icons.Outlined.GridView, stringResource(R.string.ai_annual_overview)) {
                    showOverview = true
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { page ->
                val active = pagerState.currentPage == page
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    when (page) {
                        0 -> AnnualCover(stats, accent) {
                            scope.launch { pagerState.animateScrollToPage(1) }
                        }
                        1 -> AnnualTotal(stats, accent, active)
                        2 -> AnnualHeat(stats, accent, active)
                        3 -> AnnualTags(stats, accent)
                        4 -> AnnualHours(stats, accent, active)
                        5 -> AnnualMemory(stats, accent) { id ->
                            navController.navigate(Screen.MemoPreview(id))
                        }
                        6 -> AnnualLetter(stats, accent) {
                            navController.navigate(Screen.AiYearLetter) { launchSingleTop = true }
                        }
                        else -> AnnualEnding(
                            stats, accent,
                            onAgain = { scope.launch { pagerState.animateScrollToPage(0) } },
                        )
                    }
                }
            }

            // 底栏：上一页 / 进度点 + 页码 / 下一页
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnnualRoundButton(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    stringResource(R.string.ai_annual_prev),
                    enabled = pagerState.currentPage > 0,
                ) {
                    scope.launch {
                        pagerState.animateScrollToPage(max(0, pagerState.currentPage - 1))
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(8) { i ->
                            val selected = i == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (selected) 20.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else AnnualCardLine),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.ai_annual_page_of, pagerState.currentPage + 1, 8,
                        ),
                        fontSize = 12.sp,
                        color = AnnualFaint,
                    )
                }
                AnnualRoundButton(
                    Icons.AutoMirrored.Outlined.ArrowForward,
                    stringResource(R.string.ai_annual_next),
                    enabled = pagerState.currentPage < 7,
                ) {
                    scope.launch {
                        pagerState.animateScrollToPage(
                            minOf(7, pagerState.currentPage + 1),
                        )
                    }
                }
            }
        }
    }

    if (showOverview) {
        AnnualOverviewDialog(
            stats = stats,
            accent = accent,
            current = pagerState.currentPage,
            onDismiss = { showOverview = false },
            onPick = { page ->
                showOverview = false
                scope.launch { pagerState.animateScrollToPage(page) }
            },
        )
    }
}

@Composable
private fun AnnualGlow(accent: Color) {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "annualGlow")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reduced) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "annualGlowDrift",
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            color = accent.copy(alpha = 0.16f),
            radius = size.minDimension * 0.52f,
            center = Offset(size.width * (0.86f - 0.05f * drift), size.height * 0.10f),
        )
        drawCircle(
            color = accent.copy(alpha = 0.10f),
            radius = size.minDimension * 0.42f,
            center = Offset(size.width * 0.06f, size.height * (0.86f + 0.04f * drift)),
        )
        // 星点
        val stars = listOf(
            0.14f to 0.18f, 0.72f to 0.28f, 0.34f to 0.08f, 0.90f to 0.52f,
            0.08f to 0.62f, 0.58f to 0.78f, 0.26f to 0.92f, 0.82f to 0.88f,
        )
        stars.forEachIndexed { i, (x, y) ->
            drawCircle(
                color = AnnualCream.copy(alpha = 0.20f + 0.10f * ((i + drift * 2) % 1f)),
                radius = 2.2f,
                center = Offset(size.width * x, size.height * y),
            )
        }
    }
}

@Composable
private fun AnnualRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(AnnualCard.copy(alpha = if (enabled) 1f else 0.45f))
            .border(1.dp, AnnualCardLine, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) AnnualCream else AnnualFaint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun AnnualKicker(text: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = accent,
        )
    }
}

@Composable
private fun AnnualPageTitle(kicker: String, title: String, accent: Color) {
    AnnualKicker(kicker, accent)
    Spacer(modifier = Modifier.height(14.dp))
    Text(
        text = title,
        fontSize = 29.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        color = AnnualCream,
    )
}

/** 数字滚动：进入本页时从 0 滚到真实值（减弱动效时直接显示）。 */
@Composable
private fun AnimatedCount(target: Int, active: Boolean): Int {
    val reduced = LocalReducedMotion.current
    val anim = remember(target) { Animatable(if (reduced) target.toFloat() else 0f) }
    LaunchedEffect(active, target) {
        if (active && !reduced) {
            anim.snapTo(0f)
            anim.animateTo(target.toFloat(), tween(1100, easing = FastOutSlowInEasing))
        }
    }
    return anim.value.roundToInt()
}

private fun formatCount(value: Int): String = "%,d".format(value)

@Composable
private fun AnnualCover(stats: AnnualStats, accent: Color, onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.gentleSway(degrees = 2f, periodMs = 2600)) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = stats.year.toString(),
            fontSize = 86.sp,
            lineHeight = 92.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp,
            color = accent,
        )
        Spacer(modifier = Modifier.height(18.dp))
        if (stats.notes.isEmpty()) {
            Text(
                text = stringResource(R.string.ai_annual_empty_title),
                fontSize = 27.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                color = AnnualCream,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.ai_annual_empty_sub),
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = AnnualMuted,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                text = stringResource(R.string.ai_annual_cover_title),
                fontSize = 29.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                color = AnnualCream,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(
                    R.string.ai_annual_cover_sub, stats.notes.size, stats.activeDays,
                ),
                fontSize = 15.sp,
                lineHeight = 24.sp,
                color = AnnualMuted,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(38.dp))
        Text(
            text = stringResource(R.string.ai_annual_start),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accent)
                .motionClickable(haptic = true, onClick = onStart)
                .padding(horizontal = 40.dp, vertical = 15.dp),
        )
    }
}

@Composable
private fun AnnualStatCell(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AnnualCard)
            .border(1.dp, AnnualCardLine, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(
            text = value,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            color = AnnualCream,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(6.dp).clip(CircleShape).background(accent),
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(text = label, fontSize = 13.sp, color = AnnualMuted, maxLines = 1)
        }
    }
}

@Composable
private fun AnnualTotal(stats: AnnualStats, accent: Color, active: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnnualPageTitle(
            stringResource(R.string.ai_annual_total_kicker),
            stringResource(R.string.ai_annual_total_title),
            accent,
        )
        Spacer(modifier = Modifier.height(30.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = formatCount(AnimatedCount(stats.notes.size, active)),
                fontSize = 76.sp,
                lineHeight = 80.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.ai_annual_notes_unit),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = AnnualMuted,
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnnualStatCell(
                stringResource(R.string.ai_annual_words),
                formatCount(AnimatedCount(stats.totalWords, active)),
                accent, Modifier.weight(1f),
            )
            AnnualStatCell(
                stringResource(R.string.ai_annual_active_days),
                formatCount(AnimatedCount(stats.activeDays, active)),
                accent, Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnnualStatCell(
                stringResource(R.string.ai_annual_tags),
                formatCount(stats.tagCounts.size),
                accent, Modifier.weight(1f),
            )
            AnnualStatCell(
                stringResource(R.string.ai_annual_images),
                formatCount(stats.imageCount),
                accent, Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(30.dp))
        Text(
            text = stringResource(R.string.ai_annual_monthly),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AnnualCream,
        )
        Spacer(modifier = Modifier.height(14.dp))
        AnnualBars(
            values = stats.monthly,
            labels = (1..12).map { it.toString() },
            accent = accent,
            active = active,
            highlightIndex = stats.busiestMonth - 1,
            heightDp = 132,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(
                R.string.ai_annual_busiest_month,
                stats.busiestMonth,
                stats.monthly.getOrElse(stats.busiestMonth - 1) { 0 },
            ),
            fontSize = 13.sp,
            color = AnnualMuted,
        )
    }
}

/** 柱状生长：进入本页时柱子从 0 长到真实高度，最高一根点亮主题色。 */
@Composable
private fun AnnualBars(
    values: List<Int>,
    labels: List<String>,
    accent: Color,
    active: Boolean,
    highlightIndex: Int,
    heightDp: Int,
) {
    val reduced = LocalReducedMotion.current
    val progress = remember(values) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(active, values) {
        if (active && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }
    val maxValue = max(1, values.maxOrNull() ?: 1)
    Row(
        modifier = Modifier.fillMaxWidth().height(heightDp.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEachIndexed { i, value ->
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (value > 0) {
                    Text(
                        text = value.toString(),
                        fontSize = 10.sp,
                        color = if (i == highlightIndex) accent else AnnualFaint,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                val fraction = (value.toFloat() / maxValue) * progress.value
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(max(3f, (heightDp - 34) * fraction).dp)
                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                        .background(
                            if (i == highlightIndex) accent
                            else accent.copy(alpha = 0.38f),
                        ),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = labels.getOrElse(i) { "" },
                    fontSize = 10.sp,
                    color = AnnualFaint,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AnnualHeat(stats: AnnualStats, accent: Color, active: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnnualPageTitle(
            stringResource(R.string.ai_annual_heat_kicker),
            stringResource(R.string.ai_annual_heat_title),
            accent,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.ai_annual_heat_sub),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = AnnualMuted,
        )
        Spacer(modifier = Modifier.height(26.dp))
        // 365 天热力图：53 列 x 7 行，周一为首行
        val firstDay = LocalDate.of(stats.year, 1, 1)
        val leadBlanks = firstDay.dayOfWeek.value - 1
        val daysInYear = if (firstDay.isLeapYear) 366 else 365
        val maxCount = max(1, stats.dayCounts.values.maxOrNull() ?: 1)
        val reduced = LocalReducedMotion.current
        val reveal = remember(stats.year) { Animatable(if (reduced) 1f else 0f) }
        LaunchedEffect(active, stats.year) {
            if (active && !reduced) {
                reveal.snapTo(0f)
                reveal.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AnnualCard)
                .border(1.dp, AnnualCardLine, RoundedCornerShape(20.dp))
                .padding(16.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(168.dp)) {
                val cols = 53
                val gap = 3.dp.toPx()
                val cell = (size.width - gap * (cols - 1)) / cols
                val rowGap = (size.height - cell * 7) / 6f
                val visibleDays = (daysInYear * reveal.value).toInt()
                for (index in 0 until leadBlanks + daysInYear) {
                    val col = index / 7
                    val row = index % 7
                    if (col >= cols) break
                    val dayIndex = index - leadBlanks
                    val count = if (dayIndex in 0 until visibleDays) {
                        stats.dayCounts[firstDay.plusDays(dayIndex.toLong())] ?: 0
                    } else 0
                    val color = if (count == 0) {
                        AnnualCardLine.copy(alpha = 0.55f)
                    } else {
                        lerp(
                            accent.copy(alpha = 0.35f), accent,
                            (count.toFloat() / maxCount).coerceIn(0f, 1f),
                        )
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(col * (cell + gap), row * (cell + rowGap)),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(cell * 0.32f, cell * 0.32f),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnnualStatCell(
                stringResource(R.string.ai_annual_longest_streak),
                "${stats.longestStreak} ${stringResource(R.string.ai_annual_days_unit)}",
                accent, Modifier.weight(1f),
            )
            AnnualStatCell(
                stringResource(R.string.ai_annual_active_rate),
                "${(stats.activeDays * 100f / daysInYear).roundToInt()}%",
                accent, Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        val busiest = stats.busiestDay
        AnnualStatCell(
            stringResource(R.string.ai_annual_busiest_day),
            if (busiest == null) "—" else {
                busiest.first.format(DateTimeFormatter.ofPattern("M/d")) +
                    " · ${busiest.second} ${stringResource(R.string.ai_annual_notes_unit)}"
            },
            accent, Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnnualTags(stats: AnnualStats, accent: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnnualPageTitle(
            stringResource(R.string.ai_annual_tag_kicker),
            stringResource(R.string.ai_annual_tag_title),
            accent,
        )
        Spacer(modifier = Modifier.height(30.dp))
        if (stats.tagCounts.isEmpty()) {
            Text(
                text = stringResource(R.string.ai_annual_tag_empty),
                fontSize = 15.sp,
                lineHeight = 24.sp,
                color = AnnualMuted,
            )
            return@Column
        }
        val top = stats.tagCounts.first()
        // 标签星球：最高频标签居中成星球，其余环绕成卫星
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(230.dp)) {
                drawCircle(
                    color = accent.copy(alpha = 0.14f),
                    radius = size.minDimension / 2f,
                )
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = size.minDimension / 2.7f,
                )
            }
            Box(modifier = Modifier.gentleSway(degrees = 2f, periodMs = 3000)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "#${top.first}",
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AnnualCream,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 36.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.ai_annual_tag_count, top.second),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        val satellites = stats.tagCounts.drop(1).take(11)
        if (satellites.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                satellites.forEachIndexed { i, (tag, count) ->
                    val big = i < 3
                    Text(
                        text = "#$tag · $count",
                        fontSize = if (big) 15.sp else 13.sp,
                        fontWeight = if (big) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (big) AnnualCream else AnnualMuted,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AnnualCard)
                            .border(1.dp, AnnualCardLine, RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
        // Top 5 占比条
        val maxCount = max(1, top.second)
        stats.tagCounts.take(5).forEach { (tag, count) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "#$tag",
                    fontSize = 14.sp,
                    color = AnnualCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(112.dp),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(AnnualCardLine.copy(alpha = 0.6f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(count.toFloat() / maxCount)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = count.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AnnualMuted,
                )
            }
        }
    }
}

@Composable
private fun AnnualHours(stats: AnnualStats, accent: Color, active: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnnualPageTitle(
            stringResource(R.string.ai_annual_hour_kicker),
            stringResource(R.string.ai_annual_hour_title),
            accent,
        )
        Spacer(modifier = Modifier.height(34.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${stats.peakHour}:00",
                fontSize = 64.sp,
                lineHeight = 68.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.ai_annual_peak_hour),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AnnualMuted,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        Spacer(modifier = Modifier.height(28.dp))
        AnnualBars(
            values = stats.hourly,
            labels = (0..23).map { if (it % 3 == 0) it.toString() else "" },
            accent = accent,
            active = active,
            highlightIndex = stats.peakHour,
            heightDp = 168,
        )
        Spacer(modifier = Modifier.height(28.dp))
        val total = max(1, stats.notes.size)
        fun share(range: IntRange): String =
            "${(stats.hourly.slice(range).sum() * 100f / total).roundToInt()}%"
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AnnualStatCell(
                stringResource(R.string.ai_annual_night_share),
                share(0..5), accent, Modifier.weight(1f),
            )
            AnnualStatCell(
                stringResource(R.string.ai_annual_morning_share),
                share(6..11), accent, Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        AnnualStatCell(
            stringResource(R.string.ai_annual_evening_share),
            share(18..23), accent, Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AnnualMemory(
    stats: AnnualStats,
    accent: Color,
    onOpenNote: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnnualPageTitle(
            stringResource(R.string.ai_annual_memory_kicker),
            stringResource(R.string.ai_annual_memory_title),
            accent,
        )
        Spacer(modifier = Modifier.height(28.dp))
        if (stats.notes.isEmpty()) {
            Text(
                text = stringResource(R.string.ai_annual_memory_empty),
                fontSize = 15.sp,
                color = AnnualMuted,
            )
            return@Column
        }
        val picks = remember(stats.notes) {
            val first = stats.notes.first()
            val longest = stats.notes.maxByOrNull {
                (it.note.noteTitle?.length ?: 0) + it.note.content.length
            } ?: first
            val latest = stats.notes.last()
            listOf(first, longest, latest).distinctBy { it.note.noteId }
        }
        val labels = listOf(
            stringResource(R.string.ai_annual_memory_first),
            stringResource(R.string.ai_annual_memory_longest),
            stringResource(R.string.ai_annual_memory_latest),
        )
        picks.forEachIndexed { i, bean ->
            val date = Instant.ofEpochMilli(bean.note.createTime)
                .atZone(ZoneId.systemDefault()).toLocalDate()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(x = if (i == 1) 18.dp else 0.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(AnnualCard)
                    .border(1.dp, AnnualCardLine, RoundedCornerShape(22.dp))
                    .motionClickable(haptic = true) { onOpenNote(bean.note.noteId) }
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("yyyy/M/d")),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = labels.getOrElse(i) { "" },
                        fontSize = 12.sp,
                        color = AnnualFaint,
                        maxLines = 1,
                    )
                }
                val title = bean.note.noteTitle?.takeIf { it.isNotBlank() }
                if (title != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnnualCream,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val excerpt = bean.note.content
                    .replace(Regex("[#>*`_\\[\\]()!]"), "")
                    .replace(Regex("\\s+"), " ").trim()
                if (excerpt.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = excerpt,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = AnnualMuted,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (i != picks.lastIndex) Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun annualKeyword(stats: AnnualStats): String {
    val night = stats.hourly.slice(0..5).sum()
    return when {
        stats.longestStreak >= 30 -> stringResource(R.string.ai_annual_keyword_streak)
        stats.notes.isNotEmpty() && night * 3 >= stats.notes.size ->
            stringResource(R.string.ai_annual_keyword_night)
        stats.tagCounts.isNotEmpty() ->
            stringResource(R.string.ai_annual_keyword_tag, "#${stats.tagCounts.first().first}")
        else -> stringResource(R.string.ai_annual_keyword_grow)
    }
}

@Composable
private fun AnnualLetter(stats: AnnualStats, accent: Color, onAiLetter: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AnnualPageTitle(
            stringResource(R.string.ai_annual_letter_kicker),
            stringResource(R.string.ai_annual_letter_title),
            accent,
        )
        Spacer(modifier = Modifier.height(28.dp))
        // 奶油纸面信纸
        Box(modifier = Modifier.gentleSway(degrees = 0.6f, periodMs = 3400)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(AnnualPaper)
                    .padding(horizontal = 26.dp, vertical = 30.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.MailOutline,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "IdeaMemo · ${stats.year}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = accent,
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(
                        R.string.ai_annual_letter_body,
                        stats.notes.size,
                        stats.activeDays,
                        stats.tagCounts.firstOrNull()?.let { "#${it.first}" }
                            ?: stringResource(R.string.ai_annual_letter_no_tag),
                        stats.busiestMonth,
                    ),
                    fontSize = 17.sp,
                    lineHeight = 30.sp,
                    fontFamily = FontFamily.Serif,
                    color = AnnualInk,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.ai_annual_letter_ai),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(accent)
                .motionClickable(haptic = true, onClick = onAiLetter)
                .padding(vertical = 15.dp),
        )
    }
}

@Composable
private fun AnnualEnding(stats: AnnualStats, accent: Color, onAgain: () -> Unit) {
    val context = LocalContext.current
    val keyword = annualKeyword(stats)
    val shareText = stringResource(
        R.string.ai_annual_share_text,
        stats.year, stats.notes.size, stats.activeDays, stats.longestStreak, keyword,
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        // 结尾橙色海报
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent, lerp(accent, Color(0xFF7A2E00), 0.45f)),
                    ),
                )
                .padding(horizontal = 28.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.ai_annual_end_kicker),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = keyword,
                fontSize = 56.sp,
                lineHeight = 64.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(
                    R.string.ai_annual_end_sub,
                    stats.notes.size, stats.activeDays, stats.longestStreak,
                ),
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "IdeaMemo · ${stats.year}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
        Spacer(modifier = Modifier.height(26.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(accent)
                .motionClickable(haptic = true) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                }
                .padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = stringResource(R.string.ai_annual_share),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(AnnualCard)
                .border(1.dp, AnnualCardLine, RoundedCornerShape(999.dp))
                .motionClickable(haptic = true, onClick = onAgain)
                .padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Replay,
                contentDescription = null,
                tint = AnnualCream,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = stringResource(R.string.ai_annual_again),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AnnualCream,
            )
        }
    }
}

@Composable
private fun AnnualOverviewDialog(
    stats: AnnualStats,
    accent: Color,
    current: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val titles = listOf(
        stringResource(R.string.ai_annual_title, stats.year),
        stringResource(R.string.ai_annual_total_title),
        stringResource(R.string.ai_annual_heat_title),
        stringResource(R.string.ai_annual_tag_title),
        stringResource(R.string.ai_annual_hour_title),
        stringResource(R.string.ai_annual_memory_title),
        stringResource(R.string.ai_annual_letter_title),
        stringResource(R.string.ai_annual_end_kicker),
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(AnnualBg2)
                .border(1.dp, AnnualCardLine, RoundedCornerShape(26.dp))
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.ai_annual_overview),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = AnnualCream,
                    modifier = Modifier.weight(1f),
                )
                AnnualRoundButton(
                    Icons.Outlined.Close, stringResource(R.string.ai_annual_close),
                ) { onDismiss() }
            }
            Spacer(modifier = Modifier.height(18.dp))
            for (row in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (col in 0 until 2) {
                        val index = row * 2 + col
                        val selected = index == current
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) accent.copy(alpha = 0.22f) else AnnualCard)
                                .border(
                                    1.dp,
                                    if (selected) accent else AnnualCardLine,
                                    RoundedCornerShape(18.dp),
                                )
                                .clickable { onPick(index) }
                                .padding(16.dp),
                        ) {
                            Text(
                                text = "0${index + 1}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                color = accent,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = titles[index],
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AnnualCream,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (row != 3) Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
