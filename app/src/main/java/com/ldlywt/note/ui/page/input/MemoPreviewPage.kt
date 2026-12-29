package com.ldlywt.note.ui.page.input

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.AudioPlayback
import com.ldlywt.note.component.AudioPlayerCard
import com.ldlywt.note.component.NoteActionMenu
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.LocalRootNavController
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.settings.RelatedNotesSection
import com.ldlywt.note.ui.page.settings.rememberAiSkillNavigator
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.motionEnterTransition
import com.ldlywt.note.ui.motion.motionExitTransition
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.motion.sharedNoteBounds
import com.ldlywt.note.ui.theme.DocumentTypography
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toMinute
import com.ldlywt.note.utils.toTime
import com.ldlywt.note.utils.toast
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.max

/**
 * 笔记详情页（A 全屏文档版）：
 * - 单行顶栏（返回 + 日期小字/下滑标题 + 收藏/分享/编辑/更多极简图标），无大圆钮、无巨型日期头。
 * - 元信息只出现一次：一行（时间 · 字数 · 阅读时长 · 更新）+ 一行标签 chip。
 * - 正文取消卡片双层边距，全屏文档式铺满（左右 20dp，17sp/30sp），点正文进编辑。
 * - 底栏只留追记入口 + 主题色编辑按钮；追记时间线在正文下方。
 */
