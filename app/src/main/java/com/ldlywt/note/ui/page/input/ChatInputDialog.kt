package com.ldlywt.note.ui.page.input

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.component.AudioPlayback
import com.ldlywt.note.component.RecordingBar
import com.ldlywt.note.component.rememberAudioRecorderState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.main.SlantedTagIcon
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.handlePickFiles
import com.ldlywt.note.utils.sortedByPreference
import com.ldlywt.note.utils.withDefaultTag
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ChatInputDialog(
    isShow: Boolean,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    parentNote: NoteShowBean? = null,
    initialText: String? = null,
    onInitialTextConsumed: () -> Unit = {},
    onExpandedChange: (Boolean) -> Unit = {},
    dismiss: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    // 用 rememberSaveable 保存草稿：横竖屏切换（Activity 重建）后保留已输入内容
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val context = LocalContext.current
    var tagMenuExpanded by remember { mutableStateOf(false) }
    var tagSearchQuery by remember { mutableStateOf<String?>(null) }
    var attachMenuExpanded by remember { mutableStateOf(false) }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }
    val tagSortMode by SharedPreferencesUtils.tagSortMode.collectAsState(TagSortMode.RECENT)
    val defaultTag by SharedPreferencesUtils.defaultTag.collectAsState("")
    val allTags = LocalTags.current
    val tagList = remember(allTags, tagSortMode) {
        allTags.filterNot { it.isCityTag }.sortedByPreference(tagSortMode)
    }
    val memosViewModel = LocalMemosViewModel.current
    val memoInputViewModel = hiltViewModel<MemoInputViewModel>()

    val recordState = rememberAudioRecorderState(
        onRecorded = { attachment -> memoInputViewModel.uploadAttachments.add(attachment) },
        onError = { toast(R.string.record_failed.str) },
        onPermissionDenied = { toast(R.string.record_permission_denied.str) }
    )

    var isFocused by remember { mutableStateOf(false) }
    val isActive by remember {
        derivedStateOf {
            isShow || isFocused || text.text.isNotEmpty() ||
                memoInputViewModel.uploadAttachments.isNotEmpty() || recordState.isRecording
        }
    }
    val isInteracting by remember {
        derivedStateOf { isShow || isFocused || recordState.isRecording }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var lastImeVisible by remember { mutableStateOf(false) }
    // 横竖屏切换时键盘会先收起再弹出，不能用「键盘收起」判定为用户收起输入。
    // 记录当前方向，方向发生变化的那一帧跳过自动关闭，避免误关导致草稿丢失。
    val orientation = LocalConfiguration.current.orientation
    var lastOrientation by rememberSaveable { mutableIntStateOf(orientation) }

    LaunchedEffect(isInteracting) {
        onExpandedChange(isInteracting)
    }

    LaunchedEffect(isImeVisible, orientation) {
        val orientationChanged = lastOrientation != orientation
        if (orientationChanged) {
            lastOrientation = orientation
            lastImeVisible = isImeVisible
            return@LaunchedEffect
        }
        if (lastImeVisible && !isImeVisible && isFocused && !recordState.isRecording) {
            focusManager.clearFocus()
            dismiss()
        }
        lastImeVisible = isImeVisible
    }

    LaunchedEffect(isImeVisible) {
        if (isImeVisible) attachMenuExpanded = false
    }

    LaunchedEffect(recordState.isRecording) {
        if (recordState.isRecording) {
            focusManager.clearFocus()
            softwareKeyboardController?.hide()
        }
    }

    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            photoImageUri?.let { uri ->
                coroutineScope.launch {
                    handlePickFiles(setOf(uri)) { list ->
                        memoInputViewModel.uploadAttachments.addAll(list)
                    }
                }
            }
        }
    }

    val pickMultipleMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        coroutineScope.launch {
            handlePickFiles(uris.toSet()) { list ->
                memoInputViewModel.uploadAttachments.addAll(list)
            }
        }
    }

    fun submit() = coroutineScope.launch {
        AudioPlayback.stop()
        // 新建速记时自动附加默认标签（引用回复也可以带上，方便统一收件箱）
        val content = text.text.withDefaultTag(defaultTag)
        if (content.isNotBlank() || memoInputViewModel.uploadAttachments.isNotEmpty()) {
            memosViewModel.insertOrUpdate(Note(content = content, attachments = memoInputViewModel.uploadAttachments.toList(), parentNoteId = parentNote?.note?.noteId))
            text = TextFieldValue("")
            memoInputViewModel.clearAttachments()
        }
        focusManager.clearFocus()
        softwareKeyboardController?.hide()
        dismiss()
    }

    // 系统分享进来的文本：打开输入框时填入，光标放到末尾；消费后立即清空草稿
    LaunchedEffect(isShow, initialText) {
        if (isShow && !initialText.isNullOrBlank()) {
            val merged = if (text.text.isBlank()) {
                initialText
            } else {
                text.text.trimEnd() + "\n\n" + initialText
            }
            text = TextFieldValue(merged, TextRange(merged.length))
            onInitialTextConsumed()
        }
    }

    LaunchedEffect(isShow) {
        if (isShow && !recordState.isRecording) {
            focusRequester.requestFocus()
            softwareKeyboardController?.show()
        }
    }

    // 处理返回键：一步到位清除焦点、隐藏键盘并收起状态
    BackHandler(enabled = isActive || isFocused) {
        if (recordState.isRecording) {
            recordState.cancel()
            return@BackHandler
        }
        focusManager.clearFocus()
        softwareKeyboardController?.hide()
        dismiss()
    }

    val hasContent = text.text.isNotBlank() || memoInputViewModel.uploadAttachments.isNotEmpty()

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

    @Composable
    fun TagButton() {
        val tokens = LocalDensityTokens.current
        IconButton(
            onClick = {
                attachMenuExpanded = false
                tagSearchQuery = ""
                tagMenuExpanded = !tagMenuExpanded && tagList.isNotEmpty()
            },
            modifier = Modifier.size(maxOf(tokens.topCircleButton + 2.dp, tokens.touchTargetMin))
        ) {
            SlantedTagIcon(
                color = SaltTheme.colors.text,
                modifier = Modifier.size(tokens.iconGlyph + 3.dp)
            )
        }
    }

    // 语音按钮：直接接现有录音逻辑（与附件菜单「录音」同一入口）
    @Composable
    fun MicButton() {
        val tokens = LocalDensityTokens.current
        IconButton(
            onClick = {
                attachMenuExpanded = false
                tagMenuExpanded = false
                recordState.start()
            },
            modifier = Modifier.size(maxOf(tokens.topCircleButton + 2.dp, tokens.touchTargetMin))
        ) {
            Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = stringResource(R.string.record_audio),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(tokens.iconGlyph + 3.dp)
            )
        }
    }

    @Composable
    fun AttachButton() {
        val tokens = LocalDensityTokens.current
        val palette = LocalAppPalette.current
        Box {
            // 「＋」主题色实心圆钮 + 白图标（触摸区保持 46dp，圆钮 36dp）
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clickable { attachMenuExpanded = !attachMenuExpanded },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(tokens.iconBoxSmall)
                        .clip(CircleShape)
                        .background(palette.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.more),
                        tint = palette.onStrong,
                        modifier = Modifier.size(tokens.iconGlyph + 2.dp)
                    )
                }
            }

            if (attachMenuExpanded) {
                Popup(
                    alignment = Alignment.BottomStart,
                    offset = IntOffset(0, -8),
                    onDismissRequest = { attachMenuExpanded = false },
                    properties = PopupProperties(focusable = false)
                ) {
                    Column(
                        modifier = Modifier
                            .width(160.dp)
                            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                            .background(SaltTheme.colors.background)
                            .border(
                                width = 1.dp,
                                color = SaltTheme.colors.subText.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(tokens.groupCardCorner - 4.dp)
                            )
                            .padding(vertical = tokens.spaceS)
                    ) {
                        AttachMenuItem(
                            label = stringResource(R.string.record_audio),
                            icon = Icons.Outlined.Mic
                        ) {
                            attachMenuExpanded = false
                            recordState.start()
                        }
                        AttachMenuItem(
                            label = stringResource(R.string.attach_camera),
                            icon = Icons.Outlined.PhotoCamera
                        ) {
                            attachMenuExpanded = false
                            launchCamera()
                        }
                        AttachMenuItem(
                            label = stringResource(R.string.attach_photo),
                            icon = Icons.Outlined.Image
                        ) {
                            attachMenuExpanded = false
                            pickMultipleMedia.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun SendButton() {
        val tokens = LocalDensityTokens.current
        Box(
            modifier = Modifier
                .size(maxOf(tokens.iconBoxSmall, tokens.touchTargetMin))
                .clip(CircleShape)
                .clickable { submit() },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(tokens.iconBoxSmall)
                    .clip(CircleShape)
                    .background(SaltTheme.colors.text),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.send),
                    tint = SaltTheme.colors.background,
                    modifier = Modifier.size(tokens.iconGlyph - 2.dp)
                )
            }
        }
    }

    @OptIn(UnstableSaltApi::class)
    @Composable
    fun TagSuggestionMenu(tagList: List<Tag>) {
        val filteredTags = remember(tagList, tagSearchQuery) {
            if (tagSearchQuery == null) tagList
            else tagList.filter { it.tag.contains(tagSearchQuery!!, ignoreCase = true) }
        }

        fun insertTagText(tagContent: String) {
            val newText = text.text.replaceRange(text.selection.min, text.selection.max, tagContent)
            text = text.copy(newText, TextRange(text.selection.min + tagContent.length))
        }

        fun replaceTagText(tagContent: String) {
            val cursorPos = text.selection.start
            val textBeforeCursor = text.text.substring(0, cursorPos)
            val lastHashIndex = textBeforeCursor.lastIndexOf('#')
            if (lastHashIndex != -1) {
                val replacement = "#${tagContent.removePrefix("#")} "
                val newText = text.text.replaceRange(lastHashIndex, cursorPos, replacement)
                text = text.copy(newText, TextRange(lastHashIndex + replacement.length))
            }
        }

        if (filteredTags.isNotEmpty() && tagMenuExpanded) {
            PopupMenu(
                modifier = Modifier.wrapContentHeight().heightIn(max = 320.dp),
                expanded = tagMenuExpanded,
                onDismissRequest = { tagMenuExpanded = false; tagSearchQuery = null },
                properties = PopupProperties(focusable = false)
            ) {
                filteredTags.forEach { tag ->
                    PopupMenuItem(
                        onClick = {
                            val hasHashBeforeCursor =
                                text.text.substring(0, text.selection.start).lastIndexOf('#') != -1
                            if (tagSearchQuery != null && hasHashBeforeCursor) replaceTagText(tag.tag)
                            else insertTagText("#${tag.tag.removePrefix("#")} ")
                            tagMenuExpanded = false
                            tagSearchQuery = null
                        },
                        text = tag.tag
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            // 从输入卡片上方缓冲区到屏幕底部整体拦截触摸，避免误触背后的笔记卡片
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .imePadding()
            .padding(top = tokens.spaceXl + 2.dp)
    ) {
        // 输入 # 时的标签补全弹框（锚定在输入卡片上方）
        TagSuggestionMenu(tagList)

        // 1. 引用回复内容 (活跃状态且有引用时显示)
        if (isActive && parentNote != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = tokens.spaceM, end = tokens.spaceM, top = tokens.spaceS)
                    .background(SaltTheme.colors.subBackground, RoundedCornerShape(6.dp))
                    .border(1.dp, SaltTheme.colors.subText.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                    .padding(tokens.spaceS)
            ) {
                Text(
                    text = parentNote.note.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = SaltTheme.textStyles.paragraph.copy(fontSize = 12.sp, color = SaltTheme.colors.subText)
                )
            }
        }

        if (recordState.isRecording) {
            RecordingBar(
                elapsedMs = recordState.elapsedMs,
                amplitude = recordState.amplitude,
                onCancel = { recordState.cancel() },
                onFinish = { recordState.finish() }
            )
        } else {
            // 参考图风格：带柔和阴影的白色圆角输入卡片，添加图片后整张卡片向上扩展
            val hasAttachments = memoInputViewModel.uploadAttachments.isNotEmpty()
            val cardShape = RoundedCornerShape(tokens.groupCardCorner + 4.dp)
            val isDarkTheme = LocalAppPalette.current.isDark
            // 外层为阴影留出扩散空间：卡片内缩 14dp，阴影画布比卡片大一圈
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = tokens.sectionGap)
            ) {
                // 明显柔和投影：与卡片同形的深色圆角矩形在更大的画布内高斯模糊（API 31+）
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .blur(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = tokens.rowPaddingH, end = tokens.rowPaddingH, top = tokens.sectionGap, bottom = tokens.rowPaddingH)
                            .clip(cardShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = tokens.rowPaddingH, end = tokens.rowPaddingH, top = tokens.sectionGap, bottom = tokens.rowPaddingH)
                        .shadow(
                            elevation = 12.dp,
                            shape = cardShape,
                            ambientColor = Color.Black.copy(alpha = 0.20f),
                            spotColor = Color.Black.copy(alpha = 0.16f)
                        )
                        .clip(cardShape)
                        .background(SaltTheme.colors.subBackground)
                        .border(
                            width = 0.6.dp,
                            color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                            shape = cardShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                focusRequester.requestFocus()
                                softwareKeyboardController?.show()
                            }
                        )
                ) {
                // 1. 已选缩略图：圆角方形 + 右上角半透明圆形 × 删除角标
                if (hasAttachments) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = tokens.spaceM, end = tokens.spaceM, top = tokens.spaceM, bottom = tokens.spaceXs),
                        horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(memoInputViewModel.uploadAttachments.toList(), key = { it.path }) { resource ->
                            if (resource.type == Attachment.Type.AUDIO) {
                                InputAudio(attachment = resource, isEdit = true, delete = { pat ->
                                    memoInputViewModel.deleteResource(pat)
                                })
                            } else {
                                Box(modifier = Modifier.size(tokens.toolbarHeight)) {
                                    InputImage(attachment = resource, isEdit = true, delete = { pat ->
                                        memoInputViewModel.deleteResource(pat)
                                    })
                                }
                            }
                        }
                    }
                }

                // 2. 输入区：无附件时语音、文字、＋同一行；有附件时独占一行
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = tokens.menuItemMinHeight + 2.dp),
                    // 多行时图标沉底对齐最后一行；底部 padding 与单行居中时一致
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (!hasAttachments) {
                        Box(modifier = Modifier.padding(bottom = tokens.spaceXs)) { TagButton() }
                        Box(modifier = Modifier.padding(bottom = tokens.spaceXs)) { MicButton() }
                    }

                    // 中间输入区（# 标签补全保留）
                    BasicTextField(
                        value = text,
                        onValueChange = { it: TextFieldValue ->
                            text = it
                            val cursor = it.selection.start
                            val textBefore = it.text.substring(0, cursor)
                            val lastHash = textBefore.lastIndexOf('#')
                            if (lastHash != -1) {
                                val fragment = textBefore.substring(lastHash + 1)
                                if (fragment.contains(" ") || fragment.contains("\n")) {
                                    tagMenuExpanded = false
                                    tagSearchQuery = null
                                } else {
                                    tagSearchQuery = fragment
                                    tagMenuExpanded = tagList.any { tag -> tag.tag.contains(fragment, ignoreCase = true) }
                                }
                            } else {
                                tagMenuExpanded = false
                                tagSearchQuery = null
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = if (hasAttachments) tokens.spaceL else 0.dp, vertical = tokens.spaceM)
                            .heightIn(min = 26.dp, max = 140.dp)
                            .focusRequester(focusRequester)
                            .onFocusChanged { isFocused = it.isFocused }
                            .onPreviewKeyEvent {
                                if (it.key == Key.Back) {
                                    if (isFocused || isActive) {
                                        if (it.type == KeyEventType.KeyDown) {
                                            focusManager.clearFocus()
                                            softwareKeyboardController?.hide()
                                            dismiss()
                                        }
                                        true
                                    } else false
                                } else false
                            },
                        textStyle = SaltTheme.textStyles.paragraph.copy(fontSize = 16.sp, color = SaltTheme.colors.text),
                        cursorBrush = SolidColor(SaltTheme.colors.highlight),
                        maxLines = 6,
                        keyboardOptions = keyboardOptions,
                        decorationBox = { innerTextField ->
                            if (text.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.input_voice_hint),
                                    color = SaltTheme.colors.subText,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    )

                    // 无附件时：「＋」与发送按钮同行
                    if (!hasAttachments) {
                        Box(modifier = Modifier.padding(bottom = 2.dp)) { AttachButton() }
                        if (hasContent) {
                            Box(modifier = Modifier.padding(end = tokens.spaceS, bottom = tokens.spaceS - 1.dp)) {
                                SendButton()
                            }
                        }
                    }
                }

                // 3. 有附件时底部独立工具行：左语音波形、右「＋」与黑色圆形发送
                if (hasAttachments) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp, end = tokens.spaceS, top = 2.dp, bottom = tokens.spaceS),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TagButton()
                            MicButton()
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)
                        ) {
                            AttachButton()
                            if (hasContent) {
                                SendButton()
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

/** 附件弹出菜单中的一行：细线图标 + 文字。 */
@Composable
private fun AttachMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceXl, vertical = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(tokens.spaceL + 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SaltTheme.colors.text,
            modifier = Modifier.size(tokens.iconGlyph + 2.dp)
        )
        Text(
            text = label,
            color = SaltTheme.colors.text,
            fontSize = 15.sp
        )
    }
}
