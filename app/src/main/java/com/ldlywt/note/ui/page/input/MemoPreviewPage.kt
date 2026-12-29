package com.ldlywt.note.ui.page.input

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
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
 * 笔记详情页（阅读优先重构）：
 * - 沉浸式悬浮圆钮顶栏，下滑渐显小标题；有图全宽头图横滑，无图日期大字排印头。
 * - 元信息一行：标签胶囊 + 相对时间 · 字数 · 阅读时长。
 * - 评论改「追记」时间线；底部悬浮胶囊栏，点评论展开输入。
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
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            // 头图 / 日期大字头
            item {
                Box(
                    modifier = Modifier.motionEnter(
                        kind = MotionEnterKind.Hero, durationMs = Motion.Page
                    )
                ) {
                    if (images.isNotEmpty()) {
                        HeaderImages(images = images, noteId = note.noteId)
                    } else {
                        DateHeader(createTime = note.createTime)
                    }
                }
            }
            // 元信息 + 标题 + 正文
            item {
                Column(modifier = Modifier.padding(horizontal = tokens.spaceL)) {
                    Spacer(Modifier.height(tokens.spaceL))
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
                        Spacer(Modifier.height(tokens.spaceM))
                        Text(
                            text = note.noteTitle!!,
                            modifier = Modifier.motionEnter(
                                kind = MotionEnterKind.Up, durationMs = Motion.Standard, delayMs = 240L
                            ),
                            fontSize = 26.sp,
                            lineHeight = 36.sp,
                            fontFamily = com.ldlywt.note.component.DesignSerif,
                            fontWeight = FontWeight.Black,
                            color = SaltTheme.colors.text
                        )
                    }
                    if (note.updateTime - note.createTime > 1000) {
                        Spacer(Modifier.height(tokens.spaceS))
                        Text(
                            text = stringResource(R.string.updated_at, relativeTime(note.updateTime)),
                            fontSize = 11.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(tokens.spaceL))
                    Box(
                        modifier = Modifier.motionEnter(
                            kind = MotionEnterKind.Up, durationMs = Motion.Standard, delayMs = 300L
                        )
                    ) {
                    MarkdownText(
                        markdown = note.content,
                        style = SaltTheme.textStyles.paragraph.copy(
                            fontSize = 15.sp,
                            lineHeight = 29.sp,
                            color = SaltTheme.colors.text
                        ),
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
                        modifier = Modifier.padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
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
                            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.soft)
                            .clickable { openAiSkill(Screen.AiImageCard(note.noteId)) }
                            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.ai_skill_image_title),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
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
                    modifier = Modifier.padding(start = tokens.spaceL, end = tokens.spaceL, top = tokens.spaceXl, bottom = tokens.spaceM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.detail_followups),
                        fontSize = 11.sp,
                        fontFamily = com.ldlywt.note.component.DesignMono,
                        letterSpacing = 1.6.sp,
                        color = SaltTheme.colors.subText
                    )
                    Spacer(Modifier.width(tokens.spaceS))
                    Text(
                        text = commentList.size.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.soft)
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
                        modifier = Modifier.padding(horizontal = tokens.spaceL, vertical = tokens.spaceXs)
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

        // 沉浸式顶栏：悬浮圆钮 + 下滑渐显小标题
        Column(
            modifier = Modifier
                .motionEnter(kind = MotionEnterKind.Fade, durationMs = Motion.Standard, delayMs = 200L)
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    if (scrolled) SaltTheme.colors.background.copy(alpha = 0.92f) else Color.Transparent
                )
                .statusBarsPadding()
                .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) {
                    navController.debouncedPopBackStack()
                }
                Spacer(Modifier.width(tokens.sectionGap))
                if (scrolled) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                GlassButton(
                    icon = if (note.isCollected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    desc = stringResource(if (note.isCollected) R.string.note_uncollect else R.string.note_collect),
                    tint = if (note.isCollected) palette.primary else null
                ) {
                    val label = if (note.isCollected) R.string.note_uncollect else R.string.note_collect
                    memosViewModel.insertOrUpdate(note.copy(isCollected = !note.isCollected))
                    toast(label.str)
                }
                Spacer(Modifier.width(tokens.spaceS))
                GlassButton(Icons.Outlined.Share, R.string.share.str) {
                    navController.navigate(Screen.Share(memoId))
                }
                Spacer(Modifier.width(tokens.spaceS))
                GlassButton(Icons.Outlined.Edit, R.string.edit.str) {
                    navController.navigate(Screen.InputDetail(memoId))
                }
                Spacer(Modifier.width(tokens.spaceS))
                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val p = coords.localToScreen(
                            Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
                        )
                        menuAnchorX = p.x.toInt()
                        menuAnchorY = p.y.toInt()
                    }
                ) {
                    GlassButton(Icons.Rounded.MoreHoriz, stringResource(R.string.more)) {
                        menuExpanded = true
                    }
                }
            }
        }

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

        // 底部悬浮胶囊栏 / 展开输入
        Box(
            modifier = Modifier
                // 悬浮胶囊底栏从下方升起（共享展开后 420ms 处落位）
                .motionEnter(kind = MotionEnterKind.Up, durationMs = Motion.Standard, delayMs = 420L)
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM)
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
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SaltTheme.colors.subBackground,
                    shadowElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SaltTheme.colors.stroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = tokens.spaceS, vertical = tokens.spaceS),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCommentInput = true }
                                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = SaltTheme.colors.subText,
                                modifier = Modifier.size(tokens.iconGlyph - 2.dp)
                            )
                            Spacer(Modifier.width(tokens.spaceS))
                            Text(
                                text = stringResource(R.string.detail_followup_hint),
                                fontSize = 14.sp,
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BottomIcon(
                            if (note.isCollected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            if (note.isCollected) palette.primary else SaltTheme.colors.text
                        ) {
                            memosViewModel.insertOrUpdate(note.copy(isCollected = !note.isCollected))
                        }
                        BottomIcon(Icons.Outlined.Share, SaltTheme.colors.text) {
                            navController.navigate(Screen.Share(memoId))
                        }
                        BottomIcon(Icons.Outlined.Edit, SaltTheme.colors.text) {
                            navController.navigate(Screen.InputDetail(memoId))
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun GlassButton(
    icon: ImageVector,
    desc: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    // 外框热区 ≥44dp，内圈视觉直径随密度收一档（同顶栏圆形按钮）
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .shadow(1.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(SaltTheme.colors.background.copy(alpha = 0.92f))
                .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = desc, tint = tint ?: SaltTheme.colors.text, modifier = Modifier.size(tokens.iconGlyph))
        }
    }
}

@Composable
private fun BottomIcon(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(tokens.iconGlyph))
    }
}

