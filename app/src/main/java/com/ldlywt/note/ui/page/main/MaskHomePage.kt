package com.ldlywt.note.ui.page.main

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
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
    externalShowInputDialog: Boolean = false,
    onExternalShowInputDialogChange: (Boolean) -> Unit = {},
    externalShareDraft: String? = null,
    onExternalShareDraftConsumed: () -> Unit = {},
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }

    // 系统分享文本进来：切到聊天 tab，文本填入底部输入栏
    LaunchedEffect(externalShareDraft) {
        if (!externalShareDraft.isNullOrBlank()) selectedTab = 0
    }
    // 非聊天 tab 按返回先回聊天（列表多选态的 BackHandler 注册更晚，优先退出多选）
    BackHandler(enabled = selectedTab != 0) { selectedTab = 0 }

    when (selectedTab) {
        1 -> AllNotePage(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = { selectedTab = it },
            externalShowInputDialog = externalShowInputDialog,
            onExternalShowInputDialogChange = onExternalShowInputDialogChange,
            externalShareDraft = externalShareDraft,
            onExternalShareDraftConsumed = onExternalShareDraftConsumed,
        )
        2 -> AiSummaryPage(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = { selectedTab = it },
            isEmbedded = true,
        )
        else -> ChatHomeTab(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            onSelectTab = { selectedTab = it },
            shareDraft = externalShareDraft,
            onShareDraftConsumed = {
                onExternalShareDraftConsumed()
                onExternalShowInputDialogChange(false)
            },
        )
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
) {
    val notes = LocalMemosState.current.notes
    // 气泡流按创建时间正序展示（最新在底部）；reverseLayout 列表里用倒序喂数据
    val chatNotes = remember(notes) { notes.sortedByDescending { it.note.createTime } }
    val listState = rememberLazyListState()
    val syncViewModel: SyncViewModel = hiltViewModel()
    val syncState by syncViewModel.syncState.collectAsState()
    val autoLink by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val yesterdayLabel = stringResource(R.string.chat_yesterday)

    // 新消息到达且用户正停在底部附近时滚到底部（reverseLayout 下 index 0 即底部）
    val latestNoteId = chatNotes.firstOrNull()?.note?.noteId
    LaunchedEffect(latestNoteId) {
        if (latestNoteId != null && listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }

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
            onSyncClick = { navController.navigate(Screen.SyncSettings) { launchSingleTop = true } },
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
                        navController.navigate(Screen.SyncSettings) { launchSingleTop = true }
                    }
                }
            }
        )

        if (chatNotes.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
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
                Spacer(Modifier.height(14.dp))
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
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(chatNotes, key = { _, bean -> bean.note.noteId }) { index, bean ->
                    // 时间分隔：与上一条（时间上更早一条）跨天或间隔超过 5 分钟时显示
                    val older = chatNotes.getOrNull(index + 1)
                    val showTime = older == null ||
                        bean.note.createTime - older.note.createTime > 5 * 60 * 1000L ||
                        !isSameDay(bean.note.createTime, older.note.createTime)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (showTime) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = chatTimeLabel(bean.note.createTime, yesterdayLabel),
                                    color = SaltTheme.colors.subText,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SaltTheme.colors.subText.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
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
                            topStart = 16.dp, topEnd = 4.dp,
                            bottomEnd = 16.dp, bottomStart = 16.dp,
                        )
                    )
                    .background(palette.soft)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (!note.noteTitle.isNullOrBlank()) {
                    Text(
                        text = note.noteTitle!!,
                        color = SaltTheme.colors.text,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (note.content.isNotBlank()) Spacer(Modifier.height(4.dp))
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
                    if (hasText) Spacer(Modifier.height(8.dp))
                    // 复用卡片图片区（单图限高/多图网格/+N，点击看大图）
                    Box(modifier = Modifier.widthIn(min = 180.dp)) {
                        ImageCard(note, navController)
                    }
                }
                if (audios.isNotEmpty()) {
                    if (hasText || images.isNotEmpty()) Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
        Spacer(Modifier.width(8.dp))
        // 头像：主题色圆角方形 + 笔记图标（自己的每条记录都以「我」发出）
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.EditNote,
                contentDescription = null,
                tint = palette.onStrong,
                modifier = Modifier.size(21.dp),
            )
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

private enum class ChatPanel { NONE, EMOJI, PLUS, TAGS }

private val CHAT_EMOJIS = listOf(
    "😀", "😁", "😂", "🤣", "😊", "😍", "😘", "😎",
    "🤔", "😴", "😭", "😡", "🥳", "😇", "🙃", "😅",
    "👍", "👎", "👏", "🙏", "💪", "👌", "✌️", "🤝",
    "❤️", "🔥", "⭐", "🎉", "💡", "📌", "✅", "❌",
    "☕", "🍜", "🍰", "🌙", "☀️", "🌧️", "📚", "✏️",
    "💭", "🚀", "🎯", "⏰", "📅", "💰", "🏃", "🎵",
)

/**
 * 微信式底部输入栏：语音/键盘切换 + 输入框 + 表情 + 加号（有内容时加号变「发送」）。
 * 发送即存为卡片笔记（带默认标签逻辑与列表速记一致）；# 输入时上方出现标签联想；
 * 加号面板含相册/相机/录音/#标签；语音模式按住说话、松开直接发送（有草稿时进待发送区）。
 */
@Composable
private fun ChatInputBar(
    shareDraft: String?,
    onShareDraftConsumed: () -> Unit,
    onSent: () -> Unit,
) {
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
    val tagSortMode by SharedPreferencesUtils.tagSortMode.collectAsState(TagSortMode.RECENT)
    val allTags = LocalTags.current
    val tagList = remember(allTags, tagSortMode) {
        allTags.filterNot { it.isCityTag }.sortedByPreference(tagSortMode)
    }
    // # 联想候选：输入 #片段 时按片段过滤；加号面板 #标签 时展示全部
    val tagSuggestions = remember(tagList, tagQuery, panel) {
        when {
            tagQuery != null -> tagList.filter { it.tag.contains(tagQuery!!, ignoreCase = true) }
            panel == ChatPanel.TAGS -> tagList
            else -> emptyList()
        }
    }

    fun send() {
        val content = text.text.withDefaultTag(defaultTag)
        if (content.isBlank() && pendingAttachments.isEmpty()) return
        AudioPlayback.stop()
        memosViewModel.insertOrUpdate(
            Note(content = content, attachments = pendingAttachments.toList())
        )
        text = TextFieldValue("")
        pendingAttachments.clear()
        tagQuery = null
        panel = ChatPanel.NONE
        onSent()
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
                    handlePickFiles(setOf(uri)) { list -> pendingAttachments.addAll(list) }
                }
            }
        }
    }
    val pickMultipleMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        scope.launch {
            handlePickFiles(uris.toSet()) { list -> pendingAttachments.addAll(list) }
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
        if (panel == ChatPanel.TAGS) panel = ChatPanel.NONE
        focusRequester.requestFocus()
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
        // # 标签联想条（输入 #片段 或加号面板点 #标签 时出现）
        if (tagSuggestions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(tagSuggestions, key = { it.tag }) { tag ->
                    Text(
                        text = "#${tag.tag.removePrefix("#")}",
                        color = palette.primary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.soft)
                            .clickable { applyTagSuggestion(tag.tag) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // 待发送附件预览（图片缩略图 / 语音条，均可删）
        if (pendingAttachments.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(pendingAttachments.toList(), key = { it.path }) { attachment ->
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

        if (recordState.isRecording && !voiceMode) {
            // 加号面板录音：沿用现有录音条（取消/完成）
            RecordingBar(
                elapsedMs = recordState.elapsedMs,
                modifier = Modifier.padding(top = 10.dp),
                onCancel = { recordState.cancel() },
                onFinish = { recordState.finish() },
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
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
                            keyboardController?.hide()
                        } else {
                            focusRequester.requestFocus()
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
                                        recordState.start()
                                        tryAwaitRelease()
                                        // 权限弹窗期间松手时尚未开始录音，不触发 finish 误报失败
                                        if (recordState.isRecording) recordState.finish()
                                    }
                                )
                            }
                            .padding(vertical = 10.dp),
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
                            .padding(horizontal = 12.dp, vertical = 10.dp)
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
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        } else {
                            panel = ChatPanel.EMOJI
                            keyboardController?.hide()
                        }
                    },
                )

                // 加号 / 发送：有内容时加号变发送（微信式）
                if (hasContent) {
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp, bottom = 2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.primary)
                            .clickable { send() }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.send),
                            color = palette.onStrong,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                } else {
                    ChatBarIconButton(
                        icon = Icons.Outlined.AddCircleOutline,
                        description = stringResource(R.string.more),
                        onClick = {
                            if (panel == ChatPanel.PLUS) {
                                panel = ChatPanel.NONE
                                if (!voiceMode) {
                                    focusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                            } else {
                                panel = ChatPanel.PLUS
                                keyboardController?.hide()
                            }
                        },
                    )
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
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                gridItems(CHAT_EMOJIS) { emoji ->
                    Box(
                        modifier = Modifier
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

        // 加号面板：相册 / 相机 / 录音 / #标签（微信式宫格）
        if (panel == ChatPanel.PLUS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                PlusPanelItem(
                    icon = Icons.Outlined.Image,
                    label = stringResource(R.string.attach_photo),
                    onClick = {
                        panel = ChatPanel.NONE
                        pickMultipleMedia.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                )
                PlusPanelItem(
                    icon = Icons.Outlined.PhotoCamera,
                    label = stringResource(R.string.attach_camera),
                    onClick = {
                        panel = ChatPanel.NONE
                        launchCamera()
                    },
                )
                PlusPanelItem(
                    icon = Icons.Outlined.Mic,
                    label = stringResource(R.string.record_audio),
                    onClick = {
                        panel = ChatPanel.NONE
                        voiceMode = false
                        recordState.start()
                    },
                )
                PlusPanelItem(
                    icon = Icons.Outlined.Label,
                    label = stringResource(R.string.nav_tag),
                    onClick = {
                        panel = if (tagList.isEmpty()) ChatPanel.NONE else ChatPanel.TAGS
                        if (tagList.isEmpty()) {
                            voiceMode = false
                            insertAtCursor("#")
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        }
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
            .clickable(onClick = onClick),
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
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(14.dp))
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
        Spacer(Modifier.height(6.dp))
        Text(text = label, color = SaltTheme.colors.subText, fontSize = 12.sp)
    }
}
