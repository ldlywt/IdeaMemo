package com.ldlywt.note.ui.page.main

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.AudioPlayback
import com.ldlywt.note.component.AudioPlayerCard
import com.ldlywt.note.component.ImageCard
import com.ldlywt.note.component.RecordingBar
import com.ldlywt.note.component.rememberAudioRecorderState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.data.SyncViewModel
import com.ldlywt.note.ui.page.home.AllNotePage
import com.ldlywt.note.ui.page.home.MoreMenuItem
import com.ldlywt.note.ui.page.input.InputAudio
import com.ldlywt.note.ui.page.input.InputImage
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.motion.tabEnterTransition
import com.ldlywt.note.ui.motion.tabExitTransition
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.deleteAttachmentFile
import com.ldlywt.note.utils.handlePickFiles
import com.ldlywt.note.utils.sortedByPreference
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.ldlywt.note.utils.withDefaultTag
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * mask 分支聊天式首页（阶段 1）：顶部「聊天 / 列表 / AI」三 tab。
 * 聊天 = 微信式气泡流 + 底部输入栏，发送即存为卡片笔记；
 * 列表 = 现有卡片首页（AllNotePage）；AI = 现有 AI 洞察页（AiSummaryPage）。
 * 三页共用 WorkBuddyTopBar 三段胶囊，各自保留搜索/同步/更多菜单。
 */
