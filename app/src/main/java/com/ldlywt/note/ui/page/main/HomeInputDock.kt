package com.ldlywt.note.ui.page.main

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.AudioPlayback
import com.ldlywt.note.component.RecordingBar
import com.ldlywt.note.component.rememberAudioRecorderState
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.input.InputAudio
import com.ldlywt.note.ui.page.input.InputImage
import com.ldlywt.note.ui.theme.LocalAppPalette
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

/** 待发送图片上限（相册多选 + 拍摄合计）。 */
private const val DOCK_MAX_IMAGES = 9

/**
 * 首页统一输入坞（设计稿 A）：聊天 / 列表 / AI 三 tab 共用同一条悬浮胶囊，
 * 位置、形状、按钮永不跳动，只有占位文字随 tab 变（AI 为「问问你的笔记…」）。
 * 左「+」永远 = 添加（相册 / 拍摄 / 语音三格面板，展开时转 45° 变 ×），
 * 麦克风点按录音，右橙色「↑」永远 = 发送（空输入灰置但不隐藏、不移位）。
 * 横幅 / 标签行 / 待发送附件 / 引用回复 / 「+」面板都是与坞同宽的附件，
 * 贴在坞上方展开。草稿与待发送附件在三 tab 间共享，切 tab 不丢。
 *
 * 发送语义：聊天 / 列表存为卡片笔记（图片挂坞上方与文字一起发，纯图不发；
 * 无标签且 AI 自动标签开时回调 [onAutoTagPending] 显示生成中 chip）；
 * AI tab 把文字交给 [onSendToAi] 进 AI 对话（附件保留在坞里，切回聊天/列表再发，
 * AI 对话暂不支持附件）。引用回复（[parentNote]）随发送挂到原笔记下。
 */
