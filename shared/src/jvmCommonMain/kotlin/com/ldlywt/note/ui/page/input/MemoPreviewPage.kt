package com.ldlywt.note.ui.page.input

import com.ldlywt.note.component.MarkdownText
import com.ldlywt.note.ui.theme.AppTheme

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
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.platform.AudioPlayback
import com.ldlywt.note.component.AudioPlayerCard
import com.ldlywt.note.component.NoteActionMenu
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.LocalRootNavController
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toMinute
import com.ldlywt.note.utils.toTime
import com.ldlywt.note.utils.toast
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.utils.coilImageModel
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
fun MemoPreviewPage(
    memoId: Long,
    // 桌面三栏右栏嵌入（阶段 5b）：返回/删除后关闭右栏而非 pop 导航栈
    embedded: Boolean = false,
    onClose: (() -> Unit)? = null,
) {
    val memosViewModel = LocalMemosViewModel.current
    val memo by remember(memoId) { memosViewModel.getNoteShowBeanByIdFlow(memoId) }.collectAsState(initial = null)
    val commentList by remember(memoId) { memosViewModel.getCommentsByParentId(memoId) }.collectAsState(initial = emptyList())
    val navController = LocalRootNavController.current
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


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .imePadding()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            // 头图 / 日期大字头
            item {
                if (images.isNotEmpty()) {
                    HeaderImages(images = images, noteId = note.noteId)
                } else {
                    DateHeader(createTime = note.createTime)
                }
            }
            // 元信息 + 标题 + 正文
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(16.dp))
                    MetaRow(
                        memo = currentMemo,
                        onTagClick = { navController.navigate(Screen.TagDetail(it)) }
                    )
                    if (!note.noteTitle.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = note.noteTitle!!,
                            fontSize = 24.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.colors.text
                        )
                    }
                    if (note.updateTime - note.createTime > 1000) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.updated_at, relativeTime(note.updateTime)),
                            fontSize = 11.sp,
                            color = AppTheme.colors.subText,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    MarkdownText(
                        markdown = note.content,
                        style = AppTheme.textStyles.paragraph.copy(
                            fontSize = 16.5.sp,
                            lineHeight = 28.sp,
                            color = AppTheme.colors.text
                        ),
                        isTextSelectable = true,
                        autoLink = autoLinkEnabled,
                        onTagClick = { navController.navigate(Screen.TagDetail(it)) }
                    )
                    val place = note.city ?: note.locationInfo
                    if (!place.isNullOrBlank()) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "📍 $place",
                            fontSize = 12.sp,
                            color = AppTheme.colors.subText,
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
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        audios.forEach { AudioPlayerCard(attachment = it, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            }
            // 追记时间线
            item {
                Row(
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.detail_followups),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colors.text
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = commentList.size.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (commentList.isEmpty()) {
                item {
                    Text(
                        text = stringResource(Res.string.detail_no_followup),
                        fontSize = 13.sp,
                        color = AppTheme.colors.subText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            } else {
                items(commentList, key = { it.note.noteId }) { comment ->
                    FollowupItem(comment = comment, isLast = comment == commentList.last())
                }
            }
        }

        // 沉浸式顶栏：悬浮圆钮 + 下滑渐显小标题
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    if (scrolled) AppTheme.colors.background.copy(alpha = 0.92f) else Color.Transparent
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.back)) {
                    if (embedded) onClose?.invoke() else navController.debouncedPopBackStack()
                }
                Spacer(Modifier.width(10.dp))
                if (scrolled) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                GlassButton(
                    icon = if (note.isCollected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    desc = stringResource(if (note.isCollected) Res.string.note_uncollect else Res.string.note_collect),
                    tint = if (note.isCollected) palette.primary else null
                ) {
                    val label = if (note.isCollected) Res.string.note_uncollect else Res.string.note_collect
                    memosViewModel.insertOrUpdate(note.copy(isCollected = !note.isCollected))
                    toast(label.str)
                }
                Spacer(Modifier.width(8.dp))
                GlassButton(Icons.Outlined.Share, Res.string.share.str) {
                    navController.navigate(Screen.Share(memoId))
                }
                Spacer(Modifier.width(8.dp))
                GlassButton(Icons.Outlined.Edit, Res.string.edit.str) {
                    navController.navigate(Screen.InputDetail(memoId))
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val p = coords.localToScreen(
                            Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
                        )
                        menuAnchorX = p.x.toInt()
                        menuAnchorY = p.y.toInt()
                    }
                ) {
                    GlassButton(Icons.Rounded.MoreHoriz, stringResource(Res.string.more)) {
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
            onNoteDeleted = { if (embedded) onClose?.invoke() else navController.debouncedPopBackStack() },
            onDismissRequest = { menuExpanded = false }
        )

        // 底部悬浮胶囊栏 / 展开输入
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (showCommentInput) {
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
                    shape = RoundedCornerShape(28.dp),
                    color = AppTheme.colors.subBackground,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { showCommentInput = true }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = AppTheme.colors.subText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(Res.string.detail_followup_hint),
                                fontSize = 14.sp,
                                color = AppTheme.colors.subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BottomIcon(
                            if (note.isCollected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            if (note.isCollected) palette.primary else AppTheme.colors.text
                        ) {
                            memosViewModel.insertOrUpdate(note.copy(isCollected = !note.isCollected))
                        }
                        BottomIcon(Icons.Outlined.Share, AppTheme.colors.text) {
                            navController.navigate(Screen.Share(memoId))
                        }
                        BottomIcon(Icons.Outlined.Edit, AppTheme.colors.text) {
                            navController.navigate(Screen.InputDetail(memoId))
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
    Box(
        modifier = Modifier
            .size(40.dp)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(AppTheme.colors.background.copy(alpha = 0.85f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint ?: AppTheme.colors.text, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun BottomIcon(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** 有图：全宽头图横滑 + 页码胶囊 + 圆点，底部渐变过渡到背景。 */
@Composable
private fun HeaderImages(images: List<Attachment>, noteId: Long) {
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
                model = coilImageModel(images[page].path),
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
                        listOf(Color.Transparent, AppTheme.colors.background)
                    )
                )
        )
        if (images.size > 1) {
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

/** 无图：日期大字排印头。 */
@Composable
private fun DateHeader(createTime: Long) {
    val palette = LocalAppPalette.current
    val date = Instant.ofEpochMilli(createTime).atZone(ZoneId.systemDefault()).toLocalDate()
    val weekday = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(palette.primary.copy(alpha = 0.14f), AppTheme.colors.background)
                )
            )
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = date.dayOfMonth.toString(),
                fontSize = 56.sp,
                lineHeight = 56.sp,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.text
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    text = date.format(DateTimeFormatter.ofPattern("yyyy/MM", Locale.getDefault())),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.text,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = weekday,
                    fontSize = 13.sp,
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
    val palette = LocalAppPalette.current
    val words = memo.note.content.count { !it.isWhitespace() }
    val readMinutes = max(1, (words + 399) / 400)
    Column {
        if (memo.tagList.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(memo.tagList, key = { it.tag }) { tag ->
                    Text(
                        text = "#${tag.tag.removePrefix("#")}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.primary.copy(alpha = 0.12f))
                            .clickable { onTagClick(tag.tag) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = stringResource(
                Res.string.detail_meta,
                relativeTime(memo.note.createTime),
                words,
                readMinutes
            ),
            fontSize = 12.sp,
            color = AppTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 追记时间线单条：左侧轴线 + 节点 + 白卡。 */
@Composable
private fun FollowupItem(comment: NoteShowBean, isLast: Boolean) {
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.padding(horizontal = 20.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(top = 16.dp)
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
        Spacer(Modifier.width(14.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = AppTheme.colors.subBackground,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = comment.note.content,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    color = AppTheme.colors.text
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = relativeTime(comment.note.createTime),
                    fontSize = 11.sp,
                    color = AppTheme.colors.subText,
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
    val palette = LocalAppPalette.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = AppTheme.colors.subBackground,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.text.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.detail_followup_hint),
                        fontSize = 14.sp,
                        color = AppTheme.colors.subText,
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
                        color = AppTheme.colors.text
                    )
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.primary)
                    .clickable {
                        val content = draft.text.trim()
                        if (content.isNotBlank()) onSend(content)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(Res.string.send),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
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
        days == 0L -> stringResource(Res.string.note_time_today, hourMinute)
        days == 1L -> stringResource(Res.string.note_time_yesterday, hourMinute)
        days in 2L..30L -> stringResource(Res.string.note_time_days_ago, days.toInt(), hourMinute)
        else -> timeMillis.toTime()
    }
}