@Composable
fun MemoPreviewPage(memoId: Long) {
    val tokens = LocalDensityTokens.current
    val memosViewModel = LocalMemosViewModel.current
    val memo by remember(memoId) { memosViewModel.getNoteShowBeanByIdFlow(memoId) }.collectAsState(initial = null)
    val commentList by remember(memoId) { memosViewModel.getCommentsByParentId(memoId) }.collectAsState(initial = emptyList())
    val navController = LocalRootNavController.current
    val openAiSkill = rememberAiSkillNavigator(navController)
    val allNotes = com.ldlywt.note.ui.page.LocalMemosState.current.notes
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val palette = LocalAppPalette.current
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    var showCommentInput by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    var menuExpanded by remember { mutableStateOf(false) }
    var menuAnchorX by remember { mutableIntStateOf(0) }
    var menuAnchorY by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 160 }
    }

    DisposableEffect(Unit) { onDispose { AudioPlayback.stop() } }

    val currentMemo = memo ?: return
    val note = currentMemo.note
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    val audios = note.attachments.filter { it.type == Attachment.Type.AUDIO }
    val topBarDate = remember(note.createTime) {
        DateTimeFormatter.ofPattern("yyyy/MM/dd EEEE", Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(note.createTime))
    }
    val title = note.noteTitle?.takeIf { it.isNotBlank() }
        ?: note.content.lineSequence().firstOrNull { it.isNotBlank() }?.take(30)
        ?: note.createTime.toTime()


    // 卡片共享元素长成详情页（420ms）；无共享作用域时退化为页面转场
    Box(
        modifier = Modifier
            .fillMaxSize()
            .sharedNoteBounds(note.noteId)
            .background(SaltTheme.colors.background)
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // 单行顶栏（约 52dp）：返回 + 日期小字/下滑标题 + 收藏/分享/编辑/更多
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SaltTheme.colors.background)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) {
                    navController.debouncedPopBackStack()
                }
                if (scrolled) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    )
                } else {
                    Text(
                        text = topBarDate,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    )
                }
                TopIconButton(
                    icon = if (note.isCollected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    desc = stringResource(if (note.isCollected) R.string.note_uncollect else R.string.note_collect),
                    tint = if (note.isCollected) palette.primary else null
                ) {
                    val label = if (note.isCollected) R.string.note_uncollect else R.string.note_collect
                    memosViewModel.insertOrUpdate(note.copy(isCollected = !note.isCollected))
                    toast(label.str)
                }
                TopIconButton(Icons.Outlined.Share, R.string.share.str) {
                    navController.navigate(Screen.Share(memoId))
                }
                TopIconButton(Icons.Outlined.Edit, R.string.edit.str) {
                    navController.navigate(Screen.InputDetail(memoId))
                }
                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val pos = coords.localToScreen(
                            Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
                        )
                        menuAnchorX = pos.x.toInt()
                        menuAnchorY = pos.y.toInt()
                    }
                ) {
                    TopIconButton(Icons.Rounded.MoreHoriz, stringResource(R.string.more)) {
                        menuExpanded = true
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(SaltTheme.colors.stroke))
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 头图（有图才出现）：全宽横滑，点图大图多图左右滑（issue #88）
            if (images.isNotEmpty()) {
                item {
                    Box(
                        modifier = Modifier.motionEnter(
                            kind = MotionEnterKind.Hero, durationMs = Motion.Page
                        )
                    ) {
                        HeaderImages(images = images, noteId = note.noteId, onImageClick = { index ->
                            navController.navigate(
                                Screen.PictureDisplay(images.map { it.path }, index, listOf(note.createTime))
                            )
                        })
                    }
                }
            }
            // 元信息 + 标题 + 正文
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = if (images.isNotEmpty()) 16.dp else 12.dp, bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier.motionEnter(
                            kind = MotionEnterKind.Up, durationMs = Motion.Standard, delayMs = 180L
                        )
                    ) {
                    MetaRow(
                        memo = currentMemo,
                        onTagClick = { navController.navigate(Screen.TagDetail(it)) }
                    )
                    }
                    if (!note.noteTitle.isNullOrBlank()) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = note.noteTitle!!,
                            modifier = Modifier.motionEnter(
                                kind = MotionEnterKind.Up, durationMs = Motion.Standard, delayMs = 240L
                            ),
                            fontSize = DocumentTypography.titleSize,
                            lineHeight = DocumentTypography.titleLineHeight,
                            letterSpacing = DocumentTypography.headingLetterSpacing,
                            fontWeight = DocumentTypography.headingWeight,
                            color = SaltTheme.colors.text
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .motionEnter(
                                kind = MotionEnterKind.Up, durationMs = Motion.Standard, delayMs = 300L
                            )
                            // 点正文进编辑（原地编辑近似；标签/链接点击由 MarkdownText 内部先消费）
                            .motionClickable(pressedScale = 1f) {
                                navController.navigate(Screen.InputDetail(memoId))
                            }
                    ) {
                    MarkdownText(
                        markdown = note.content,
                        style = SaltTheme.textStyles.paragraph.copy(
                            fontSize = DocumentTypography.bodySize,
                            lineHeight = DocumentTypography.bodyLineHeight,
                            letterSpacing = DocumentTypography.bodyLetterSpacing,
                            color = SaltTheme.colors.text
                        ),
                        documentTypography = true,
                        isTextSelectable = true,
                        autoLink = autoLinkEnabled,
                        onTagClick = { navController.navigate(Screen.TagDetail(it)) }
                    )
                    }
                    val place = note.city ?: note.locationInfo
                    if (!place.isNullOrBlank()) {
                        Spacer(Modifier.height(tokens.spaceL))
                        Text(
                            text = "📍 $place",
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            // 语音波形卡（复用现有组件）
            if (audios.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = tokens.spaceM),
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceS)
                    ) {
                        audios.forEach { AudioPlayerCard(attachment = it, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            }
            // 03 截图识卡入口：有图卡手动识别（薪火/Key 门控在跳转时判断）
            if (images.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = tokens.spaceS)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SaltTheme.colors.subBackground)
                            .clickable { openAiSkill(Screen.AiImageCard(note.noteId)) }
                            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.ai_skill_image_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.text,
                        )
                        Spacer(Modifier.width(tokens.spaceS))
                        Text(
                            text = stringResource(R.string.ai_skill_image_sub),
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            // 追记时间线
            item {
                Row(
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = tokens.spaceXl, bottom = tokens.spaceM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.detail_followups),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.subText
                    )
                    Spacer(Modifier.width(tokens.spaceS))
                    Text(
                        text = commentList.size.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SaltTheme.colors.subBackground)
                            .padding(horizontal = tokens.spaceS, vertical = 2.dp)
                    )
                }
            }
            if (commentList.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.detail_no_followup),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = tokens.spaceXs)
                    )
                }
            } else {
                itemsIndexed(commentList, key = { _, it -> it.note.noteId }) { index, comment ->
                    // 追记逐条浮现；新追记从时间线末端生长（animateItem 补位）
                    Box(
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = tween(Motion.Search, easing = Motion.StandardEasing),
                                placementSpec = Motion.cardSpring(),
                                fadeOutSpec = tween(Motion.Standard, easing = Motion.ExitEasing),
                            )
                            .motionEnter(
                                index = index,
                                kind = MotionEnterKind.Up,
                                durationMs = Motion.Standard,
                                delayMs = 380L,
                                staggerStepMs = 90,
                                enabled = index < 4,
                            )
                    ) {
                        FollowupItem(comment = comment, isLast = comment == commentList.last())
                    }
                }
            }
            // 05 相关笔记：详情底部，关系标注 + 建立关联/不相关，无相关隐藏
            item {
                RelatedNotesSection(
                    bean = currentMemo,
                    allNotes = allNotes,
                    onOpenNote = { id -> navController.navigate(Screen.MemoPreview(id)) },
                )
            }
        }

        // 底栏：只留追记入口 + 主题色编辑按钮（收藏/分享已在顶栏，不重复）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SaltTheme.colors.background)
                .navigationBarsPadding()
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(SaltTheme.colors.stroke))
            Box(
                modifier = Modifier
                    .motionEnter(kind = MotionEnterKind.Up, durationMs = Motion.Standard, delayMs = 420L)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                AnimatedContent(
                    targetState = showCommentInput,
                    transitionSpec = {
                        motionEnterTransition(Motion.Search) togetherWith motionExitTransition(Motion.Search)
                    },
                    label = "commentInputExpand",
                ) { expanded ->
                    if (expanded) {
                        CommentInputBar(
                            draft = draft,
                            focusRequester = focusRequester,
                            onDraftChange = { draft = it },
                            onSend = { content ->
                                memosViewModel.insertOrUpdate(
                                    Note(content = content, parentNoteId = note.noteId)
                                )
                                draft = TextFieldValue("")
                                showCommentInput = false
                            }
                        )
                        LaunchedEffect(Unit) { focusRequester.requestFocus() }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SaltTheme.colors.subBackground)
                                    .clickable { showCommentInput = true }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = SaltTheme.colors.subText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.detail_followup_hint),
                                    fontSize = 15.sp,
                                    color = SaltTheme.colors.subText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Row(
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.strong)
                                    .motionClickable {
                                        navController.navigate(Screen.InputDetail(memoId))
                                    }
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = palette.onStrong,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.edit),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onStrong,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
        } // Column（顶栏 + 列表 + 底栏）

        // 更多菜单：复用卡片菜单（分享/导出/收藏/AI标签/复制/删除确认）
        NoteActionMenu(
            expanded = menuExpanded,
            navHostController = navController,
            noteShowBean = currentMemo,
            anchorX = menuAnchorX,
            anchorY = menuAnchorY,
            onCommentClick = { showCommentInput = true },
            onNoteDeleted = { navController.debouncedPopBackStack() },
            onDismissRequest = { menuExpanded = false }
        )
    }
}

