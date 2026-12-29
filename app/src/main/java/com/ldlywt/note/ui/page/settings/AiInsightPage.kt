package com.ldlywt.note.ui.page.settings

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiInsightRange
import com.ldlywt.note.ai.AiInsightViewModel
import com.ldlywt.note.ai.DeepAiInsight
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * AI 洞察页（严格按设计空间 ideamemo-aidong-cha-she-ji）：
 * 深棕信封（星图时间线 + 橙色眼形封印，区别于一封信的奶油信封）选时间段
 * （近 30 天 / 90 天 / 半年 / 一年，默认 90 天）→ 生成中笔记标签碎片飞入、
 * 封印呼吸、已读篇数计数 + 三步进度 → 封印弹开、信封盖翻起、洞察卡升起
 * 展开为可滚动深度报告（核心洞察 + 按月时间线 + 3 个模式带原话 + 盲区 +
 * 反思问题）。底部只有「换一条 / 分享洞察」，无深聊；分享走系统分享纯文字。
 */
private object InsightDesign {
    val orange = Color(0xFFE86A17)
    val orangeDeep = Color(0xFFC85408)
    val orangeSoft = Color(0xFFFDEBD9)
    val orangePale = Color(0xFFFFF3E4)
    val ink = Color(0xFF241812)
    val ink2 = Color(0xFF4A382A)
    val muted = Color(0xFF8A7A6B)
    val line = Color(0xFFEFE3D3)
    val bg = Color(0xFFFBF7F0)
    val dark = Color(0xFF2B1D12)
    val dark2 = Color(0xFF3D2817)
    val cream = Color(0xFFFFD9B3)
    val star = Color(0xFFF2A65A)
    val starSoft = Color(0xFFFFC98F)
    val monthLabel = Color(0xFFC8A87F)
}

/** 页面色板：浅色严格用设计色，深色换等价深棕色，信封与核心卡保持设计色。 */
private data class InsightPalette(
    val bg: Color,
    val ink: Color,
    val ink2: Color,
    val muted: Color,
    val line: Color,
    val card: Color,
    val soft: Color,
    val pale: Color,
)

@Composable
private fun insightPalette(): InsightPalette =
    if (LocalAppPalette.current.isDark) {
        InsightPalette(
            bg = Color(0xFF1E150E),
            ink = Color(0xFFF3E7D7),
            ink2 = Color(0xFFD8C6AE),
            muted = Color(0xFFA68F74),
            line = Color(0xFF3A2B1C),
            card = Color(0xFF2B2015),
            soft = Color(0xFF3D2817),
            pale = Color(0xFF33241A),
        )
    } else {
        InsightPalette(
            bg = InsightDesign.bg,
            ink = InsightDesign.ink,
            ink2 = InsightDesign.ink2,
            muted = InsightDesign.muted,
            line = InsightDesign.line,
            card = Color.White,
            soft = InsightDesign.orangeSoft,
            pale = InsightDesign.orangePale,
        )
    }

private enum class InsightPhase { SEALED, GENERATING, OPENING, REPORT, ERROR }

@Composable
fun AiInsightPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        AiInsightContent(navController = navController)
    }
}

