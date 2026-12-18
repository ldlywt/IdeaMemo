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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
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
import kotlinx.coroutines.launch

/**
 * 笔记详情页（小黑盒风格）：
 * - 顶部标题栏：返回 / 正文·评论 Tab / 分享·编辑
 * - 正文页：图片自适应高度轮播 + 笔记内容
 * - 评论页：真实评论列表 + 底部发送栏
 * - 左右滑动切换正文 / 评论
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoPreviewPage(memoId: Long) {
    val memosViewModel = LocalMemosViewModel.current
    val memo by remember(memoId) { memosViewModel.getNoteShowBeanByIdFlow(memoId) }.collectAsState(initial = null)
    val commentList by remember(memoId) { memosViewModel.getCommentsByParentId(memoId) }.collectAsState(initial = emptyList())
    val navController = LocalRootNavController.current
    val autoLinkEnabled by SettingsPreferences.autoLinkEnabled.collectAsState(true)

    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose { AudioPlayback.stop() }
    }

    val currentMemo = memo ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SaltTheme.colors.background),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PreviewTab(
                            text = stringResource(R.string.tab_body),
                            selected = pagerState.currentPage == 0,
                            onClick = { scope.launch { pagerState.animateScrollToPage(0) } }
                        )
                        Spacer(modifier = Modifier.width(28.dp))
                        PreviewTab(
                            text = stringResource(R.string.tab_comments),
                            selected = pagerState.currentPage == 1,
                            onClick = { scope.launch { pagerState.animateScrollToPage(1) } }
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
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(SaltTheme.colors.background)
        ) { page ->
            when (page) {
                0 -> BodyPage(
                    memo = currentMemo,
                    autoLinkEnabled = autoLinkEnabled,
                    onTagClick = { navController.navigate(Screen.TagDetail(it)) }
                )
                1 -> CommentsPage(
                    memo = currentMemo,
                    commentList = commentList,
                    onSend = { content ->
                        memosViewModel.insertOrUpdate(
                            Note(content = content, parentNoteId = currentMemo.note.noteId)
                        )
                    }
                )
            }
        }
    }
}

/** 顶部"正文 / 评论"Tab，选中项加粗并带下划线 */
@Composable
private fun PreviewTab(text: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) SaltTheme.colors.text else SaltTheme.colors.subText
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (selected) SaltTheme.colors.text else Color.Transparent)
        )
    }
}

/** 正文页：图片自适应高度轮播 + 笔记内容 */
@Composable
private fun BodyPage(
    memo: NoteShowBean,
    autoLinkEnabled: Boolean,
    onTagClick: (String) -> Unit
) {
    val attachments = memo.note.attachments
    val images = attachments.filter { it.type == Attachment.Type.IMAGE }
    val audios = attachments.filter { it.type == Attachment.Type.AUDIO }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        if (images.isNotEmpty()) {
            // 容器宽高比：进入时按首图方向确定（竖屏图->高容器，横屏图->矮容器），
            // 之后固定不变，左右滑动切换图片时容器高度保持一致（小黑盒风格）。
            var containerAspect by remember(images) { mutableFloatStateOf(1f) }
            var ratioResolved by remember(images) { mutableStateOf(false) }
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
                        text = "${imagePagerState.currentPage + 1}/${images.size}",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        color = Color.White,
                        fontSize = 12.sp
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
        Spacer(modifier = Modifier.height(80.dp))
    }
}

/** 评论页：真实评论列表 + 底部发送栏 */
@Composable
private fun CommentsPage(
    memo: NoteShowBean,
    commentList: List<NoteShowBean>,
    onSend: (String) -> Unit
) {
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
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

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (commentList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 80.dp),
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
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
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
                        draft = TextFieldValue("")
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
