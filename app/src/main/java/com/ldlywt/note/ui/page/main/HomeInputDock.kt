package com.ldlywt.note.ui.page.main

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.setValue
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
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.deleteAttachmentFile
import com.ldlywt.note.utils.handlePickFiles
import com.ldlywt.note.utils.sortedByPreference
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.ldlywt.note.utils.withDefaultTag
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.launch
import java.io.File

/** 待发送图片上限（相册多选 + 拍摄合计）。 */
private const val DOCK_MAX_IMAGES = 9

/**
 * 首页统一输入坞：聊天 / 列表共用，AI tab 不显示。
 * 单行紧凑一行三列（左「+」/ 中间输入 / 右语音+发送）；写满一行展开为上下两行，
 * 文字全宽在上、「+」/语音/发送落底部一行，删到 12 字以内收回。发送为主题色
 * strong 圆钮，空状态置灰、有内容亮起、永不隐藏。待发送附件 / 引用回复在坞内
 * 文字上方整行；标签行 / 「+」面板与坞同宽贴在坞上方展开。
 * 草稿与待发送附件在三 tab 间共享，切 tab 不丢。
 *
 * 发送语义：聊天 / 列表存为卡片笔记（图片挂坞上方与文字一起发，纯图不发），
 * 落库后回调 [onNoteSent]（本地模式聊天页出分诊建议卡，AI 模式静默打标签，
 * 双流程判定在 MaskHomePage / TagNoteRepo，输入坞不感知）；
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
    // 发送落库后回调 noteId：本地模式气泡下方非阻塞出分诊建议卡
    onNoteSent: (Long) -> Unit = {},
    // 首次新增把关：示例笔记待询问时先弹框问清不清，答完再执行新增动作
    onBeforeAdd: (() -> Unit) -> Unit = { it() },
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
    // 输入坞两态：单行紧凑（按钮夹文字左右）/ 多行展开（文字全宽、按钮落底部一行）。
    // 写满一行自动展开，删到 12 字以内收回（迟滞防临界抖动）；附件/引用强制展开。
    var dockExpanded by rememberSaveable { mutableStateOf(false) }
    var tagQuery by remember { mutableStateOf<String?>(null) }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }
    // 发送防连点（P1-19）：落库回调/失败前不重复发送同一草稿
    var sending by remember { mutableStateOf(false) }

    val defaultTag by SharedPreferencesUtils.defaultTag.collectAsState("")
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
        if (sending) return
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
        // 首次发送自己的笔记：先问是否清掉默认示例数据，答完再落库（草稿不丢）
        sending = true
        onBeforeAdd {
            val content = text.text.withDefaultTag(defaultTag)
            val draftText = text
            val draftAttachments = pendingAttachments.toList()
            val draftParent = parentNote
            AudioPlayback.stop()
            memosViewModel.insertChatNote(
                Note(
                    content = content,
                    attachments = draftAttachments,
                    parentNoteId = draftParent?.note?.noteId,
                ),
                onInserted = { noteId ->
                    sending = false
                    onNoteSent(noteId)
                },
                onError = {
                    // 保存失败恢复草稿，不丢输入（P1-20）
                    sending = false
                    if (text.text.isBlank()) text = draftText
                    if (pendingAttachments.isEmpty()) {
                        pendingAttachments.addAll(draftAttachments)
                    }
                },
            )
            pendingAttachments.clear()
            onClearParentNote()
            clearDraft()
        }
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
                // 语音直发同样回调：有配文/转写文本时本地出分诊卡、AI 静默打标签；
                // 纯语音无正文时两边都自动跳过，不打扰快速记录
                if (!sending) {
                sending = true
                onBeforeAdd {
                    memosViewModel.insertChatNote(
                        Note(
                            content = "".withDefaultTag(defaultTag),
                            attachments = listOf(attachment),
                        ),
                        onInserted = { noteId ->
                            sending = false
                            onNoteSent(noteId)
                        },
                        onError = { sending = false },
                    )
                }
                }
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
        targetValue = if (canSend) palette.strong
        else SaltTheme.colors.subText.copy(alpha = 0.35f),
        animationSpec = tween(180, easing = Motion.StandardEasing),
        label = "dockSendBackground",
    )

    LaunchedEffect(text.text, pendingAttachments.size, parentNote) {
        dockExpanded = when {
            pendingAttachments.isNotEmpty() || parentNote != null -> true
            text.text.contains('\n') || text.text.length > 16 -> true
            text.text.length <= 12 -> false
            else -> dockExpanded
        }
    }
    val dockAnim = tween<androidx.compose.ui.unit.Dp>(220, easing = Motion.StandardEasing)
    val dockCorner by animateDpAsState(if (dockExpanded) 24.dp else 28.dp, dockAnim, label = "dockCorner")
    val dockPadH by animateDpAsState(if (dockExpanded) 16.dp else 8.dp, dockAnim, label = "dockPadH")
    val dockPadTop by animateDpAsState(if (dockExpanded) 14.dp else 8.dp, dockAnim, label = "dockPadTop")
    val dockPadBottom by animateDpAsState(if (dockExpanded) 10.dp else 8.dp, dockAnim, label = "dockPadBottom")
    // 文字左右让位：紧凑态给「+」/语音+发送留位，展开态全宽（左右各 2dp）
    val textPadStart by animateDpAsState(if (dockExpanded) 2.dp else 42.dp, dockAnim, label = "dockTextStart")
    val textPadEnd by animateDpAsState(if (dockExpanded) 2.dp else 84.dp, dockAnim, label = "dockTextEnd")
    val textPadV by animateDpAsState(if (dockExpanded) 0.dp else 8.dp, dockAnim, label = "dockTextV")
    // 底行按钮横向位置两态一致（手指记忆）：展开态内边距变大，按钮行反向收窄补偿
    val btnPadStart by animateDpAsState(if (dockExpanded) 7.dp else 8.dp, dockAnim, label = "dockBtnStart")
    val btnPadEnd by animateDpAsState(if (dockExpanded) 9.dp else 8.dp, dockAnim, label = "dockBtnEnd")
    val bottomRowSpace by animateDpAsState(if (dockExpanded) 46.dp else 0.dp, dockAnim, label = "dockBottomSpace")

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
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 8.dp)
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
                            elevation = 8.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = Color.Black.copy(alpha = 0.08f),
                            spotColor = Color.Black.copy(alpha = 0.05f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(SaltTheme.colors.subBackground)
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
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
                Spacer(Modifier.size(8.dp))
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
                            color = SaltTheme.colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier
                                .motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Chip)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SaltTheme.colors.subBackground)
                                .clickable { applyTagSuggestion(tag.tag) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.size(8.dp))
            }
        }

        if (recordState.isRecording) {
            RecordingBar(
                elapsedMs = recordState.elapsedMs,
                amplitude = recordState.amplitude,
                onCancel = { recordState.cancel() },
                onFinish = { recordState.finish() },
            )
            Spacer(Modifier.size(8.dp))
        }

        // ---- 输入坞本体：主题输入底。单行紧凑一行三列，写满展开为上下两行 ----
        // 文字框始终是同一节点（按钮行浮层对齐底部），两态切换不重挂载、不丢焦点/键盘。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(dockCorner))
                .background(LocalThemeTokens.current.inputBackground)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = dockPadH, end = dockPadH, top = dockPadTop, bottom = dockPadBottom)
            ) {
                // 引用回复：文字上方整行
                AnimatedVisibility(
                    visible = parentNote != null,
                    enter = expandVertically(tween(220, easing = Motion.StandardEasing)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220, easing = Motion.StandardEasing)) + fadeOut(tween(180)),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SaltTheme.colors.background.copy(alpha = 0.55f))
                                .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = parentNote?.note?.content ?: "",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = SaltTheme.colors.subText,
                                fontSize = 13.5.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onClearParentNote() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.close),
                                    tint = SaltTheme.colors.subText,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                    }
                }

                // 待发送附件：文字上方整行
                AnimatedVisibility(
                    visible = pendingAttachments.isNotEmpty(),
                    enter = expandVertically(tween(220, easing = Motion.StandardEasing)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220, easing = Motion.StandardEasing)) + fadeOut(tween(180)),
                ) {
                    Column {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                        Box(modifier = Modifier.size(58.dp)) {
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
                                modifier = Modifier.padding(top = 8.dp),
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
                                        color = SaltTheme.colors.subText,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                    }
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
                    onTextLayout = { layout ->
                        // 紧凑态实际排版超过一行即展开（13 字以上才判，防收回后立刻再展开抖动）
                        if (!dockExpanded && layout.lineCount > 1 && text.text.length > 12) {
                            dockExpanded = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp, max = 144.dp)
                        .padding(
                            start = textPadStart,
                            end = textPadEnd,
                            top = textPadV,
                            bottom = textPadV,
                        )
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.isFocused) panelOpen = false },
                    textStyle = SaltTheme.textStyles.paragraph.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = SaltTheme.colors.text,
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    maxLines = 6,
                    decorationBox = { innerTextField ->
                        if (text.text.isEmpty()) {
                            Text(
                                text = stringResource(
                                    if (selectedTab == 2) R.string.home_dock_ai_hint
                                    else R.string.home_dock_hint
                                ),
                                color = SaltTheme.colors.subText,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    },
                )

                // 展开态底行占位（按钮行浮层落在此处）；紧凑态为 0，按钮与文字同行
                Spacer(Modifier.height(bottomRowSpace))
            }

            // 按钮行：左「+」，右语音 + 发送；两态横向位置一致
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = btnPadStart, end = btnPadEnd, bottom = dockPadBottom),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .motionClickable {
                            if (panelOpen) {
                                panelOpen = false
                            } else {
                                // 首次点新增：先问是否清掉默认示例数据
                                onBeforeAdd {
                                    panelOpen = true
                                    keyboardController?.hide()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.home_dock_add),
                        tint = SaltTheme.colors.text,
                        modifier = Modifier
                            .size(25.dp)
                            .rotate(plusRotation),
                    )
                }

                Spacer(Modifier.weight(1f))

                // 麦克风：点按录音（录音条挂坞上方，取消/完成）
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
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
                        modifier = Modifier.size(23.dp),
                    )
                }

                Spacer(Modifier.width(2.dp))

                // 「↑」发送：40dp 主题色 strong 圆，空状态置灰、有内容亮起，永不隐藏
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(sendBackground)
                        .motionClickable { send() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowUpward,
                        contentDescription = stringResource(R.string.send),
                        tint = if (canSend) palette.onStrong else Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** 「+」面板一格：56dp 灰圆 + 黑色线条图标 + 标签，三格固定（抽屉底部灰圆按钮同款）。 */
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(SaltTheme.colors.background),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.size(8.dp))
        Text(text = label, color = SaltTheme.colors.text, fontSize = 13.sp)
    }
}