@Composable
private fun AiInsightContent(navController: NavHostController) {
    val palette = insightPalette()
    val context = LocalContext.current
    val viewModel: AiInsightViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsState()
    var range by remember { mutableStateOf(AiInsightRange.DAYS_90) }
    var phase by remember { mutableStateOf(InsightPhase.SEALED) }
    var genStartedAt by remember { mutableLongStateOf(0L) }
    val readProgress = remember { Animatable(0f) }
    val openProgress = remember { Animatable(0f) }
    val reportIn = remember { Animatable(0f) }
    val reportScroll = rememberScrollState()
    val insightScope = rememberCoroutineScope()

    val report = state.deepInsight
    val info = state.insightRangeInfo?.takeIf { it.range == range }
    val totalCount = report?.totalCount ?: info?.totalCount ?: 0
    val startTime = report?.startTime ?: info?.startTime
        ?: (System.currentTimeMillis() - range.days * 86_400_000L)
    val endTime = report?.endTime ?: info?.endTime ?: System.currentTimeMillis()
    val spanText = remember(startTime, endTime) {
        val format = SimpleDateFormat("MM.dd", Locale.US)
        "${format.format(startTime)} – ${format.format(endTime)}"
    }
    val monthLabels = remember(range, startTime, endTime) {
        insightTimelineLabels(range, startTime, endTime)
    }
    val fragments = (report?.fragments ?: info?.fragments).orEmpty()
        .ifEmpty { monthLabels }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearDeepInsight() }
    }
    LaunchedEffect(range) { viewModel.loadInsightRangeInfo(range) }

    fun startGenerate() {
        genStartedAt = System.currentTimeMillis()
        phase = InsightPhase.GENERATING
        viewModel.generateDeepInsight(range)
    }

    // 生成中：已读计数缓慢逼近总篇数（不假装读完），结果回来才补满
    LaunchedEffect(phase) {
        if (phase == InsightPhase.GENERATING) {
            readProgress.snapTo(0f)
            openProgress.snapTo(0f)
            launch {
                readProgress.animateTo(
                    0.92f,
                    tween(16_000, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)),
                )
            }
        }
        if (phase == InsightPhase.REPORT) {
            reportScroll.scrollTo(0)
        }
    }
    // 结果回来：计数补满 → 封印弹开/信封盖翻起/洞察卡升起 → 展开报告
    LaunchedEffect(state.deepInsightLoading, state.deepInsight, state.deepInsightError) {
        when {
            state.deepInsightError != null && phase == InsightPhase.GENERATING ->
                phase = InsightPhase.ERROR
            state.deepInsight != null && phase == InsightPhase.GENERATING -> {
                val elapsed = System.currentTimeMillis() - genStartedAt
                if (elapsed < 1_800L) delay(1_800L - elapsed)
                readProgress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                delay(100)
                phase = InsightPhase.OPENING
                openProgress.animateTo(
                    1f,
                    tween(1_400, easing = CubicBezierEasing(0.22f, 1f, 0.3f, 1f)),
                )
                reportIn.snapTo(0f)
                phase = InsightPhase.REPORT
                // 洞察揭晓总长 2.4s（300+100+1400+600），报告段落随之浮现
                reportIn.animateTo(
                    1f,
                    tween(600, easing = CubicBezierEasing(0.22f, 1f, 0.3f, 1f)),
                )
            }
        }
    }

    val rangeLabel = insightRangeLabel(range)
    val shareTitle = stringResource(
        R.string.ai_insight_share_title, rangeLabel, report?.title.orEmpty(),
    )
    val shareSign = stringResource(R.string.ai_insight_share_sign)
    fun shareInsight() {
        val current = report ?: return
        val text = buildString {
            append(shareTitle).append("\n\n")
            append(current.core.replace("**", "")).append("\n\n")
            append("🧭 ").append(current.question.replace("**", "")).append("\n\n")
            append(shareSign)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, shareTitle)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, shareTitle))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        InsightTopBar(
            navController = navController,
            palette = palette,
            subtitle = when (phase) {
                InsightPhase.SEALED, InsightPhase.ERROR ->
                    stringResource(R.string.ai_insight_page_sub)
                InsightPhase.GENERATING ->
                    stringResource(R.string.ai_insight_generating_sub)
                InsightPhase.OPENING ->
                    stringResource(R.string.ai_insight_generated)
                InsightPhase.REPORT -> stringResource(
                    R.string.ai_insight_report_sub, totalCount, spanText,
                )
            },
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                // 仪式动画点任意处跳过
                .clickable(enabled = phase == InsightPhase.OPENING) {
                    insightScope.launch {
                        openProgress.snapTo(1f)
                        reportIn.snapTo(1f)
                        phase = InsightPhase.REPORT
                    }
                }
        ) {
            if (phase == InsightPhase.REPORT && report != null) {
                InsightReport(
                    report = report,
                    palette = palette,
                    rangeLabel = rangeLabel,
                    spanText = spanText,
                    scrollState = reportScroll,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = reportIn.value
                            translationY = 26.dp.toPx() * (1f - reportIn.value)
                        },
                )
                InsightActionBar(
                    palette = palette,
                    progress = reportIn.value,
                    onAgain = ::startGenerate,
                    onShare = ::shareInsight,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            } else {
                InsightScene(
                    phase = phase,
                    palette = palette,
                    range = range,
                    rangeLabel = rangeLabel,
                    spanText = spanText,
                    totalCount = totalCount,
                    readCount = (totalCount * readProgress.value).toInt()
                        .coerceAtMost(totalCount),
                    readProgress = readProgress.value,
                    openProgress = openProgress.value,
                    fragments = fragments,
                    monthLabels = monthLabels,
                    cardTitle = report?.title
                        ?: stringResource(
                            R.string.ai_insight_sealed_title, insightPastLabel(range),
                        ),
                    errorText = state.deepInsightError.orEmpty(),
                    onRangeChange = { selected ->
                        range = selected
                        if (phase == InsightPhase.ERROR) phase = InsightPhase.SEALED
                    },
                    onStart = ::startGenerate,
                )
            }
        }
    }
}

/** 信封底部星图时间线三点标签：30 天用日期，其余用月份。 */
private fun insightTimelineLabels(
    range: AiInsightRange,
    startTime: Long,
    endTime: Long,
): List<String> {
    val midTime = (startTime + endTime) / 2
    return if (range == AiInsightRange.DAYS_30) {
        val format = SimpleDateFormat("MM.dd", Locale.US)
        listOf(startTime, midTime, endTime).map { format.format(it) }
    } else {
        val zh = Locale.getDefault().language == "zh"
        listOf(startTime, midTime, endTime).map { time ->
            val cal = Calendar.getInstance().apply { timeInMillis = time }
            if (zh) "${cal.get(Calendar.MONTH) + 1}月"
            else SimpleDateFormat("MMM", Locale.US).format(time)
        }
    }
}