@Composable
fun MaskHomePage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    // 三 tab 状态由 MainPager 持有，抽屉 AI 页点「聊天/列表」能落到对应 tab
    selectedTab: Int,
    onSelectedTabChange: (Int) -> Unit,
    externalShowInputDialog: Boolean = false,
    onExternalShowInputDialogChange: (Boolean) -> Unit = {},
    externalShareDraft: String? = null,
    onExternalShareDraftConsumed: () -> Unit = {},
) {
    // AI 自动标签状态提升到三 tab 之上，切 tab 不丢：生成中的 noteId、已生成的 noteId -> 标签
    val aiTagGenerating = remember { mutableStateListOf<Long>() }
    val aiTagResults = remember { mutableStateMapOf<Long, String>() }
    // 提醒条本次会话内点「关闭」后不再出现（「不再提醒」走持久化偏好）
    var aiReminderClosed by rememberSaveable { mutableStateOf(false) }
    // 提醒条「去开启」：切到 AI tab 并直接打开 AI 设置弹框
    var openAiSettingsRequest by rememberSaveable { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    // 首页 AI 是薪火计划权益：未开启时点 AI tab 不进 AI 页，改跳薪火计划页。
    // DataStore 异步读取，用 first() 取真实值，避免 collectAsState 初始 false 误判已开启用户。
    fun selectTab(tab: Int, onAiAllowed: () -> Unit = {}) {
        if (tab != 2) {
            onSelectedTabChange(tab)
            return
        }
        scope.launch {
            if (SharedPreferencesUtils.proActivated.first()) {
                onAiAllowed()
                onSelectedTabChange(2)
            } else {
                navController.navigate(Screen.DonatePage) { launchSingleTop = true }
            }
        }
    }

    // 状态恢复后若停在 AI tab 但薪火未开启（例如开启后又被重置），同样跳薪火计划页并回聊天 tab
    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && !SharedPreferencesUtils.proActivated.first()) {
            onSelectedTabChange(0)
            navController.navigate(Screen.DonatePage) { launchSingleTop = true }
        }
    }

    // 系统分享文本进来：切到聊天 tab，文本填入底部输入栏
    LaunchedEffect(externalShareDraft) {
        if (!externalShareDraft.isNullOrBlank()) onSelectedTabChange(0)
    }
    // 非聊天 tab 按返回先回聊天（列表多选态的 BackHandler 注册更晚，优先退出多选）
    BackHandler(enabled = selectedTab != 0) { onSelectedTabChange(0) }

    // Tab 内容交叉淡入 + 轻横移 320ms（方向随 Tab 顺序），胶囊在顶栏内弹性滑动
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            tabEnterTransition(targetState > initialState) togetherWith
                tabExitTransition(targetState > initialState)
        },
        label = "homeTabContent",
    ) { tab ->
    when (tab) {
        1 -> AllNotePage(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = { selectTab(it) },
            externalShowInputDialog = externalShowInputDialog,
            onExternalShowInputDialogChange = onExternalShowInputDialogChange,
            externalShareDraft = externalShareDraft,
            onExternalShareDraftConsumed = onExternalShareDraftConsumed,
        )
        2 -> AiSummaryPage(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = { selectTab(it) },
            isEmbedded = true,
            openSettingsRequest = openAiSettingsRequest,
            onOpenSettingsRequestConsumed = { openAiSettingsRequest = 0 },
        )
        else -> ChatHomeTab(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = { selectTab(it) },
            shareDraft = externalShareDraft,
            onShareDraftConsumed = {
                onExternalShareDraftConsumed()
                onExternalShowInputDialogChange(false)
            },
            aiTagGenerating = aiTagGenerating,
            aiTagResults = aiTagResults,
            aiReminderClosed = aiReminderClosed,
            onAiReminderClose = { aiReminderClosed = true },
            onOpenAiSettings = {
                selectTab(2) { openAiSettingsRequest++ }
            },
        )
    }
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun ChatHomeTab(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    onSelectTab: (Int) -> Unit,
    shareDraft: String?,
    onShareDraftConsumed: () -> Unit,
    aiTagGenerating: MutableList<Long>,
    aiTagResults: MutableMap<Long, String>,
    aiReminderClosed: Boolean,
    onAiReminderClose: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val notes = LocalMemosState.current.notes
    // 气泡流按创建时间正序展示（最新在底部）；reverseLayout 列表里用倒序喂数据
    val chatNotes = remember(notes) { notes.sortedByDescending { it.note.createTime } }
    val listState = rememberLazyListState()
    val syncViewModel: SyncViewModel = hiltViewModel()
    val syncState by syncViewModel.syncState.collectAsState()
    val autoLink by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val yesterdayLabel = stringResource(R.string.chat_yesterday)
    val density = LocalDensityTokens.current
    val scope = rememberCoroutineScope()

    // 桌面端数据同步是薪火计划权益：未开启时点同步入口改跳薪火计划页。
    fun openSync() {
        scope.launch {
            if (SharedPreferencesUtils.proActivated.first()) {
                navController.navigate(Screen.SyncSettings) { launchSingleTop = true }
            } else {
                navController.navigate(Screen.DonatePage) { launchSingleTop = true }
            }
        }
    }

    // 新消息到达且用户正停在底部附近时滚到底部（reverseLayout 下 index 0 即底部）
    val latestNoteId = chatNotes.firstOrNull()?.note?.noteId
    LaunchedEffect(latestNoteId) {
        if (latestNoteId != null && listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }

    // AI 自动标签写回正文后（TagNoteRepo.autoTagIfNeeded），把「生成中」转成结果 chip；
    // 标签取正文里第一个 #标签（自动标签写在正文开头），无标签占位 tag="" 不算。
    LaunchedEffect(chatNotes, aiTagGenerating.toList()) {
        aiTagGenerating.toList().forEach { noteId ->
            val bean = chatNotes.firstOrNull { it.note.noteId == noteId } ?: return@forEach
            val tag = TopicUtils.getTopicListByString(bean.note.content)
                .firstOrNull { it.tag.isNotBlank() }?.tag
            if (tag != null) {
                aiTagResults[noteId] = tag
                aiTagGenerating.remove(noteId)
            }
        }
    }
    // 生成超时兜底：AI 失败且本地规则也没给出标签时，30 秒后收起「生成中」，不一直转圈
    LaunchedEffect(aiTagGenerating.toList()) {
        val pending = aiTagGenerating.toList()
        if (pending.isNotEmpty()) {
            delay(30_000)
            aiTagGenerating.removeAll(pending.toSet())
        }
    }
    val memosViewModel = LocalMemosViewModel.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .imePadding()
    ) {
        WorkBuddyTopBar(
            selectedTab = 0,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = onSelectTab,
            onSearch = { navController.navigate(Screen.Search) { launchSingleTop = true } },
            syncState = syncState,
            onSyncClick = { openSync() },
            moreMenu = { expanded, onDismissRequest ->
                PopupMenu(
                    expanded = expanded,
                    onDismissRequest = onDismissRequest,
                    modifier = Modifier.width(200.dp),
                    offset = DpOffset((-8).dp, 8.dp)
                ) {
                    MoreMenuItem(
                        text = stringResource(R.string.home_data_sync),
                        icon = Icons.Outlined.Storage,
                    ) {
                        onDismissRequest()
                        navController.navigate(Screen.DataManager) { launchSingleTop = true }
                    }
                    MoreMenuItem(
                        text = stringResource(R.string.sync_title),
                        icon = Icons.Outlined.Sync,
                    ) {
                        onDismissRequest()
                        openSync()
                    }
                }
            }
        )

        if (chatNotes.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = density.space3Xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val palette = LocalAppPalette.current
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(palette.soft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(Modifier.height(density.rowPaddingH))
                Text(
                    text = stringResource(R.string.chat_empty_hint),
                    color = SaltTheme.colors.subText,
                    fontSize = 14.sp,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = density.chatListPaddingH,
                    vertical = density.chatListPaddingV
                ),
                verticalArrangement = Arrangement.spacedBy(density.chatListGap),
            ) {
                itemsIndexed(chatNotes, key = { _, bean -> bean.note.noteId }) { index, bean ->
                    // 时间分隔：与上一条（时间上更早一条）跨天或间隔超过 5 分钟时显示
                    val older = chatNotes.getOrNull(index + 1)
                    val showTime = older == null ||
                        bean.note.createTime - older.note.createTime > 5 * 60 * 1000L ||
                        !isSameDay(bean.note.createTime, older.note.createTime)
                    // 气泡入场：首屏错峰弹起落位（380ms 弹簧，35ms/条、最多 8 条），
                    // 滚动区不播；新发送气泡在 index 0 弹起
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .motionEnter(
                                index = index,
                                kind = MotionEnterKind.Bubble,
                                durationMs = Motion.Bubble,
                                enabled = index < Motion.StaggerMax,
                            )
                    ) {
                        if (showTime) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = density.chatTimeGap),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = chatTimeLabel(bean.note.createTime, yesterdayLabel),
                                    color = SaltTheme.colors.subText,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SaltTheme.colors.subText.copy(alpha = 0.12f))
                                        .padding(horizontal = density.spaceS, vertical = density.spaceXs - 1.dp),
                                )
                            }
                        }
                        ChatBubble(
                            bean = bean,
                            autoLink = autoLink,
                            onClick = {
                                navController.navigate(
                                    Screen.MemoPreview(bean.note.parentNoteId ?: bean.note.noteId)
                                )
                            },
                            onTagClick = { tag ->
                                navController.navigate(Screen.TagDetail(tag))
                            },
                            navController = navController,
                        )
                        // AI 自动标签：生成中状态 / 结果 chip（可删，删则去掉正文里的标签）
                        val aiTag = aiTagResults[bean.note.noteId]
                        when {
                            aiTag != null -> AiTagChipRow(
                                tag = aiTag,
                                onTagClick = { navController.navigate(Screen.TagDetail(aiTag)) },
                                onDelete = {
                                    aiTagResults.remove(bean.note.noteId)
                                    memosViewModel.removeTagFromNote(bean.note, aiTag)
                                },
                            )
                            bean.note.noteId in aiTagGenerating -> AiTagGeneratingRow()
                        }
                    }
                }
            }
        }

        ChatInputBar(
            shareDraft = shareDraft,
            onShareDraftConsumed = onShareDraftConsumed,
            onSent = {
                // 发送后滚到底部看新气泡
                // （列表数据更新后 LaunchedEffect 也会兜底滚动）
            },
            onAutoTagPending = { noteId ->
                if (noteId !in aiTagGenerating) aiTagGenerating.add(noteId)
            },
            aiReminderClosed = aiReminderClosed,
            onAiReminderClose = onAiReminderClose,
            onOpenAiSettings = onOpenAiSettings,
        )
    }
}

