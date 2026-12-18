package com.ldlywt.note.ui.page.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.LocalRootNavController
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toTime
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText

/**
 * 笔记详情页：
 * - 顶部标题栏：返回 / 标题 / 分享·编辑
 * - 正文在上、评论紧接其下，整体纵向滚动；发送栏固定在底部。
 * - 图片仍支持左右轮播（仅图片之间切换）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoPreviewPage(memoId: Long) {
    val memosViewModel = LocalMemosViewModel.current
    val memo by remember(memoId) { memosViewModel.getNoteShowBeanByIdFlow(memoId) }.collectAsState(initial = null)
    val commentList by remember(memoId) { memosViewModel.getCommentsByParentId(memoId) }.collectAsState(initial = emptyList())
    val navController = LocalRootNavController.current
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    // 发送后隐藏输入栏，点「写评论」入口再展开并聚焦弹键盘。
    // 进入页面时默认不聚焦（focusOnExpand=false），避免一进来就弹出软键盘。
    var showCommentInput by remember { mutableStateOf(true) }
    var focusOnExpand by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    DisposableEffect(Unit) {
        onDispose { AudioPlayback.stop() }
    }

    val currentMemo = memo ?: return
    val title = currentMemo.note.noteTitle?.takeIf { it.isNotBlank() }
        ?: currentMemo.note.createTime.toTime()

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SaltTheme.colors.background),
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.debouncedPopBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = SaltTheme.colors.text
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Share(memoId)) }) {
                        Icon(Icons.Outlined.Share, contentDescription = R.string.share.str, tint = SaltTheme.colors.text)
                    }
                    IconButton(onClick = { navController.navigate(Screen.InputDetail(memoId)) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = R.string.edit.str, tint = SaltTheme.colors.text)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(SaltTheme.colors.background)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // 正文
                item {
                    BodyContent(
                        memo = currentMemo,
                        autoLinkEnabled = autoLinkEnabled,
                        onTagClick = { navController.navigate(Screen.TagDetail(it)) }
                    )
                }

                // 评论标题
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.comment_count, commentList.size),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.text
                        )
                    }
                }

                // 评论列表
                if (commentList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_comments),
                                fontSize = 14.sp,
                                color = SaltTheme.colors.subText
                            )
                        }
                    }
                } else {
                    items(count = commentList.size) { index ->
                        CommentItem(comment = commentList[index])
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }

            // 底部：发送后隐藏输入栏，显示「写评论」入口；点入口再展开并聚焦
            if (showCommentInput) {
                CommentInputBar(
                    draft = draft,
                    focusRequester = focusRequester,
                    onDraftChange = { draft = it },
                    onSend = { content ->
                        memosViewModel.insertOrUpdate(
                            Note(content = content, parentNoteId = currentMemo.note.noteId)
                        )
                        draft = TextFieldValue("")
                        showCommentInput = false
                    }
                )
                // 只有从「写评论」入口展开时才主动聚焦弹键盘；进入页面不聚焦
                if (focusOnExpand) {
                    LaunchedEffect(Unit) {
                        focusRequester.requestFocus()
                        focusOnExpand = false
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SaltTheme.colors.background)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .clickable {
                            showCommentInput = true
                            focusOnExpand = true
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(SaltTheme.colors.subBackground)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = stringResource(R.string.comment_hint),
                            fontSize = 14.sp,
                            color = SaltTheme.colors.subText
                        )
                    }
                }
            }
        }
    }
}

/** 正文区：图片自适应高度轮播 + 笔记内容（作为纵向列表的一项）。 */
@Composable
private fun BodyContent(
    memo: NoteShowBean,
    autoLinkEnabled: Boolean,
    onTagClick: (String) -> Unit
) {
    val attachments = memo.note.attachments
    val images = attachments.filter { it.type == Attachment.Type.IMAGE }
    val audios = attachments.filter { it.type == Attachment.Type.AUDIO }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (images.isNotEmpty()) {
            // 容器宽高比：进入时按首图方向确定（竖屏图->高容器，横屏图->矮容器），
            // 之后固定不变，左右滑动切换图片时容器高度保持一致（小黑盒风格）。
            // 注意 key 必须用稳定的 noteId，不能用每次 filter 都会新建的 images，
            // 否则滑动图片触发重组时高度会被重置、索引显示也会跳动。
            var containerAspect by remember(memo.note.noteId) { mutableFloatStateOf(1f) }
            var ratioResolved by remember(memo.note.noteId) { mutableStateOf(false) }
            val imagePagerState = rememberPagerState(pageCount = { images.size })

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(containerAspect)
            ) {
                HorizontalPager(
                    state = imagePagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    AsyncImage(
                        model = images[page].path,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        onSuccess = { state ->
                            // 仅用首图确定一次容器高度，后续图片不再改变
                            if (page == 0 && !ratioResolved) {
                                val size = state.painter.intrinsicSize
                                if (size.width > 0f && size.height > 0f) {
                                    // 竖屏图比例小->容器更高；横屏图比例大->容器更矮。
                                    // 限制区间，避免极端长图占满整屏或超宽图过扁。
                                    containerAspect = (size.width / size.height).coerceIn(0.7f, 2.0f)
                                    ratioResolved = true
                                }
                            }
                        }
                    )
                }
                if (images.size > 1) {
                    Text(
                        text = "${imagePagerState.currentPage + 1} / ${images.size}",
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (audios.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                audios.forEach { attachment ->
                    AudioPlayerCard(
                        attachment = attachment,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            if (!memo.note.noteTitle.isNullOrBlank()) {
                Text(
                    text = memo.note.noteTitle!!,
                    style = SaltTheme.textStyles.paragraph.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.text
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (memo.note.updateTime > memo.note.createTime) {
                Text(
                    text = stringResource(R.string.updated_at, memo.note.updateTime.toTime()),
                    style = SaltTheme.textStyles.paragraph.copy(
                        fontSize = 11.sp,
                        color = SaltTheme.colors.subText
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            MarkdownText(
                markdown = memo.note.content,
                style = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 16.sp,
                    lineHeight = 26.sp,
                    color = SaltTheme.colors.text
                ),
                isTextSelectable = true,
                autoLink = autoLinkEnabled,
                onTagClick = onTagClick
            )

            Spacer(modifier = Modifier.height(16.dp))
            val meta = buildString {
                append(memo.note.createTime.toTime())
                val place = memo.note.city ?: memo.note.locationInfo
                if (!place.isNullOrBlank()) append(" · ").append(place)
            }
            Text(
                text = meta,
                style = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText
                )
            )
        }
    }
}

/** 底部评论发送栏。 */
@Composable
private fun CommentInputBar(
    draft: TextFieldValue,
    focusRequester: FocusRequester,
    onDraftChange: (TextFieldValue) -> Unit,
    onSend: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (draft.text.isEmpty()) {
                Text(
                    text = stringResource(R.string.comment_hint),
                    fontSize = 14.sp,
                    color = SaltTheme.colors.subText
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
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = {
                val content = draft.text.trim()
                if (content.isNotBlank()) {
                    onSend(content)
                }
            },
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(SaltTheme.colors.text)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.send),
                tint = SaltTheme.colors.background,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** 单条评论：默认头像 + 内容 + 时间 */
@Composable
private fun CommentItem(comment: NoteShowBean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(SaltTheme.colors.subBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.tab_comments).take(1),
                fontSize = 14.sp,
                color = SaltTheme.colors.text
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.me),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = comment.note.content,
                fontSize = 15.sp,
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = comment.note.createTime.toTime(),
                fontSize = 11.sp,
                color = SaltTheme.colors.subText
            )
        }
    }
}