@Composable
private fun insightRangeLabel(range: AiInsightRange): String = stringResource(
    when (range) {
        AiInsightRange.DAYS_30 -> R.string.ai_insight_range_30
        AiInsightRange.DAYS_90 -> R.string.ai_insight_range_90
        AiInsightRange.HALF_YEAR -> R.string.ai_insight_range_half
        AiInsightRange.YEAR -> R.string.ai_insight_range_year
    },
)

@Composable
private fun insightPastLabel(range: AiInsightRange): String = stringResource(
    when (range) {
        AiInsightRange.DAYS_30 -> R.string.ai_insight_past_30
        AiInsightRange.DAYS_90 -> R.string.ai_insight_past_90
        AiInsightRange.HALF_YEAR -> R.string.ai_insight_past_half
        AiInsightRange.YEAR -> R.string.ai_insight_past_year
    },
)

/** 顶栏（设计 .appbar）：44dp 白色圆返回钮 + 23sp 标题 + 13sp 副标题。 */
@Composable
private fun InsightTopBar(
    navController: NavHostController,
    palette: InsightPalette,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(3.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(palette.card)
                .clickable { navController.debouncedPopBackStack() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = palette.ink,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.ai_random_insight_title),
                fontSize = 23.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

/** 信封场景：时间段选择 + 深棕信封 + 底部三态（待开启/生成中/开启）。 */
@Composable
private fun InsightScene(
    phase: InsightPhase,
    palette: InsightPalette,
    range: AiInsightRange,
    rangeLabel: String,
    spanText: String,
    totalCount: Int,
    readCount: Int,
    readProgress: Float,
    openProgress: Float,
    fragments: List<String>,
    monthLabels: List<String>,
    cardTitle: String,
    errorText: String,
    onRangeChange: (AiInsightRange) -> Unit,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 22.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 时间段选择（设计 .range-row）：选中深棕底奶油字
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        ) {
            AiInsightRange.entries.forEach { option ->
                val selected = option == range
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (selected) InsightDesign.dark else palette.card)
                        .then(
                            if (selected) {
                                Modifier
                            } else {
                                Modifier.border(1.5.dp, palette.line, RoundedCornerShape(99.dp))
                            },
                        )
                        .clickable(enabled = phase == InsightPhase.SEALED ||
                            phase == InsightPhase.ERROR) { onRangeChange(option) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = insightRangeLabel(option),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) InsightDesign.cream else palette.ink2,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.ai_insight_range_note, rangeLabel),
            fontSize = 12.5.sp,
            lineHeight = 20.sp,
            color = palette.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )

        // 信封区：光晕 + 碎片 + 信封
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 240.dp),
            contentAlignment = Alignment.Center,
        ) {
            val envWidth = minOf(maxWidth * 0.82f, 308.dp)
            val fragScale = (maxWidth.value / 344f).coerceIn(0.8f, 1.15f)
            InsightEnvelope(
                phase = phase,
                openProgress = openProgress,
                envWidth = envWidth,
                monthLabels = monthLabels,
                cardTitle = cardTitle,
            )
            if (phase == InsightPhase.GENERATING) {
                InsightFragments(fragments = fragments, scale = fragScale)
            }
        }

        // 底部三态（设计 .scene-foot，最小高 150）
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (phase) {
                InsightPhase.SEALED -> {
                    Text(
                        text = stringResource(
                            R.string.ai_insight_sealed_title, insightPastLabel(range),
                        ),
                        fontSize = 20.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.ai_insight_sealed_sub),
                        fontSize = 13.5.sp,
                        lineHeight = 22.sp,
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp, bottom = 18.dp),
                    )
                    InsightPrimaryButton(
                        text = stringResource(R.string.ai_insight_start),
                        onClick = onStart,
                    )
                }
                InsightPhase.GENERATING -> {
                    Text(
                        text = stringResource(
                            R.string.ai_insight_generating_span, spanText,
                        ),
                        fontSize = 16.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                    )
                    val countText = stringResource(
                        R.string.ai_insight_read_count, readCount, totalCount,
                    )
                    Text(
                        text = buildAnnotatedString {
                            val number = readCount.toString()
                            val at = countText.indexOf(number)
                            if (at < 0) {
                                append(countText)
                            } else {
                                append(countText.substring(0, at))
                                withStyle(SpanStyle(color = InsightDesign.orange)) {
                                    append(number)
                                }
                                append(countText.substring(at + number.length))
                            }
                        },
                        fontSize = 16.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    InsightSteps(palette = palette, progress = readProgress)
                }
                InsightPhase.OPENING -> {
                    Text(
                        text = stringResource(R.string.ai_insight_generated),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.ai_insight_opening_sub),
                        fontSize = 13.5.sp,
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 7.dp),
                    )
                }
                InsightPhase.ERROR -> {
                    Text(
                        text = errorText,
                        fontSize = 15.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    InsightPrimaryButton(
                        text = stringResource(R.string.ai_random_insight_retry),
                        onClick = onStart,
                    )
                }
                InsightPhase.REPORT -> Unit
            }
        }
    }
}