/** 微信式右侧气泡：头像在右，气泡主题色浅底，#标签高亮可点，图片/语音在气泡内。 */
@Composable
private fun ChatBubble(
    bean: NoteShowBean,
    autoLink: Boolean,
    onClick: () -> Unit,
    onTagClick: (String) -> Unit,
    navController: NavHostController,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    val note = bean.note
    val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
    val audios = note.attachments.filter { it.type == Attachment.Type.AUDIO }
    val hasText = !note.noteTitle.isNullOrBlank() || note.content.isNotBlank()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Top,
    ) {
        BoxWithConstraints {
            val bubbleMaxWidth = maxWidth * 0.78f
            Column(
                modifier = Modifier
                    .widthIn(max = bubbleMaxWidth)
                    .clip(
                        RoundedCornerShape(
                            topStart = density.bubbleCorner, topEnd = 4.dp,
                            bottomEnd = density.bubbleCorner, bottomStart = density.bubbleCorner,
                        )
                    )
                    .background(palette.soft)
                    .clickable(onClick = onClick)
                    .padding(horizontal = density.bubblePaddingH, vertical = density.bubblePaddingV),
            ) {
                if (bean.parentNote != null) {
                    Text(
                        text = bean.parentNote.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SaltTheme.colors.background.copy(alpha = 0.65f))
                            .padding(horizontal = density.spaceS, vertical = density.spaceS - 2.dp),
                    )
                    Spacer(Modifier.height(density.noteCardBlockGap - 2.dp))
                }
                if (!note.noteTitle.isNullOrBlank()) {
                    Text(
                        text = note.noteTitle!!,
                        color = SaltTheme.colors.text,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (note.content.isNotBlank()) Spacer(Modifier.height(density.spaceXs))
                }
                if (note.content.isNotBlank()) {
                    // 正文 Markdown 渲染，#标签由 MarkdownText 高亮并可点击跳标签页
                    MarkdownText(
                        markdown = note.content,
                        style = SaltTheme.textStyles.paragraph.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = SaltTheme.colors.text,
                        ),
                        linkColor = palette.primary,
                        onTagClick = onTagClick,
                        autoLink = autoLink,
                    )
                }
                if (images.isNotEmpty()) {
                    if (hasText) Spacer(Modifier.height(density.noteCardBlockGap - 2.dp))
                    // 复用卡片图片区（单图限高/多图网格/+N，点击看大图）
                    Box(modifier = Modifier.widthIn(min = 180.dp)) {
                        ImageCard(note, navController)
                    }
                }
                if (audios.isNotEmpty()) {
                    if (hasText || images.isNotEmpty()) Spacer(Modifier.height(density.noteCardBlockGap - 2.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(density.spaceS - 2.dp)) {
                        audios.forEach { attachment ->
                            AudioPlayerCard(
                                attachment = attachment,
                                modifier = Modifier.widthIn(min = 220.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(density.bubbleAvatarGap))
        // 头像：主题色圆角方形 + 笔记图标（自己的每条记录都以「我」发出）
        Box(
            modifier = Modifier
                .size(density.bubbleAvatar)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.EditNote,
                contentDescription = null,
                tint = palette.onStrong,
                modifier = Modifier.size(density.bubbleAvatarGlyph),
            )
        }
    }
}

/** 气泡下方 AI 标签生成中状态（右对齐到气泡边缘，避开头像宽度）。 */
@Composable
private fun AiTagGeneratingRow() {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .motionEnter(kind = MotionEnterKind.Fade, durationMs = Motion.Standard)
            .padding(top = density.spaceS - 2.dp, end = density.bubbleAvatar + density.bubbleAvatarGap),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(12.dp),
            color = palette.primary,
            strokeWidth = 1.5.dp,
        )
        Spacer(Modifier.width(density.spaceS - 2.dp))
        Text(
            text = stringResource(R.string.chat_ai_tag_generating),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
        )
    }
}

/** 气泡下方 AI 自动标签 chip：点标签进标签页，点 ✕ 删除（同步去掉正文标签）。 */
@Composable
private fun AiTagChipRow(
    tag: String,
    onTagClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val density = LocalDensityTokens.current
    // AI 标签 chip 延迟 260ms「啪」地贴上（pop 弹性过冲）
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Chip, delayMs = 260L)
            .padding(top = density.spaceS - 2.dp, end = density.bubbleAvatar + density.bubbleAvatarGap),
        horizontalArrangement = Arrangement.End,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(density.groupCardCorner - 6.dp))
                .background(palette.soft)
                .padding(start = density.sectionGap, end = density.spaceXs, top = density.spaceXs, bottom = density.spaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(density.spaceXs))
            Text(
                text = if (tag.startsWith("#")) tag else "#$tag",
                color = palette.primary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTagClick)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.delete),
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