/** 顶栏小图标按钮：极简线条、无彩色底，40dp 热区，选中态跟主题色。 */
@Composable
private fun TopIconButton(
    icon: ImageVector,
    desc: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint ?: SaltTheme.colors.text, modifier = Modifier.size(21.dp))
    }
}

/** 有图：全宽头图横滑 + 页码胶囊 + 圆点，底部渐变过渡到背景。 */
@Composable
private fun HeaderImages(images: List<Attachment>, noteId: Long, onImageClick: (Int) -> Unit) {
    val tokens = LocalDensityTokens.current
    var containerAspect by remember(noteId) { mutableFloatStateOf(1.25f) }
    var ratioResolved by remember(noteId) { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { images.size })
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(containerAspect)
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            AsyncImage(
                model = images[page].path,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clickable { onImageClick(page) },
                contentScale = ContentScale.Crop,
                onSuccess = { state ->
                    if (page == 0 && !ratioResolved) {
                        val size = state.painter.intrinsicSize
                        if (size.width > 0f && size.height > 0f) {
                            containerAspect = (size.width / size.height).coerceIn(0.75f, 1.9f)
                            ratioResolved = true
                        }
                    }
                }
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(56.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, SaltTheme.colors.background)
                    )
                )
        )
        if (images.size > 1) {
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = tokens.rowPaddingH),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)
            ) {
                images.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .size(if (i == pagerState.currentPage) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (i == pagerState.currentPage) Color.White
                                else Color.White.copy(alpha = 0.55f)
                            )
                    )
                }
            }
            Text(
                text = "${pagerState.currentPage + 1} / ${images.size}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = com.ldlywt.note.component.DesignMono,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = tokens.spaceL, bottom = tokens.rowPaddingH)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

/** 元信息（只出现一次）：一行时间 · 字数 · 阅读时长（· 更新时间）+ 一行标签 chip。 */
@Composable
private fun MetaRow(memo: NoteShowBean, onTagClick: (String) -> Unit) {
    val palette = LocalAppPalette.current
    val words = memo.note.content.count { !it.isWhitespace() }
    val readMinutes = max(1, (words + 399) / 400)
    // 与卡片一致：历史数据中「#标签 / 标签」两种形式按规范名去重，并过滤空标签占位
    val displayTags = memo.tagList
        .filter { it.tag.isNotBlank() }
        .distinctBy { it.tag.trim().removePrefix("#") }
    val meta = stringResource(
        R.string.detail_meta,
        relativeTime(memo.note.createTime),
        words,
        readMinutes
    ) + if (memo.note.updateTime - memo.note.createTime > 1000) {
        " · " + stringResource(R.string.updated_at, relativeTime(memo.note.updateTime))
    } else ""
    Column {
        Text(
            text = meta,
            fontSize = DocumentTypography.captionSize,
            lineHeight = DocumentTypography.captionLineHeight,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (displayTags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(displayTags, key = { it.tag.trim().removePrefix("#") }) { tag ->
                    Text(
                        text = "#${tag.tag.removePrefix("#")}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SaltTheme.colors.subBackground)
                            .clickable { onTagClick(tag.tag) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/** 追记时间线单条：左侧轴线 + 节点 + 白卡。 */
@Composable
private fun FollowupItem(comment: NoteShowBean, isLast: Boolean) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.padding(horizontal = 20.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(top = tokens.spaceL)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(SaltTheme.colors.subText)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(56.dp)
                        .background(SaltTheme.colors.stroke)
                )
            }
        }
        Spacer(Modifier.width(tokens.spaceM))
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SaltTheme.colors.subBackground,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = tokens.spaceM)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = tokens.spaceL)) {
                Text(
                    text = comment.note.content,
                    fontSize = DocumentTypography.bodySize,
                    lineHeight = DocumentTypography.bodyLineHeight,
                    color = SaltTheme.colors.text
                )
                Spacer(Modifier.height(tokens.spaceS))
                Text(
                    text = relativeTime(comment.note.createTime),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1
                )
            }
        }
    }
}