/** 设计主按钮：橙色胶囊，16.5sp 粗体白字，橙色投影。 */
@Composable
private fun InsightPrimaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                12.dp,
                RoundedCornerShape(99.dp),
                clip = false,
                ambientColor = InsightDesign.orange.copy(alpha = 0.35f),
                spotColor = InsightDesign.orange.copy(alpha = 0.35f),
            )
            .clip(RoundedCornerShape(99.dp))
            .background(InsightDesign.orange)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 生成中三步进度：依次点亮（转圈 → 橙勾），与已读计数进度同步。 */
@Composable
private fun InsightSteps(palette: InsightPalette, progress: Float) {
    val current = when {
        progress >= 1f -> 3
        progress >= 0.62f -> 2
        progress >= 0.3f -> 1
        else -> 0
    }
    val labels = listOf(
        stringResource(R.string.ai_insight_step1),
        stringResource(R.string.ai_insight_step2),
        stringResource(R.string.ai_insight_step3),
    )
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        labels.forEachIndexed { index, label ->
            val done = index < current
            val doing = index == current && progress < 1f
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> InsightDesign.orange
                                doing -> palette.soft
                                else -> palette.line
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        done -> Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        doing -> InsightSpinner()
                        else -> Unit
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        doing -> palette.ink
                        done -> palette.ink2
                        else -> Color(0xFFB9A68F)
                    },
                )
            }
        }
    }
}

@Composable
private fun InsightSpinner() {
    val transition = rememberInfiniteTransition(label = "insight-step-spin")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing)),
        label = "rotation",
    )
    Canvas(modifier = Modifier.size(13.dp)) {
        drawArc(
            color = InsightDesign.orange,
            startAngle = rotation,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

/** 生成中笔记标签碎片：真实高频标签从四角飞入信封，2.9s 循环（设计 .frag）。 */
@Composable
private fun InsightFragments(fragments: List<String>, scale: Float) {
    val dotColors = listOf(
        Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFF0D9488), Color(0xFFD97706),
    )
    // 起点对齐方式 + 飞入位移（设计 f1..f4，px≈dp）
    val slots = listOf(
        Triple(Alignment.TopStart, 118f, 104f),
        Triple(Alignment.TopEnd, -112f, 112f),
        Triple(Alignment.BottomStart, 126f, -64f),
        Triple(Alignment.BottomEnd, -120f, -52f),
    )
    val delays = listOf(0f, 0.7f / 2.9f, 1.4f / 2.9f, 2.05f / 2.9f)
    val transition = rememberInfiniteTransition(label = "insight-fragments")
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_900, easing = LinearEasing)),
        label = "cycle",
    )
    Box(modifier = Modifier.fillMaxSize()) {
        slots.forEachIndexed { index, (alignment, tx, ty) ->
            val label = fragments.getOrNull(index) ?: return@forEachIndexed
            val p = (cycle + delays[index]) % 1f
            val eased = p * p * (3f - 2f * p)
            val chipAlpha = when {
                p < 0.14f -> p / 0.14f
                p > 0.72f -> 1f - (p - 0.72f) / 0.28f
                else -> 1f
            }
            Row(
                modifier = Modifier
                    .align(alignment)
                    .offset(
                        x = (tx * scale * eased).dp,
                        y = (ty * scale * eased).dp,
                    )
                    .rotate(-5f + 9f * eased)
                    .graphicsLayer {
                        val s = 0.9f - 0.35f * eased
                        scaleX = s
                        scaleY = s
                        alpha = chipAlpha
                    }
                    .shadow(8.dp, RoundedCornerShape(10.dp), clip = false)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColors[index]),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = InsightDesign.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp),
                )
            }
        }
    }
}

/**
 * 深棕信封（设计 .envelope，308:212、圆角 20）：
 * 背板深棕渐变 → 洞察卡藏在里面 → 左右折页 + 正面星图时间线 + 月份点 →
 * 信封盖（绕顶边翻 178°）→ 橙色眼形封印（生成中呼吸光晕，开启时弹开淡出）。
 * 待开启/生成中整封浮动摇摆，光晕随状态呼吸。
 */