private fun isSameDay(a: Long, b: Long): Boolean {
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(a).atZone(zone).toLocalDate() ==
        Instant.ofEpochMilli(b).atZone(zone).toLocalDate()
}

/** 微信式时间分隔文案：今天 HH:mm / 昨天 HH:mm / MM/dd HH:mm（跨年带年份）。 */
private fun chatTimeLabel(timeMs: Long, yesterdayLabel: String): String {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(timeMs).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeMs))
    return when {
        date == today -> time
        date == today.minusDays(1) -> "$yesterdayLabel $time"
        date.year == today.year ->
            SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(timeMs))
        else ->
            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(timeMs))
    }
}

private enum class ChatPanel { NONE, EMOJI, PLUS }

/** 待发送图片上限（相册多选 + 拍摄合计）。 */
private const val CHAT_MAX_IMAGES = 9

private val CHAT_EMOJIS = listOf(
    "😀", "😁", "😂", "🤣", "😊", "😍", "😘", "😎",
    "🤔", "😴", "😭", "😡", "🥳", "😇", "🙃", "😅",
    "👍", "👎", "👏", "🙏", "💪", "👌", "✌️", "🤝",
    "❤️", "🔥", "⭐", "🎉", "💡", "📌", "✅", "❌",
    "☕", "🍜", "🍰", "🌙", "☀️", "🌧️", "📚", "✏️",
    "💭", "🚀", "🎯", "⏰", "📅", "💰", "🏃", "🎵",
)

/**
 * 微信式底部输入栏：语音/键盘切换 + 输入框 + 表情 + 加号（有内容时出现「发送」）。
 * 发送即存为卡片笔记（带默认标签逻辑与列表速记一致）；# 输入时上方出现标签联想；
 * 加号面板只有相册/拍摄/语音三项；图片挂在输入框上方待发送区（最多 9 张、可删），
 * 与文字一起发，无文字时发送灰置（纯图不发）；无标签发送且 AI 自动标签开（开关+Key）
 * 时气泡下显示生成中/AI 标签 chip，未开时输入框上方有轻提醒条；
 * 语音模式按住说话、松开直接发送（有草稿时进待发送区）。
 */
