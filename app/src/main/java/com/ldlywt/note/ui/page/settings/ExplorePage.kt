package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.main.DrawerBrandGreen
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.flipYEnter
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 随机漫步 / 回望页：
 * 上半部分是可横向翻阅的「漫步笔记卡片」（对应参考图的卡片 + 分页圆点），
 * 下半部分是「回望」数据卡片：本月柱状图概览、近一年热力图、常想标签气泡云。
 * 视觉语言沿用侧边栏/首页改版的品牌绿 + 圆角卡片，不照抄参考图。
 */
@OptIn(ExperimentalFoundationApi::class, UnstableSaltApi::class)
@Composable
fun ExplorePage(
    navHostController: NavHostController,
    viewModel: ExploreViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
) {
    val tokens = LocalDensityTokens.current
    val noteState = LocalMemosState.current
    val scope = rememberCoroutineScope()
    val autoLink by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val walkNotes = viewModel.shuffledList
    val today = remember { LocalDate.now() }

    // 数据变化时同步漫步卡片中已被编辑的笔记
    LaunchedEffect(noteState.notes) {
        walkNotes.forEach { oldNote ->
            noteState.notes.find { it.note.noteId == oldNote.noteId }?.let { updated ->
                if (oldNote.content != updated.note.content ||
                    oldNote.attachments.size != updated.note.attachments.size
                ) {
                    viewModel.updateNote(updated.note.copy())
                }
            }
        }
    }

    val stats = remember(noteState.notes) { buildWalkStats(noteState.notes, today) }
    val pagerState = rememberPagerState(pageCount = { walkNotes.size })
    var shuffleGeneration by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val motionHaptics = rememberMotionHaptics()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        // 顶部栏：返回 + 页面标题/日期 + 换一批
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(tokens.toolbarHeight + 8.dp)
                .padding(horizontal = tokens.sectionGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onBack?.invoke() ?: navHostController.debouncedPopBackStack() },
                modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = SaltTheme.colors.text,
                )
            }
            Column(modifier = Modifier.padding(start = 2.dp)) {
                Text(
                    text = stringResource(R.string.random_walk),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Text(
                    text = today.format(DateTimeFormatter.ofPattern("M月d日", Locale.getDefault())),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    motionHaptics.light()
                    shuffleGeneration++
                    scope.launch {
                        viewModel.reshuffle()
                        pagerState.scrollToPage(0)
                    }
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shuffle,
                    contentDescription = stringResource(R.string.walk_shuffle),
                    tint = SaltTheme.colors.text,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(tokens.rowPaddingH),
            contentPadding = PaddingValues(start = tokens.spaceL, end = tokens.spaceL, top = tokens.spaceXs, bottom = tokens.space3Xl),
        ) {
            // 1. 漫步卡片 + 分页圆点
            if (walkNotes.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyComponent()
                    }
                }
            } else {
                item {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 0.dp),
                        pageSpacing = 12.dp,
                    ) { page ->
                        val note = walkNotes[page]
                        // 旧笔记翻牌揭晓：页偏移驱动 rotationY 翻转 500ms 量级
                        val pageOffset = pagerState.getOffsetDistanceInPages(page)
                        Box(
                            modifier = Modifier.graphicsLayer {
                                rotationY = pageOffset * -22f
                                scaleX = 1f - kotlin.math.abs(pageOffset) * 0.06f
                                scaleY = 1f - kotlin.math.abs(pageOffset) * 0.06f
                                alpha = 1f - kotlin.math.abs(pageOffset) * 0.25f
                                cameraDistance = 12f * density
                            }
                        ) {
                        androidx.compose.runtime.key(shuffleGeneration, note.noteId) {
                        Box(modifier = Modifier.flipYEnter(durationMs = Motion.Flip)) {
                        WalkNoteCard(
                            note = note,
                            today = today,
                            autoLink = autoLink,
                            navHostController = navHostController,
                            onWriteThought = {
                                navHostController.navigate(Screen.MemoPreview(note.noteId))
                            },
                        )
                        }
                        }
                        }
                    }
                    Spacer(Modifier.height(tokens.rowPaddingH))
                    WalkPageDots(
                        count = walkNotes.size,
                        currentPage = pagerState.currentPage,
                        onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
                    )
                }
            }

            // 2. 「回望」区块标题
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = tokens.spaceS - 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(50))
                            .background(DrawerBrandGreen),
                    )
                    Spacer(Modifier.width(tokens.sectionGap))
                    Text(
                        text = stringResource(R.string.walk_look_back),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = today.format(DateTimeFormatter.ofPattern("yyyy", Locale.getDefault())),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            }

            // 3. 本月概览卡片
            item { Box(modifier = Modifier.motionEnter(index = 1, kind = MotionEnterKind.Up, durationMs = Motion.Card)) { WalkMonthCard(stats = stats, today = today) } }

            // 4. 记录热力图卡片
            item { Box(modifier = Modifier.motionEnter(index = 2, kind = MotionEnterKind.Up, durationMs = Motion.Card)) { WalkHeatmapCard(stats = stats) } }

            // 5. 常想的标签气泡云
            item {
                WalkMindCloudCard(
                    tags = stats.topTags,
                    onTagClick = { navHostController.navigate(Screen.TagDetail(it)) },
                )
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 漫步笔记卡片                                                                 */
/* -------------------------------------------------------------------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalkNoteCard(
    note: Note,
    today: LocalDate,
    autoLink: Boolean,
    navHostController: NavHostController,
    onWriteThought: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val createdDate = Instant.ofEpochMilli(note.createTime)
        .atZone(ZoneId.systemDefault()).toLocalDate()
    val dateText = createdDate.format(DateTimeFormatter.ofPattern("yyyy M.d E", Locale.getDefault()))
    val relativeText = relativeTimeLabel(createdDate, today)
    // AI 摘要等笔记带有 “## 二级标题”，漫步卡片只展示正文，不显示 Markdown 标记。
    val plainContent = remember(note.content) {
        note.content.replace(Regex("(?m)^#{2,6}[ \\t]*"), "")
    }
    val tags = remember(plainContent) { TopicUtils.getTopicListByString(plainContent).map { it.tag } }
    val charCount = plainContent.length
    val hasImage = note.attachments.any { it.type == Attachment.Type.IMAGE }
    val audioCount = note.attachments.count { it.type == Attachment.Type.AUDIO }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DrawerBrandGreen.copy(alpha = 0.08f),
                        SaltTheme.colors.subBackground,
                    ),
                ),
            )
            .clickable { navHostController.navigate(Screen.MemoPreview(note.noteId)) }
            .padding(tokens.spaceL + 2.dp),
    ) {
        // 日期 + 相对时间
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = dateText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = SaltTheme.colors.subText,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "· $relativeText",
                fontSize = 12.sp,
                color = SaltTheme.colors.subText.copy(alpha = 0.85f),
            )
        }

        Spacer(Modifier.height(tokens.spaceM))

        // 正文：简洁浅色布局，不使用内嵌面板或装饰竖线
        Column(modifier = Modifier.weight(1f)) {
            if (!note.noteTitle.isNullOrBlank()) {
                Text(
                    text = note.noteTitle!!,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(tokens.spaceS - 2.dp))
            }
            MarkdownText(
                markdown = plainContent,
                maxLines = 10,
                style = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    color = SaltTheme.colors.text,
                ),
                onTagClick = { navHostController.navigate(Screen.TagDetail(it)) },
                autoLink = autoLink,
            )
            if (tags.isNotEmpty() || hasImage || audioCount > 0) {
                Spacer(Modifier.height(tokens.sectionGap))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                    tags.take(6).forEach { tag ->
                        Text(
                            text = TopicUtils.displayTag(tag),
                            fontSize = 12.sp,
                            color = DrawerBrandGreen,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(DrawerBrandGreen.copy(alpha = 0.10f))
                                .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs)
                                .clickable { navHostController.navigate(Screen.TagDetail(tag)) },
                        )
                    }
                    if (hasImage) {
                        Text(
                            text = "图片",
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SaltTheme.colors.background)
                                .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs),
                        )
                    }
                    if (audioCount > 0) {
                        Text(
                            text = "录音 $audioCount",
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SaltTheme.colors.background)
                                .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(tokens.spaceM))

        // 底部：来源 + 字数 + 写感想
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${stringResource(R.string.walk_inbox)} · ${stringResource(R.string.walk_words, charCount)}",
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.walk_write_thought),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = DrawerBrandGreen,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DrawerBrandGreen.copy(alpha = 0.12f))
                    .clickable(onClick = onWriteThought)
                    .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceS - 1.dp),
            )
        }
    }
}

@Composable
private fun relativeTimeLabel(created: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(created, today).coerceAtLeast(0)
    return when {
        days == 0L -> stringResource(R.string.walk_today)
        days < 30 -> stringResource(R.string.walk_days_ago, days.toInt())
        days < 365 -> stringResource(R.string.walk_months_ago, (days / 30).toInt())
        else -> stringResource(R.string.walk_years_ago, (days / 365).toInt())
    }
}

/** 分页指示器：每批最多 10 张，直接显示全部页码点，当前页为品牌绿长条。 */
@Composable
private fun WalkPageDots(
    count: Int,
    currentPage: Int,
    onSelect: (Int) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(tokens.spaceS - 1.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = index == currentPage
            val dotWidth by animateDpAsState(
                targetValue = if (active) 18.dp else 6.dp,
                animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
                label = "walkDotWidth",
            )
            val dotColor by animateColorAsState(
                targetValue = if (active) DrawerBrandGreen
                else SaltTheme.colors.subText.copy(alpha = 0.28f),
                animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
                label = "walkDotColor",
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .height(6.dp)
                    .width(dotWidth)
                    .background(dotColor)
                    .clickable(enabled = !active) { onSelect(index) },
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 回望：本月概览卡片                                                            */
/* -------------------------------------------------------------------------- */

@Composable
private fun WalkMonthCard(stats: WalkStats, today: LocalDate) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
            .background(
                Brush.verticalGradient(
                    listOf(SaltTheme.colors.subBackground, SaltTheme.colors.background),
                ),
            )
            .padding(tokens.spaceL + 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.walk_this_month),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${today.monthValue}月",
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
            )
        }

        Spacer(Modifier.height(tokens.sectionGap))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stats.thisMonthCount.toString(),
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
                lineHeight = 42.sp,
            )
            Spacer(Modifier.width(tokens.spaceXs))
            Text(
                text = stringResource(R.string.walk_unit_note),
                fontSize = 14.sp,
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(bottom = tokens.spaceS - 2.dp),
            )
            Spacer(Modifier.weight(1f))
            val deltaText = when {
                stats.monthDelta > 0 -> stringResource(R.string.walk_more_than_last_month, stats.monthDelta)
                stats.monthDelta < 0 -> stringResource(R.string.walk_less_than_last_month, -stats.monthDelta)
                else -> stringResource(R.string.walk_same_as_last_month)
            }
            Text(
                text = deltaText,
                fontSize = 11.sp,
                color = DrawerBrandGreen,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DrawerBrandGreen.copy(alpha = 0.10f))
                    .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs + 1.dp)
                    .padding(bottom = 2.dp),
            )
        }

        Spacer(Modifier.height(tokens.spaceL + 2.dp))

        // 本月每日柱状图
        val maxBar = stats.monthDaily.maxOfOrNull { it } ?: 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(tokens.menuItemMinHeight),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            stats.monthDaily.forEach { count ->
                val h = if (count > 0) ((tokens.menuItemMinHeight - 4.dp) * (count.toFloat() / maxBar.coerceAtLeast(1))).coerceAtLeast(6.dp) else 2.dp
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(h)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(if (count > 0) DrawerBrandGreen.copy(alpha = 0.75f) else SaltTheme.colors.subText.copy(alpha = 0.16f))
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = tokens.spaceXs),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "1", fontSize = 10.sp, color = SaltTheme.colors.subText)
            Text(text = "${today.lengthOfMonth()}", fontSize = 10.sp, color = SaltTheme.colors.subText)
        }

        Spacer(Modifier.height(tokens.rowPaddingH))

        // 底部统计：有记录占比 / 天数 / 字数 / 最常写标签 + 一条进度轨迹
        val percent = if (today.dayOfMonth > 0)
            (stats.thisMonthActiveDays * 100f / today.dayOfMonth).roundToInt()
        else 0
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$percent%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DrawerBrandGreen,
                )
                Spacer(Modifier.width(tokens.spaceS - 2.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stats.thisMonthActiveDays}/${today.dayOfMonth} ${stringResource(R.string.walk_days_recorded)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SaltTheme.colors.text,
                    )
                    Text(
                        text = stringResource(R.string.walk_words, stats.thisMonthChars),
                        fontSize = 11.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
                stats.topTag?.let { tag ->
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = TopicUtils.displayTag(tag),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DrawerBrandGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.walk_most_written),
                            fontSize = 11.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
            }
            Spacer(Modifier.height(tokens.sectionGap))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SaltTheme.colors.subText.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percent.coerceIn(0, 100) / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(DrawerBrandGreen.copy(alpha = 0.55f), DrawerBrandGreen),
                            ),
                        ),
                )
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 回望：记录热力图卡片                                                          */
/* -------------------------------------------------------------------------- */