@Composable
private fun InsightEnvelope(
    phase: InsightPhase,
    openProgress: Float,
    envWidth: androidx.compose.ui.unit.Dp,
    monthLabels: List<String>,
    cardTitle: String,
) {
    val envHeight = envWidth * 212f / 308f
    val transition = rememberInfiniteTransition(label = "insight-envelope")
    val floatCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(
                if (phase == InsightPhase.GENERATING) 1_300 else 2_250,
                easing = FastOutSlowInEasing,
            ),
            RepeatMode.Reverse,
        ),
        label = "floaty",
    )
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1_100, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "breathe",
    )
    val floating = phase == InsightPhase.SEALED || phase == InsightPhase.GENERATING ||
        phase == InsightPhase.ERROR
    // 开启子进度：封印先弹开，信封盖翻起，洞察卡随后升起
    val sealP = (openProgress / 0.3f).coerceIn(0f, 1f)
    val flapP = ((openProgress - 0.08f) / 0.57f).coerceIn(0f, 1f)
    val cardP = ((openProgress - 0.32f) / 0.68f).coerceIn(0f, 1f)

    Box(contentAlignment = Alignment.Center) {
        // 光晕（设计 .glow 320dp 橙色径向）
        Box(
            modifier = Modifier
                .size(320.dp)
                .graphicsLayer {
                    val s = when (phase) {
                        InsightPhase.GENERATING -> 0.92f + 0.14f * breathe
                        else -> 1f
                    }
                    scaleX = s
                    scaleY = s
                    alpha = when (phase) {
                        InsightPhase.GENERATING -> 0.4f + 0.35f * breathe
                        InsightPhase.OPENING -> 1f
                        else -> 0.55f
                    }
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            InsightDesign.orange.copy(alpha = 0.30f),
                            InsightDesign.orange.copy(alpha = 0f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .width(envWidth)
                .height(envHeight)
                .offset(y = if (floating) (-9f * floatCycle).dp else 0.dp)
                .rotate(if (floating) -0.4f + 0.8f * floatCycle else 0f)
                .shadow(
                    26.dp,
                    RoundedCornerShape(20.dp),
                    clip = false,
                    ambientColor = InsightDesign.dark.copy(alpha = 0.35f),
                    spotColor = InsightDesign.dark.copy(alpha = 0.35f),
                ),
        ) {
            // 背板
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to Color(0xFF4A2E18),
                                0.6f to InsightDesign.dark,
                                1f to Color(0xFF1E130B),
                            ),
                        ),
                    ),
            )
            // 信封盖翻过半程后落到洞察卡后面（设计 z-index 切换）
            if (flapP > 0.55f) {
                InsightEnvelopeFlap(flapP)
            }
            // 藏在信封里的洞察卡，开启时升起露出标题
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.92f)
                    .offset(y = envHeight * (0.115f - 0.478f * cardP))
                    .shadow(10.dp, RoundedCornerShape(16.dp), clip = false)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFFFDF8), Color(0xFFFFF3E0)),
                        ),
                    )
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp),
            ) {
                Text(
                    text = stringResource(R.string.ai_insight_card_kicker),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp,
                    color = InsightDesign.orange,
                )
                Text(
                    text = cardTitle,
                    fontSize = 21.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = InsightDesign.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFFF0DFC8)),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFFF0DFC8)),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        InsightDesign.orange,
                        Color(0xFFE9A05B),
                        Color(0xFFC9B294),
                    ).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
            // 左右折页 + 正面 + 星图
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                val w = size.width
                val h = size.height
                // 左右折页
                drawPath(
                    path = Path().apply {
                        moveTo(0f, 0f); lineTo(w * 0.52f, h * 0.54f); lineTo(0f, h); close()
                    },
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF3A2411), Color(0xFF2E1C0E)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                )
                drawPath(
                    path = Path().apply {
                        moveTo(w, 0f); lineTo(w * 0.48f, h * 0.54f); lineTo(w, h); close()
                    },
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF3A2411), Color(0xFF2A190B)),
                        start = Offset(w, 0f),
                        end = Offset(0f, h),
                    ),
                )
                // 正面
                drawPath(
                    path = Path().apply {
                        moveTo(0f, h * 0.34f)
                        lineTo(w * 0.5f, h * 0.68f)
                        lineTo(w, h * 0.34f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    },
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color(0xFF38220F),
                            0.55f to InsightDesign.dark,
                            1f to Color(0xFF241710),
                        ),
                    ),
                )
                // 折痕微光
                val seam = Color(0xFFFFBE78).copy(alpha = 0.14f)
                drawLine(seam, Offset(0f, h * 0.34f), Offset(w * 0.5f, h * 0.68f), 1.2.dp.toPx())
                drawLine(seam, Offset(w, h * 0.34f), Offset(w * 0.5f, h * 0.68f), 1.2.dp.toPx())
                // 星图时间线（设计坐标 308x212 等比缩放）
                fun sx(x: Float) = w * x / 308f
                fun sy(y: Float) = h * y / 212f
                val starPoints = listOf(
                    Offset(sx(38f), sy(128f)),
                    Offset(sx(86f), sy(104f)),
                    Offset(sx(132f), sy(122f)),
                    Offset(sx(196f), sy(92f)),
                    Offset(sx(252f), sy(112f)),
                )
                drawPath(
                    path = Path().apply {
                        moveTo(starPoints.first().x, starPoints.first().y)
                        starPoints.drop(1).forEach { lineTo(it.x, it.y) }
                    },
                    color = InsightDesign.star.copy(alpha = 0.4f),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(3.dp.toPx(), 5.dp.toPx()),
                        ),
                    ),
                )
                val starRadii = listOf(3f, 2.4f, 3.4f, 2.4f, 3f)
                starPoints.forEachIndexed { index, point ->
                    drawCircle(
                        color = if (index % 2 == 0) {
                            InsightDesign.star
                        } else {
                            InsightDesign.starSoft
                        },
                        radius = starRadii[index].dp.toPx() * w / 308.dp.toPx(),
                        center = point,
                    )
                }
                // 四角星光
                fun sparkle(center: Offset, r: Float, color: Color) {
                    val path = Path().apply {
                        moveTo(center.x, center.y - r)
                        quadraticBezierTo(center.x, center.y, center.x + r, center.y)
                        quadraticBezierTo(center.x, center.y, center.x, center.y + r)
                        quadraticBezierTo(center.x, center.y, center.x - r, center.y)
                        quadraticBezierTo(center.x, center.y, center.x, center.y - r)
                        close()
                    }
                    drawPath(path, color)
                }
                sparkle(
                    Offset(sx(262f), sy(140f)),
                    7.6.dp.toPx() * w / 308.dp.toPx(),
                    InsightDesign.starSoft.copy(alpha = 0.9f),
                )
                sparkle(
                    Offset(sx(44f), sy(158f)),
                    5.9.dp.toPx() * w / 308.dp.toPx(),
                    InsightDesign.star.copy(alpha = 0.8f),
                )
            }
            // 底部月份时间点 + 连线
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 41.dp)
                    .width(envWidth * 0.52f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                InsightDesign.star.copy(alpha = 0.55f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(34.dp),
            ) {
                monthLabels.take(3).forEach { label ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .shadow(
                                    4.dp,
                                    CircleShape,
                                    clip = false,
                                    ambientColor = InsightDesign.star.copy(alpha = 0.95f),
                                    spotColor = InsightDesign.star.copy(alpha = 0.95f),
                                )
                                .clip(CircleShape)
                                .background(InsightDesign.star),
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.6.sp,
                            color = InsightDesign.monthLabel,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            // 信封盖（未翻过半程时在正面之上）
            if (flapP <= 0.55f) {
                InsightEnvelopeFlap(flapP)
            }
            // 橙色眼形封印
            InsightSeal(
                generating = phase == InsightPhase.GENERATING,
                sealP = sealP,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = envHeight * 0.47f - 33.dp),
            )
        }
    }
}