/** 展开的追记输入栏：胶囊输入 + 主题色小圆发送钮。 */
@Composable
private fun CommentInputBar(
    draft: TextFieldValue,
    focusRequester: FocusRequester,
    onDraftChange: (TextFieldValue) -> Unit,
    onSend: (String) -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SaltTheme.colors.subBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f).padding(horizontal = tokens.spaceS, vertical = tokens.spaceM),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.detail_followup_hint),
                        fontSize = DocumentTypography.bodySize,
                        color = SaltTheme.colors.subText,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = DocumentTypography.bodySize,
                        color = SaltTheme.colors.text
                    )
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        val content = draft.text.trim()
                        if (content.isNotBlank()) onSend(content)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.strong),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.send),
                        tint = palette.onStrong,
                        modifier = Modifier.size(tokens.iconGlyph - 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun relativeTime(timeMillis: Long): String {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(timeMillis).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, LocalDate.now(zone))
    val hourMinute = timeMillis.toMinute()
    return when {
        days == 0L -> stringResource(R.string.note_time_today, hourMinute)
        days == 1L -> stringResource(R.string.note_time_yesterday, hourMinute)
        days in 2L..30L -> stringResource(R.string.note_time_days_ago, days.toInt(), hourMinute)
        else -> timeMillis.toTime()
    }
}