@Composable
private fun WalkHeatmapCard(stats: WalkStats) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
            .background(
                Brush.verticalGradient(
                    listOf(SaltTheme.colors.subBackground, SaltTheme.colors.background),
                ),
            )
            .padding(vertical = tokens.rowPaddingH),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = tokens.spaceL + 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.walk_records),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.walk_past_year, stats.pastYearCount),
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
        }
        HeatContent()
    }
}

/* -------------------------------------------------------------------------- */
/* 回望：常想的标签气泡云                                                        */
/* -------------------------------------------------------------------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalkMindCloudCard(
    tags: List<Pair<String, Int>>,
    onTagClick: (String) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
            .background(
                Brush.verticalGradient(
                    listOf(SaltTheme.colors.subBackground, SaltTheme.colors.background),
                ),
            )
            .padding(tokens.spaceL + 2.dp),
    ) {
        Text(
            text = stringResource(R.string.walk_often_think),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
        )
        if (tags.isEmpty()) {
            Spacer(Modifier.height(tokens.spaceL))
            Text(
                text = stringResource(R.string.no_tag),
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
            )
        } else {
            val maxCount = tags.first().second
            Spacer(Modifier.height(tokens.rowPaddingH))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
            ) {
                tags.take(14).forEachIndexed { index, (tag, count) ->
                    val ratio = count.toFloat() / maxCount.coerceAtLeast(1)
                    val isPrimary = index == 0
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                            .background(
                                if (isPrimary) DrawerBrandGreen
                                else SaltTheme.colors.subBackground,
                            )
                            .border(
                                1.dp,
                                if (isPrimary) Color.Transparent
                                else DrawerBrandGreen.copy(alpha = 0.14f + ratio * 0.18f),
                                RoundedCornerShape(tokens.groupCardCorner - 4.dp),
                            )
                            .clickable { onTagClick(tag) }
                            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS + 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = TopicUtils.displayTag(tag),
                            fontSize = if (isPrimary) 13.sp else 12.sp,
                            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPrimary) Color.White else SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(tokens.spaceS))
                        Text(
                            text = count.toString(),
                            fontSize = 11.sp,
                            color = if (isPrimary) Color.White.copy(alpha = 0.85f) else SaltTheme.colors.subText,
                        )
                    }
                }
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 数据统计                                                                     */
/* -------------------------------------------------------------------------- */