/** 信封盖：高 56% 三角盖，绕顶边翻转 178°。 */
@Composable
private fun InsightEnvelopeFlap(flapP: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.56f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0f)
                rotationX = -178f * flapP
                cameraDistance = 14f * density
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = 20.dp.toPx()
            drawPath(
                path = Path().apply {
                    moveTo(0f, r)
                    quadraticBezierTo(0f, 0f, r, 0f)
                    lineTo(w - r, 0f)
                    quadraticBezierTo(w, 0f, w, r)
                    lineTo(w * 0.5f, h)
                    close()
                },
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color(0xFF4E3016),
                        0.78f to Color(0xFF38220F),
                        1f to Color(0xFF2E1C0E),
                    ),
                ),
            )
        }
    }
}

/** 眼形封印：66dp 橙色圆章 + 眼形图标；生成中呼吸光晕，开启时上弹淡出。 */
@Composable
private fun InsightSeal(generating: Boolean, sealP: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "insight-seal")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1_700, easing = FastOutSlowInEasing),
        ),
        label = "pulse",
    )
    Box(
        modifier = modifier
            .size(66.dp)
            .offset(y = (-79f * sealP).dp)
            .graphicsLayer {
                val s = 1f - 0.4f * sealP
                scaleX = s
                scaleY = s
                alpha = 1f - sealP
            },
        contentAlignment = Alignment.Center,
    ) {
        if (generating) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .graphicsLayer {
                        val s = 1f + 0.48f * pulse
                        scaleX = s
                        scaleY = s
                        alpha = 0.45f * (1f - pulse)
                    }
                    .border(2.dp, InsightDesign.orange, CircleShape),
            )
        }
        Canvas(
            modifier = Modifier
                .size(66.dp)
                .shadow(
                    8.dp,
                    CircleShape,
                    clip = false,
                    ambientColor = InsightDesign.orangeDeep.copy(alpha = 0.5f),
                    spotColor = InsightDesign.orangeDeep.copy(alpha = 0.5f),
                ),
        ) {
            val w = size.width
            val cx = w / 2f
            val cy = size.height / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to Color(0xFFFF9A3D),
                        0.58f to InsightDesign.orange,
                        1f to InsightDesign.orangeDeep,
                    ),
                    center = Offset(w * 0.34f, size.height * 0.3f),
                    radius = w * 0.72f,
                ),
                radius = w / 2f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = w / 2f - 1.25.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2.5.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFF923800).copy(alpha = 0.28f),
                radius = w / 2f - 7.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 7.dp.toPx()),
            )
            // 眼形：杏仁轮廓 + 瞳孔
            val eyeW = 13.5.dp.toPx()
            val eyeH = 9.6.dp.toPx()
            drawPath(
                path = Path().apply {
                    moveTo(cx - eyeW, cy)
                    cubicTo(cx - eyeW * 0.52f, cy - eyeH, cx + eyeW * 0.52f, cy - eyeH, cx + eyeW, cy)
                    cubicTo(cx + eyeW * 0.52f, cy + eyeH, cx - eyeW * 0.52f, cy + eyeH, cx - eyeW, cy)
                    close()
                },
                color = InsightDesign.orangePale,
                style = Stroke(width = 2.7.dp.toPx()),
            )
            drawCircle(
                color = InsightDesign.orangePale,
                radius = 4.8.dp.toPx(),
                center = Offset(cx, cy),
            )
            drawCircle(
                color = InsightDesign.orangeDeep,
                radius = 2.dp.toPx(),
                center = Offset(cx, cy),
            )
        }
    }
}