@Composable
private fun ChatInputBar(
    shareDraft: String?,
    onShareDraftConsumed: () -> Unit,
    onSent: () -> Unit,
    onAutoTagPending: (Long) -> Unit,
    aiReminderClosed: Boolean,
    onAiReminderClose: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val density = LocalDensityTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val memosViewModel = LocalMemosViewModel.current
    val palette = LocalAppPalette.current

    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val pendingAttachments = remember { mutableStateListOf<Attachment>() }
    var voiceMode by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf(ChatPanel.NONE) }
    var tagQuery by remember { mutableStateOf<String?>(null) }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }

    val defaultTag by SharedPreferencesUtils.defaultTag.collectAsState("")
    // AI 自动标签是否可用 = 已开启薪火 + 开关开 + 所选通道已填 Key；
    // null 表示 DataStore 尚未读到，先不闪提醒条。未开启薪火时点「去开启」跳薪火计划页。
    val aiAutoTag by remember {
        SharedPreferencesUtils.aiAutoTag.map<Boolean, Boolean?> { it }
    }.collectAsState(initial = null)
    val hasAiKey by remember {
        SharedPreferencesUtils.aiChannelReady.map<Boolean, Boolean?> { it }
    }.collectAsState(initial = null)
    val proActivated by remember {
        SharedPreferencesUtils.proActivated.map<Boolean, Boolean?> { it }
    }.collectAsState(initial = null)
    val aiReminderDismissed by remember {
        SharedPreferencesUtils.chatAiTagReminderDismissed.map<Boolean, Boolean?> { it }
    }.collectAsState(initial = null)
    val aiTagEnabled = proActivated == true && aiAutoTag == true && hasAiKey == true
    val showAiReminder = !aiReminderClosed && aiReminderDismissed == false &&
        aiAutoTag != null && hasAiKey != null && proActivated != null && !aiTagEnabled
    val tagSortMode by SharedPreferencesUtils.tagSortMode.collectAsState(TagSortMode.RECENT)
    val allTags = LocalTags.current
    val tagList = remember(allTags, tagSortMode) {
        allTags.filterNot { it.isCityTag }.sortedByPreference(tagSortMode)
    }
    // # 联想候选：输入 #片段 时按片段过滤（加号面板已无 #标签入口）
    val tagSuggestions = remember(tagList, tagQuery) {
        if (tagQuery != null) {
            tagList.filter { it.tag.contains(tagQuery!!, ignoreCase = true) }
        } else {
            emptyList()
        }
    }
    val pendingImageCount = pendingAttachments.count { it.type == Attachment.Type.IMAGE }
    val hasPendingAudio = pendingAttachments.any { it.type == Attachment.Type.AUDIO }
    // 纯图片不发：无文字且无语音时发送灰置，提示配文字；语音可单独发，图片随语音一起发
    val canSend = text.text.isNotBlank() || hasPendingAudio

    val motionHaptics = rememberMotionHaptics()
    fun send() {
        if (!canSend) {
            if (pendingImageCount > 0) toast(R.string.chat_image_need_text.str)
            return
        }
        val content = text.text.withDefaultTag(defaultTag)
        // 无标签（默认标签也算有标签）且 AI 自动标签开时，落库后气泡下显示生成中状态
        val willAutoTag = aiTagEnabled && content.isNotBlank() &&
            !TopicUtils.pattern.matcher(content).find()
        motionHaptics.light()
        AudioPlayback.stop()
        memosViewModel.insertChatNote(
            Note(content = content, attachments = pendingAttachments.toList())
        ) { noteId ->
            if (willAutoTag) onAutoTagPending(noteId)
        }
        text = TextFieldValue("")
        pendingAttachments.clear()
        tagQuery = null
        panel = ChatPanel.NONE
        onSent()
    }

    /** 图片进待发送区：合计最多 9 张，超出的删掉已拷贝文件并提示。 */
    fun addPendingImages(list: List<Attachment>) {
        val room = CHAT_MAX_IMAGES - pendingAttachments.count { it.type == Attachment.Type.IMAGE }
        if (list.size > room) toast(R.string.chat_max_images.str)
        list.take(room.coerceAtLeast(0)).forEach { pendingAttachments.add(it) }
        list.drop(room.coerceAtLeast(0)).forEach { deleteAttachmentFile(it.path) }
    }

    val recordState = rememberAudioRecorderState(
        onRecorded = { attachment ->
            // 无草稿时语音直接发送成卡（微信式）；有文字/附件草稿则进待发送区一起发
            if (text.text.isBlank() && pendingAttachments.isEmpty()) {
                memosViewModel.insertOrUpdate(
                    Note(
                        content = "".withDefaultTag(defaultTag),
                        attachments = listOf(attachment),
                    )
                )
                onSent()
            } else {
                pendingAttachments.add(attachment)
            }
        },
        onError = { toast(R.string.record_failed.str) },
        onPermissionDenied = { toast(R.string.record_permission_denied.str) },
    )

    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            photoImageUri?.let { uri ->
                scope.launch {
                    handlePickFiles(setOf(uri)) { list -> addPendingImages(list) }
                }
            }
        }
    }
    val pickMultipleMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(CHAT_MAX_IMAGES)
    ) { uris ->
        scope.launch {
            handlePickFiles(uris.toSet()) { list -> addPendingImages(list) }
        }
    }

    fun launchCamera() {
        try {
            val imagesFolder = File(context.cacheDir, "capture_picture").apply { if (!exists()) mkdirs() }
            val file = File.createTempFile("capture_picture_", ".jpg", imagesFolder)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            photoImageUri = uri
            takePhoto.launch(uri)
        } catch (e: ActivityNotFoundException) {
            toast(e.localizedMessage ?: "Unable to take picture.")
        }
    }

    // 输入框未挂载时（如语音模式刚切回键盘、重组未完成）requestFocus 会抛
    // FocusRequester is not initialized，统一兜住；键盘 show 仍可把输入区顶起
    fun requestInputFocus() {
        runCatching { focusRequester.requestFocus() }
    }

    fun insertAtCursor(insert: String) {
        val start = text.selection.min
        val newText = text.text.replaceRange(start, text.selection.max, insert)
        text = TextFieldValue(newText, TextRange(start + insert.length))
    }

    fun applyTagSuggestion(tag: String) {
        val clean = "#${tag.removePrefix("#")} "
        val cursor = text.selection.start
        val before = text.text.substring(0, cursor)
        val lastHash = before.lastIndexOf('#')
        text = if (tagQuery != null && lastHash != -1) {
            val newText = text.text.replaceRange(lastHash, cursor, clean)
            TextFieldValue(newText, TextRange(lastHash + clean.length))
        } else {
            val start = text.selection.min
            val newText = text.text.replaceRange(start, text.selection.max, clean)
            TextFieldValue(newText, TextRange(start + clean.length))
        }
        tagQuery = null
        requestInputFocus()
        keyboardController?.show()
    }

    // 系统分享文本填入输入框
    LaunchedEffect(shareDraft) {
        if (!shareDraft.isNullOrBlank()) {
            val merged = if (text.text.isBlank()) shareDraft
            else text.text.trimEnd() + "\n\n" + shareDraft
            text = TextFieldValue(merged, TextRange(merged.length))
            voiceMode = false
            onShareDraftConsumed()
        }
    }

    BackHandler(enabled = panel != ChatPanel.NONE) { panel = ChatPanel.NONE }

    val hasContent = text.text.isNotBlank() || pendingAttachments.isNotEmpty()
    val inputInteractionSource = remember { MutableInteractionSource() }
    val inputPressed by inputInteractionSource.collectIsPressedAsState()
    LaunchedEffect(inputPressed) { if (inputPressed) panel = ChatPanel.NONE }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.subBackground)
            .border(
                width = 0.6.dp,
                color = SaltTheme.colors.subText.copy(alpha = 0.12f),
            )
            .navigationBarsPadding()
    ) {
        // AI 自动标签轻提醒条：未开启薪火 / 开关未开 / 通道未就绪时出现（去开启 / 不再提醒 / 关闭）
        if (showAiReminder) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = density.sectionGap, vertical = density.spaceS)
                    .clip(RoundedCornerShape(density.iconBoxCorner - 2.dp))
                    .background(palette.soft)
                    .padding(start = density.sectionGap, end = density.spaceXs, top = density.spaceS - 2.dp, bottom = density.spaceS - 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(density.spaceS - 2.dp))
                Text(
                    text = stringResource(R.string.chat_ai_reminder),
                    color = SaltTheme.colors.text,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.chat_ai_reminder_enable),
                    color = palette.primary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenAiSettings() }
                        .padding(horizontal = density.spaceS - 2.dp, vertical = density.spaceXs),
                )
                Text(
                    text = stringResource(R.string.chat_ai_reminder_never),
                    color = SaltTheme.colors.subText,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            scope.launch {
                                SharedPreferencesUtils.updateChatAiTagReminderDismissed(true)
                            }
                        }
                        .padding(horizontal = density.spaceS - 2.dp, vertical = density.spaceXs),
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onAiReminderClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        // # 标签联想条（输入 #片段 时出现）
        if (tagSuggestions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = density.sectionGap, vertical = density.spaceS),
                horizontalArrangement = Arrangement.spacedBy(density.spaceS),
            ) {
                itemsIndexed(tagSuggestions, key = { _, it -> it.tag }) { index, tag ->
                    Text(
                        text = "#${tag.tag.removePrefix("#")}",
                        color = palette.primary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Chip)
                            .clip(RoundedCornerShape(density.groupCardCorner - 6.dp))
                            .background(palette.soft)
                            .clickable { applyTagSuggestion(tag.tag) }
                            .padding(horizontal = density.spaceM, vertical = density.spaceS - 2.dp),
                    )
                }
            }
        }

        // 待发送附件预览（图片挂输入框上方与文字一起发，缩略图 / 语音条均可删）
        if (pendingAttachments.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = density.spaceM, end = density.spaceM, top = density.sectionGap),
                horizontalArrangement = Arrangement.spacedBy(density.sectionGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                itemsIndexed(pendingAttachments.toList(), key = { _, it -> it.path }) { index, attachment ->
                    Box(modifier = Modifier.motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Standard)) {
                    if (attachment.type == Attachment.Type.AUDIO) {
                        InputAudio(attachment = attachment, isEdit = true, delete = { path ->
                            pendingAttachments.removeAll { it.path == path }
                            deleteAttachmentFile(path)
                        })
                    } else {
                        Box(modifier = Modifier.size(56.dp)) {
                            InputImage(attachment = attachment, isEdit = true, delete = { path ->
                                pendingAttachments.removeAll { it.path == path }
                                deleteAttachmentFile(path)
                            })
                        }
                    }
                    }
                }
            }
            if (pendingImageCount > 0) {
                Row(
                    modifier = Modifier.padding(start = density.spaceM, end = density.spaceM, top = density.spaceS - 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$pendingImageCount/$CHAT_MAX_IMAGES",
                        color = SaltTheme.colors.subText,
                        fontSize = 11.5.sp,
                    )
                    if (!canSend) {
                        Spacer(Modifier.width(density.spaceS))
                        Text(
                            text = stringResource(R.string.chat_image_need_text),
                            color = palette.primary,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
            }
        }

        if (recordState.isRecording && !voiceMode) {
            // 加号面板录音：沿用现有录音条（取消/完成）
            RecordingBar(
                elapsedMs = recordState.elapsedMs,
                amplitude = recordState.amplitude,
                modifier = Modifier.padding(top = density.sectionGap),
                onCancel = { recordState.cancel() },
                onFinish = { recordState.finish() },
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = density.spaceS, vertical = density.spaceS),
                verticalAlignment = Alignment.Bottom,
            ) {
                // 左：语音 / 键盘切换（微信式）
                ChatBarIconButton(
                    icon = if (voiceMode) Icons.Outlined.Keyboard else Icons.Outlined.Mic,
                    description = stringResource(
                        if (voiceMode) R.string.chat_keyboard_input else R.string.chat_voice_input
                    ),
                    onClick = {
                        voiceMode = !voiceMode
                        panel = ChatPanel.NONE
                        if (voiceMode) {
                            // 语音模式下输入框不挂载，清掉 #联想避免点选时请求焦点
                            tagQuery = null
                            keyboardController?.hide()
                        } else {
                            requestInputFocus()
                            keyboardController?.show()
                        }
                    },
                )

                // 中：输入框 / 按住说话
                if (voiceMode) {
                    val recording = recordState.isRecording
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (recording) palette.soft else SaltTheme.colors.background
                            )
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        motionHaptics.light()
                                        recordState.start()
                                        tryAwaitRelease()
                                        // 权限弹窗期间松手时尚未开始录音，不触发 finish 误报失败
                                        if (recordState.isRecording) {
                                            motionHaptics.light()
                                            recordState.finish()
                                        }
                                    }
                                )
                            }
                            .padding(vertical = density.sectionGap),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                if (recording) R.string.chat_release_to_send
                                else R.string.chat_hold_to_talk
                            ),
                            color = SaltTheme.colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                } else {
                    BasicTextField(
                        value = text,
                        onValueChange = { value ->
                            text = value
                            // # 联想：光标前最后一个 # 后无空格/换行时按片段过滤标签
                            val cursor = value.selection.start.coerceAtMost(value.text.length)
                            val before = value.text.substring(0, cursor)
                            val lastHash = before.lastIndexOf('#')
                            tagQuery = if (lastHash == -1) {
                                null
                            } else {
                                val fragment = before.substring(lastHash + 1)
                                if (fragment.contains(' ') || fragment.contains('\n')) null
                                else fragment
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp, max = 120.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SaltTheme.colors.background)
                            .padding(horizontal = density.spaceM, vertical = density.sectionGap)
                            .focusRequester(focusRequester)
                            .onFocusChanged { if (it.isFocused) panel = ChatPanel.NONE },
                        textStyle = SaltTheme.textStyles.paragraph.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            color = SaltTheme.colors.text,
                        ),
                        cursorBrush = SolidColor(palette.primary),
                        maxLines = 5,
                        interactionSource = inputInteractionSource,
                        decorationBox = { innerTextField ->
                            if (text.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.input_voice_hint),
                                    color = SaltTheme.colors.subText,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        },
                    )
                }

                // 表情
                ChatBarIconButton(
                    icon = Icons.Outlined.EmojiEmotions,
                    description = stringResource(R.string.chat_emoji),
                    onClick = {
                        voiceMode = false
                        if (panel == ChatPanel.EMOJI) {
                            panel = ChatPanel.NONE
                            requestInputFocus()
                            keyboardController?.show()
                        } else {
                            panel = ChatPanel.EMOJI
                            keyboardController?.hide()
                        }
                    },
                )

                // 加号：无内容时占位（微信式）；有待发送附件时保留，方便继续加图/语音
                if (!hasContent || pendingAttachments.isNotEmpty()) {
                    ChatBarIconButton(
                        icon = Icons.Outlined.AddCircleOutline,
                        description = stringResource(R.string.more),
                        onClick = {
                            if (panel == ChatPanel.PLUS) {
                                panel = ChatPanel.NONE
                                if (!voiceMode) {
                                    requestInputFocus()
                                    keyboardController?.show()
                                }
                            } else {
                                panel = ChatPanel.PLUS
                                keyboardController?.hide()
                            }
                        },
                    )
                }
                // 发送：有内容时出现；纯图片无文字时灰置，点按提示配文字
                if (hasContent) {
                    Box(
                        modifier = Modifier
                            .motionEnter(kind = MotionEnterKind.Pop, durationMs = Motion.Standard)
                            .padding(start = 2.dp, bottom = 2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (canSend) palette.primary
                                else SaltTheme.colors.subText.copy(alpha = 0.35f)
                            )
                            .clickable { send() }
                            .padding(horizontal = density.spaceL, vertical = density.spaceS + 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.send),
                            color = if (canSend) palette.onStrong
                            else SaltTheme.colors.background.copy(alpha = 0.9f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // 表情面板
        if (panel == ChatPanel.EMOJI) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .padding(horizontal = density.spaceM, vertical = density.spaceS),
            ) {
                gridItems(CHAT_EMOJIS) { emoji ->
                    Box(
                        modifier = Modifier
                            .motionEnter(
                                index = CHAT_EMOJIS.indexOf(emoji),
                                kind = MotionEnterKind.Pop,
                                durationMs = Motion.Panel,
                                enabled = CHAT_EMOJIS.indexOf(emoji) < Motion.StaggerMax,
                            )
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { insertAtCursor(emoji) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = emoji, fontSize = 24.sp)
                    }
                }
            }
        }

        // 加号面板：只有相册 / 拍摄 / 语音三项（微信式宫格）
        if (panel == ChatPanel.PLUS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = density.spaceL, vertical = density.spaceL),
                horizontalArrangement = Arrangement.spacedBy(density.spaceXl),
            ) {
                PlusPanelItem(
                    index = 0,
                    icon = Icons.Outlined.Image,
                    label = stringResource(R.string.chat_plus_album),
                    onClick = {
                        panel = ChatPanel.NONE
                        if (pendingImageCount >= CHAT_MAX_IMAGES) {
                            toast(R.string.chat_max_images.str)
                        } else {
                            pickMultipleMedia.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                )
                PlusPanelItem(
                    index = 1,
                    icon = Icons.Outlined.PhotoCamera,
                    label = stringResource(R.string.chat_plus_camera),
                    onClick = {
                        panel = ChatPanel.NONE
                        if (pendingImageCount >= CHAT_MAX_IMAGES) {
                            toast(R.string.chat_max_images.str)
                        } else {
                            launchCamera()
                        }
                    },
                )
                PlusPanelItem(
                    index = 2,
                    icon = Icons.Outlined.Mic,
                    label = stringResource(R.string.chat_plus_voice),
                    onClick = {
                        panel = ChatPanel.NONE
                        voiceMode = false
                        recordState.start()
                    },
                )
            }
        }
    }
}

@Composable
private fun ChatBarIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .motionClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = SaltTheme.colors.text,
            modifier = Modifier.size(27.dp),
        )
    }
}

@Composable
private fun PlusPanelItem(
    index: Int = 0,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val density = LocalDensityTokens.current
    // 加号面板三格错峰弹出（260ms，35ms/格）
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Panel),
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(density.groupCardCorner - 6.dp))
                .background(SaltTheme.colors.background)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(density.spaceS - 2.dp))
        Text(text = label, color = SaltTheme.colors.subText, fontSize = 12.sp)
    }
}