/** 有图：全宽头图横滑 + 页码胶囊 + 圆点，底部渐变过渡到背景。 */
@Composable
private fun HeaderImages(images: List<Attachment>, noteId: Long) {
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
                modifier = Modifier.fillMaxSize(),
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

/** 无图：日期大字排印头。 */
@Composable
private fun DateHeader(createTime: Long) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val date = Instant.ofEpochMilli(createTime).atZone(ZoneId.systemDefault()).toLocalDate()
    val weekday = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
    Column(
        modifier = Modifier
            .fillMaxWidth()
.background(SaltTheme.colors.background)
            .statusBarsPadding()
            .padding(start = tokens.spaceL, end = tokens.spaceL, top = 64.dp, bottom = tokens.spaceXs)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = date.dayOfMonth.toString(),
                fontSize = 48.sp,
                lineHeight = 52.sp,
                fontFamily = com.ldlywt.note.component.DesignSerif,
                fontWeight = FontWeight.Black,
                color = SaltTheme.colors.text
            )
            Spacer(Modifier.width(tokens.sectionGap))
            Column(modifier = Modifier.padding(bottom = tokens.spaceS)) {
                Text(
                    text = date.format(DateTimeFormatter.ofPattern("yyyy/MM", Locale.getDefault())),
                    fontSize = 13.sp,
                    fontFamily = com.ldlywt.note.component.DesignMono,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = weekday,
                    fontSize = 12.sp,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** 元信息行：标签胶囊 + 相对时间 · 字数 · 阅读时长。 */
@Composable
private fun MetaRow(memo: NoteShowBean, onTagClick: (String) -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val words = memo.note.content.count { !it.isWhitespace() }
    val readMinutes = max(1, (words + 399) / 400)
    // 与卡片一致：历史数据中「#标签 / 标签」两种形式按规范名去重，并过滤空标签占位
    val displayTags = memo.tagList
        .filter { it.tag.isNotBlank() }
        .distinctBy { it.tag.trim().removePrefix("#") }
    Column {
        if (displayTags.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                items(displayTags, key = { it.tag.trim().removePrefix("#") }) { tag ->
                    Text(
                        text = "#${tag.tag.removePrefix("#")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.soft)
                            .clickable { onTagClick(tag.tag) }
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(tokens.sectionGap))
        }
        Text(
            text = stringResource(
                R.string.detail_meta,
                relativeTime(memo.note.createTime),
                words,
                readMinutes
            ),
            fontSize = 11.sp,
            fontFamily = com.ldlywt.note.component.DesignMono,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 追记时间线单条：左侧轴线 + 节点 + 白卡。 */
@Composable
private fun FollowupItem(comment: NoteShowBean, isLast: Boolean) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.padding(horizontal = tokens.spaceL)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(top = tokens.spaceL)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(palette.primary)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(56.dp)
                        .background(palette.primary.copy(alpha = 0.25f))
                )
            }
        }
        Spacer(Modifier.width(tokens.spaceM))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SaltTheme.colors.subBackground,
            border = androidx.compose.foundation.BorderStroke(1.dp, SaltTheme.colors.stroke),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = tokens.spaceM)
        ) {
            Column(modifier = Modifier.padding(horizontal = tokens.spaceL, vertical = tokens.spaceM)) {
                Text(
                    text = comment.note.content,
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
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
        shape = RoundedCornerShape(16.dp),
        color = SaltTheme.colors.subBackground,
        shadowElevation = 2.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, SaltTheme.colors.stroke),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f).padding(horizontal = tokens.spaceS, vertical = tokens.spaceM),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.detail_followup_hint),
                        fontSize = 14.sp,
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
                        fontSize = 14.sp,
                        color = SaltTheme.colors.text
                    )
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val content = draft.text.trim()
                        if (content.isNotBlank()) onSend(content)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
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