/** 把 AI 文案里的 **加粗** 渲染成强调色粗体，其余原样。 */
private fun insightAnnotated(text: String, boldColor: Color): AnnotatedString =
    buildAnnotatedString {
        var rest = text
        while (true) {
            val start = rest.indexOf("**")
            if (start < 0) {
                append(rest)
                break
            }
            val end = rest.indexOf("**", start + 2)
            if (end < 0) {
                append(rest.replace("**", ""))
                break
            }
            append(rest.substring(0, start))
            withStyle(SpanStyle(color = boldColor, fontWeight = FontWeight.Bold)) {
                append(rest.substring(start + 2, end))
            }
            rest = rest.substring(end + 2)
        }
    }

/**
 * 洞察深度报告（设计 .report）：元信息胶囊 + 大标题 + 深色核心洞察卡 +
 * 按月时间线 + 3 个模式卡（带原话引用）+ 虚线盲区框 + 反思问题 + 依据页脚。
 * 整页可上下滑动，底部留白避开操作栏。
 */
@Composable
private fun InsightReport(
    report: DeepAiInsight,
    palette: InsightPalette,
    rangeLabel: String,
    spanText: String,
    scrollState: androidx.compose.foundation.ScrollState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 118.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            InsightMetaChip(
                text = rangeLabel,
                background = InsightDesign.dark,
                color = InsightDesign.cream,
            )
            InsightMetaChip(
                text = stringResource(
                    R.string.ai_insight_read_chip, report.totalCount,
                ),
                background = palette.soft,
                color = InsightDesign.orangeDeep,
            )
            InsightMetaChip(
                text = spanText,
                background = palette.soft,
                color = InsightDesign.orangeDeep,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = report.title,
            fontSize = 27.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.ink,
        )
        // 核心洞察深色卡
        Box(
            modifier = Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(InsightDesign.dark2, Color(0xFF241710)),
                    ),
                ),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 44.dp, y = (-44).dp)
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                InsightDesign.orange.copy(alpha = 0.5f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier.padding(
                    start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp,
                ),
            ) {
                Text(
                    text = stringResource(R.string.ai_insight_core_kicker),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.8.sp,
                    color = InsightDesign.star,
                )
                Text(
                    text = insightAnnotated(report.core, Color(0xFFFFC98F)),
                    fontSize = 15.5.sp,
                    lineHeight = 29.sp,
                    color = Color(0xFFF7E9D7),
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        // 按月时间线
        InsightSectionHead(
            palette = palette,
            icon = Icons.Outlined.ShowChart,
            title = stringResource(R.string.ai_insight_timeline_title),
            hint = stringResource(R.string.ai_insight_timeline_hint),
        )
        Box(
            modifier = Modifier
                .padding(start = 7.dp)
                .fillMaxWidth(),
        ) {
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 8.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFEBC9A3), InsightDesign.orange),
                            ),
                        ),
                )
            }
            Column(modifier = Modifier.padding(start = 24.dp)) {
                report.timeline.forEachIndexed { index, item ->
                    Box {
                        Box(
                            modifier = Modifier
                                .offset(x = (-29).dp, y = 5.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(palette.card)
                                .border(3.5.dp, InsightDesign.orange, CircleShape),
                        )
                        Column(
                            modifier = Modifier.padding(
                                bottom = if (index == report.timeline.lastIndex) 2.dp else 18.dp,
                            ),
                        ) {
                            Text(
                                text = item.whenLabel,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = InsightDesign.orangeDeep,
                            )
                            Text(
                                text = insightAnnotated(item.what, palette.ink),
                                fontSize = 15.sp,
                                lineHeight = 26.sp,
                                color = palette.ink2,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // 重复出现的模式 ×3
        InsightSectionHead(
            palette = palette,
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(R.string.ai_insight_patterns_title),
            hint = stringResource(
                R.string.ai_insight_patterns_hint, report.patterns.size,
            ),
        )
        report.patterns.forEachIndexed { index, pattern ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(20.dp), clip = false)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.card)
                    .padding(horizontal = 18.dp, vertical = 17.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(23.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(InsightDesign.orange),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = pattern.title,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (pattern.freq.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = pattern.freq,
                            fontSize = 12.sp,
                            color = palette.muted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Text(
                    text = insightAnnotated(pattern.body, palette.ink),
                    fontSize = 14.5.sp,
                    lineHeight = 26.sp,
                    color = palette.ink2,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Column(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.pale)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = "「${pattern.quote}」",
                        fontSize = 13.5.sp,
                        lineHeight = 23.sp,
                        color = palette.ink2,
                    )
                    if (pattern.quoteSource.isNotBlank()) {
                        Text(
                            text = pattern.quoteSource,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.muted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 一个盲区（虚线框）
        InsightSectionHead(
            palette = palette,
            icon = Icons.Outlined.Search,
            title = stringResource(R.string.ai_insight_blind_title),
            hint = null,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.card)
                .drawBehind {
                    drawRoundRect(
                        color = Color(0xFFE4C49A),
                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                            ),
                        ),
                    )
                }
                .padding(18.dp),
        ) {
            Text(
                text = insightAnnotated(report.blindSpot, palette.ink),
                fontSize = 15.sp,
                lineHeight = 28.sp,
                color = palette.ink2,
            )
        }

        // 反思问题
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 26.dp, start = 14.dp, end = 14.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.ai_insight_question_kicker),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                color = InsightDesign.orange,
                textAlign = TextAlign.Center,
            )
            Text(
                text = report.question.replace("**", ""),
                fontSize = 19.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        // 依据页脚
        Column(
            modifier = Modifier
                .padding(top = 22.dp)
                .fillMaxWidth()
                .drawBehind {
                    drawLine(
                        color = palette.line,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(
                    R.string.ai_insight_evidence,
                    report.totalCount,
                    report.sampledCount,
                    spanText,
                ),
                fontSize = 12.5.sp,
                lineHeight = 23.sp,
                color = palette.muted,
                textAlign = TextAlign.Center,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(InsightDesign.orange),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.ai_insight_brand),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    color = palette.ink2,
                )
            }
        }
    }
}

@Composable
private fun InsightMetaChip(text: String, background: Color, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(background)
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun InsightSectionHead(
    palette: InsightPalette,
    icon: ImageVector,
    title: String,
    hint: String?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 26.dp, bottom = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(palette.soft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = InsightDesign.orangeDeep,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 17.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.ink,
            modifier = Modifier.weight(1f),
        )
        if (hint != null) {
            Text(
                text = hint,
                fontSize = 12.sp,
                color = palette.muted,
            )
        }
    }
}

/**
 * 报告底部操作栏（设计 .actionbar）：只有「换一条」+「分享洞察」，无深聊。
 * 渐变底从透明过渡到页面底色，报告展开后滑入。
 */
@Composable
private fun InsightActionBar(
    palette: InsightPalette,
    progress: Float,
    onAgain: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress
                translationY = 80.dp.toPx() * (1f - progress)
            }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to palette.bg.copy(alpha = 0f),
                        0.38f to palette.bg,
                        1f to palette.bg,
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .shadow(6.dp, RoundedCornerShape(99.dp), clip = false)
                .clip(RoundedCornerShape(99.dp))
                .background(palette.card)
                .border(1.5.dp, palette.line, RoundedCornerShape(99.dp))
                .clickable(onClick = onAgain)
                .padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = palette.ink,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.ai_random_insight_again),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.ink,
                maxLines = 1,
                softWrap = false,
            )
        }
        Row(
            modifier = Modifier
                .weight(1.35f)
                .shadow(
                    12.dp,
                    RoundedCornerShape(99.dp),
                    clip = false,
                    ambientColor = InsightDesign.orange.copy(alpha = 0.35f),
                    spotColor = InsightDesign.orange.copy(alpha = 0.35f),
                )
                .clip(RoundedCornerShape(99.dp))
                .background(InsightDesign.orange)
                .clickable(onClick = onShare)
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
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.ai_insight_share),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