@Composable
fun HomeInputDock(
    selectedTab: Int,
    // 草稿与待发送附件由 MaskHomePage 持有（rememberSaveable）：批量选择时输入坞
    // 暂时收起、或从 AI tab 跳对话页再回来，坞重新挂载时草稿/附件都不丢。
    textState: MutableState<TextFieldValue>,
    pendingAttachments: SnapshotStateList<Attachment>,
    shareDraft: String?,
    onShareDraftConsumed: () -> Unit,
    focusRequestSignal: Int,
    onFocusRequestConsumed: () -> Unit,
    parentNote: NoteShowBean?,
    onClearParentNote: () -> Unit,
    onAutoTagPending: (Long) -> Unit,
    // 01 速记分诊：发送落库后回调 noteId，气泡下方非阻塞出建议卡
    onNoteSent: (Long) -> Unit = {},
    onOpenAiSettings: () -> Unit,
    onSendToAi: (String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val memosViewModel = LocalMemosViewModel.current
    val palette = LocalAppPalette.current
    val motionHaptics = rememberMotionHaptics()

    var text by textState
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    var tagQuery by remember { mutableStateOf<String?>(null) }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }

    val defaultTag by SharedPreferencesUtils.defaultTag.collectAsState("")
    // AI 自动标签是否可用 = 已开启薪火 + 开关开 + 所选通道已填 Key；
    // null 表示 DataStore 尚未读到，先不闪提醒条。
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
    // 提醒附件只挂在聊天 / 列表（AI tab 不挂，见设计稿原型）
    val showAiReminder = selectedTab != 2 && aiReminderDismissed == false &&
        aiAutoTag != null && hasAiKey != null && proActivated != null && !aiTagEnabled

    val tagSortMode by SharedPreferencesUtils.tagSortMode.collectAsState(TagSortMode.RECENT)
    val allTags = LocalTags.current
    val tagList = remember(allTags, tagSortMode) {
        allTags.filterNot { it.isCityTag }.sortedByPreference(tagSortMode)
    }
    // # 联想候选：输入 #片段 时按片段过滤，标签行以同宽附件挂在坞上方
    val tagSuggestions = remember(tagList, tagQuery) {
        if (tagQuery != null) {
            tagList.filter { it.tag.contains(tagQuery!!, ignoreCase = true) }
        } else {
            emptyList()
        }
    }
    val pendingImageCount = pendingAttachments.count { it.type == Attachment.Type.IMAGE }
    val hasPendingAudio = pendingAttachments.any { it.type == Attachment.Type.AUDIO }
    // 纯图片不发：无文字且无语音时发送灰置，点按提示配文字；语音可单独发，图片随语音一起发。
    // AI tab 必须有文字（附件不进 AI 对话）。
    val canSend = if (selectedTab == 2) {
        text.text.isNotBlank()
    } else {
        text.text.isNotBlank() || hasPendingAudio
    }

    fun clearDraft() {
        text = TextFieldValue("")
        tagQuery = null
        panelOpen = false
    }

    fun send() {
        if (!canSend) {
            if (pendingImageCount > 0) toast(R.string.chat_image_need_text.str)
            return
        }
        motionHaptics.light()
        if (selectedTab == 2) {
            val question = text.text.trim()
            // Key 未就绪时父级改跳配置页且不回调 consumed，草稿保留
            onSendToAi(question) { clearDraft() }
            return
        }
        val content = text.text.withDefaultTag(defaultTag)
        // 无标签（默认标签也算有标签）且 AI 自动标签开时，落库后气泡下显示生成中状态
        val willAutoTag = aiTagEnabled && content.isNotBlank() &&
            !TopicUtils.pattern.matcher(content).find()
        AudioPlayback.stop()
        memosViewModel.insertChatNote(
            Note(
                content = content,
                attachments = pendingAttachments.toList(),
                parentNoteId = parentNote?.note?.noteId,
            )
        ) { noteId ->
            if (willAutoTag) onAutoTagPending(noteId)
            onNoteSent(noteId)
        }
        pendingAttachments.clear()
        onClearParentNote()
        clearDraft()
    }

    /** 图片进待发送区：合计最多 9 张，超出的删掉已拷贝文件并提示。 */
    fun addPendingImages(list: List<Attachment>) {
        val room = DOCK_MAX_IMAGES - pendingAttachments.count { it.type == Attachment.Type.IMAGE }
        if (list.size > room) toast(R.string.chat_max_images.str)
        list.take(room.coerceAtLeast(0)).forEach { pendingAttachments.add(it) }
        list.drop(room.coerceAtLeast(0)).forEach { deleteAttachmentFile(it.path) }
        if (selectedTab == 2 && list.isNotEmpty()) toast(R.string.ai_dock_attachment_hint.str)
    }

    val recordState = rememberAudioRecorderState(
        onRecorded = { attachment ->
            // 无草稿时语音直接发送成卡；有文字/附件草稿或在 AI tab 则进待发送区
            if (selectedTab != 2 && text.text.isBlank() && pendingAttachments.isEmpty() &&
                parentNote == null
            ) {
                memosViewModel.insertChatNote(
                    Note(
                        content = "".withDefaultTag(defaultTag),
                        attachments = listOf(attachment),
                    )
                ) {}
            } else {
                pendingAttachments.add(attachment)
                if (selectedTab == 2) toast(R.string.ai_dock_attachment_hint.str)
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
        contract = ActivityResultContracts.PickMultipleVisualMedia(DOCK_MAX_IMAGES)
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

    fun requestInputFocus() {
        runCatching { focusRequester.requestFocus() }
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

    // 系统分享文本填入输入坞
    LaunchedEffect(shareDraft) {
        if (!shareDraft.isNullOrBlank()) {
            val merged = if (text.text.isBlank()) shareDraft
            else text.text.trimEnd() + "\n\n" + shareDraft
            text = TextFieldValue(merged, TextRange(merged.length))
            onShareDraftConsumed()
        }
    }

    // 外部请求聚焦（分享进来 / 点评论回复）：聚焦并弹键盘，处理完立即清零信号。
    // 信号不清零的话，输入坞每次重新挂载（返回首页 / 退出批量选择 / 冷启动恢复）
    // 都会重跑这个 effect，误弹键盘。
    LaunchedEffect(focusRequestSignal) {
        if (focusRequestSignal > 0) {
            requestInputFocus()
            keyboardController?.show()
            onFocusRequestConsumed()
        }
    }

    BackHandler(enabled = panelOpen) { panelOpen = false }

    val plusRotation by animateFloatAsState(
        targetValue = if (panelOpen) 45f else 0f,
        animationSpec = tween(220, easing = Motion.StandardEasing),
        label = "dockPlusRotation",
    )
    val sendBackground by androidx.compose.animation.animateColorAsState(
        targetValue = if (canSend) palette.primary
        else SaltTheme.colors.subText.copy(alpha = 0.22f),
        animationSpec = tween(180, easing = Motion.StandardEasing),
        label = "dockSendBackground",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            // 坞区顶部渐隐：内容从坞后滚过时柔和消失（设计稿 dock-zone 渐变）
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.26f to SaltTheme.colors.background,
                    1f to SaltTheme.colors.background,
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 6.dp, bottom = 12.dp)
    ) {
        // ---- 附件区：全部与坞同宽，距坞 9dp，展开 220ms 高度 + 淡入 ----
        AnimatedVisibility(
            visible = panelOpen,
            enter = expandVertically(tween(220, easing = Motion.StandardEasing)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220, easing = Motion.StandardEasing)) + fadeOut(tween(180)),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.08f)
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .background(SaltTheme.colors.subBackground)
                        .border(
                            width = 1.dp,
                            color = SaltTheme.colors.subText.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    DockPlusTile(
                        index = 0,
                        icon = Icons.Outlined.Image,
                        label = stringResource(R.string.chat_plus_album),
                        onClick = {
                            panelOpen = false
                            if (pendingImageCount >= DOCK_MAX_IMAGES) {
                                toast(R.string.chat_max_images.str)
                            } else {
                                pickMultipleMedia.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                    )
                    DockPlusTile(
                        index = 1,
                        icon = Icons.Outlined.PhotoCamera,
                        label = stringResource(R.string.chat_plus_camera),
                        onClick = {
                            panelOpen = false
                            if (pendingImageCount >= DOCK_MAX_IMAGES) {
                                toast(R.string.chat_max_images.str)
                            } else {
                                launchCamera()
                            }
                        },
                    )
                    DockPlusTile(
                        index = 2,
                        icon = Icons.Outlined.Mic,
                        label = stringResource(R.string.chat_plus_voice),
                        onClick = {
                            panelOpen = false
                            keyboardController?.hide()
                            recordState.start()
                        },
                    )
                }
                Spacer(Modifier.size(9.dp))
            }
        }

        AnimatedVisibility(
            visible = tagSuggestions.isNotEmpty(),
            enter = expandVertically(tween(220, easing = Motion.StandardEasing)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220, easing = Motion.StandardEasing)) + fadeOut(tween(180)),
        ) {
            Column {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(tagSuggestions, key = { _, it -> it.tag }) { index, tag ->
                        Text(
                            text = "#${tag.tag.removePrefix("#")}",
                            color = palette.primary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier
                                .motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Chip)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SaltTheme.colors.subBackground)
                                .border(
                                    width = 1.dp,
                                    color = palette.primary.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .clickable { applyTagSuggestion(tag.tag) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.size(9.dp))
            }
        }

        AnimatedVisibility(
            visible = showAiReminder,
            enter = expandVertically(tween(220, easing = Motion.StandardEasing)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220, easing = Motion.StandardEasing)) + fadeOut(tween(180)),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.soft)
                        .padding(start = 15.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.chat_ai_reminder),
                        color = SaltTheme.colors.text,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.chat_ai_reminder_enable),
                        color = palette.primary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenAiSettings() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    // × = 不再提醒（持久化关闭，整条消失不留痕）
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    SharedPreferencesUtils.updateChatAiTagReminderDismissed(true)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.chat_ai_reminder_never),
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.size(9.dp))
            }
        }

        AnimatedVisibility(
            visible = parentNote != null,
            enter = expandVertically(tween(220, easing = Motion.StandardEasing)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220, easing = Motion.StandardEasing)) + fadeOut(tween(180)),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.soft)
                        .padding(start = 15.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = parentNote?.note?.content ?: "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = SaltTheme.colors.subText,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { onClearParentNote() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.size(9.dp))
            }
        }

        AnimatedVisibility(
            visible = pendingAttachments.isNotEmpty(),
            enter = expandVertically(tween(220, easing = Motion.StandardEasing)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220, easing = Motion.StandardEasing)) + fadeOut(tween(180)),
        ) {
            Column {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SaltTheme.colors.subBackground)
                        .border(
                            width = 1.dp,
                            color = SaltTheme.colors.subText.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(pendingAttachments.toList(), key = { _, it -> it.path }) { index, attachment ->
                            Box(
                                modifier = Modifier.motionEnter(
                                    index = index,
                                    kind = MotionEnterKind.Pop,
                                    durationMs = Motion.Standard
                                )
                            ) {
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
                            modifier = Modifier.padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$pendingImageCount/$DOCK_MAX_IMAGES",
                                color = SaltTheme.colors.subText,
                                fontSize = 11.5.sp,
                            )
                            if (!canSend) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.chat_image_need_text),
                                    color = palette.primary,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.size(9.dp))
            }
        }

        if (recordState.isRecording) {
            RecordingBar(
                elapsedMs = recordState.elapsedMs,
                amplitude = recordState.amplitude,
                onCancel = { recordState.cancel() },
                onFinish = { recordState.finish() },
            )
            Spacer(Modifier.size(9.dp))
        }

        // ---- 输入坞本体：悬浮胶囊，高 54dp 起（多行长高），全圆角 ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(27.dp),
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.10f)
                )
                .clip(RoundedCornerShape(27.dp))
                .background(SaltTheme.colors.subBackground)
                .border(
                    width = 1.dp,
                    color = SaltTheme.colors.subText.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(27.dp)
                )
                .padding(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // 左「+」添加：42dp 圆，轨道底；面板展开时转 45° 变 ×、底色转主题浅底
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (panelOpen) palette.soft else palette.track)
                    .motionClickable {
                        panelOpen = !panelOpen
                        if (panelOpen) keyboardController?.hide()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.home_dock_add),
                    tint = if (panelOpen) palette.primary else SaltTheme.colors.text,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(plusRotation),
                )
            }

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
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { if (it.isFocused) panelOpen = false },
                textStyle = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 21.sp,
                    color = SaltTheme.colors.text,
                ),
                cursorBrush = SolidColor(palette.primary),
                maxLines = 5,
                decorationBox = { innerTextField ->
                    if (text.text.isEmpty()) {
                        Text(
                            text = stringResource(
                                if (selectedTab == 2) R.string.home_dock_ai_hint
                                else R.string.home_dock_hint
                            ),
                            color = SaltTheme.colors.subText,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                },
            )

            // 麦克风：点按录音（录音条挂坞上方，取消/完成）
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 42.dp)
                    .clip(CircleShape)
                    .motionClickable {
                        panelOpen = false
                        keyboardController?.hide()
                        recordState.start()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = stringResource(R.string.chat_voice_input),
                    tint = if (recordState.isRecording) Color(0xFFC0392B)
                    else SaltTheme.colors.text,
                    modifier = Modifier.size(22.dp),
                )
            }

            // 右「↑」发送：42dp 圆，永不隐藏/移位；有内容点亮主题色
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(sendBackground)
                    .motionClickable { send() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = stringResource(R.string.send),
                    tint = if (canSend) palette.onStrong else SaltTheme.colors.background,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** 「+」面板一格：52dp 圆角方块（主题浅底 + 主题色图标）+ 标签，三格固定。 */
@Composable
private fun DockPlusTile(
    index: Int,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Panel)
            .clip(RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(palette.soft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.size(8.dp))
        Text(text = label, color = SaltTheme.colors.text, fontSize = 13.sp)
    }
}