private data class WalkStats(
    val thisMonthCount: Int,
    val thisMonthActiveDays: Int,
    val thisMonthChars: Int,
    val monthDaily: List<Int>,
    val monthDelta: Int,
    val pastYearCount: Int,
    val topTag: String?,
    val topTags: List<Pair<String, Int>>,
)

private fun buildWalkStats(notes: List<NoteShowBean>, today: LocalDate): WalkStats {
    val currentMonth = today.withDayOfMonth(1)
    val monthStartMillis = currentMonth.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val lastMonth = currentMonth.minusMonths(1)
    val lastMonthEndMillis = currentMonth.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val lastMonthStartMillis = lastMonth.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val yearAgoMillis = today.minusYears(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val daysInMonth = today.lengthOfMonth()
    val monthDaily = MutableList(daysInMonth) { 0 }
    val activeDates = mutableSetOf<LocalDate>()
    var thisMonthCount = 0
    var thisMonthChars = 0
    var lastMonthSamePeriod = 0
    var pastYearCount = 0
    val tagCount = mutableMapOf<String, Int>()

    notes.forEach { bean ->
        val note = bean.note
        val date = Instant.ofEpochMilli(note.createTime).atZone(ZoneId.systemDefault()).toLocalDate()
        val chars = (note.noteTitle?.length ?: 0) + note.content.length

        if (note.createTime >= yearAgoMillis) pastYearCount++

        TopicUtils.getTopicListByString(note.content).forEach { tag ->
            tagCount[tag.tag] = (tagCount[tag.tag] ?: 0) + 1
        }

        if (note.createTime >= monthStartMillis) {
            thisMonthCount++
            thisMonthChars += chars
            activeDates.add(date)
            val dayIndex = date.dayOfMonth - 1
            if (dayIndex in monthDaily.indices) monthDaily[dayIndex]++
        } else if (note.createTime in lastMonthStartMillis until lastMonthEndMillis) {
            // 与上月「同期」比较：截至上月同一天
            if (date.dayOfMonth <= today.dayOfMonth) lastMonthSamePeriod++
        }
    }

    val topTags = tagCount.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { it.key to it.value }
    return WalkStats(
        thisMonthCount = thisMonthCount,
        thisMonthActiveDays = activeDates.size,
        thisMonthChars = thisMonthChars,
        monthDaily = monthDaily,
        monthDelta = thisMonthCount - lastMonthSamePeriod,
        pastYearCount = pastYearCount,
        topTag = topTags.firstOrNull()?.first,
        topTags = topTags,
    )
}
