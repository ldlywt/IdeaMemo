package com.ldlywt.note.ui.page.input

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.component.AudioPlayback
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.RecordingBar
import com.ldlywt.note.component.rememberAudioRecorderState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.router.LocalRootNavController
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.dialogEnterTransition
import com.ldlywt.note.ui.motion.dialogExitTransition
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.theme.DocumentTypography
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.handlePickFiles
import com.ldlywt.note.utils.sortedByPreference
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 笔记编辑页（渲染式 Markdown 编辑）。
 *
 * 数据层始终存 Markdown 原文（备份/导出即 .md）；编辑区用 [MarkdownVisualTransformation]
 * 隐藏常见语法符号并样式化，呈现渲染效果，编辑即预览，不显示源码。
 * 格式按钮对选区/当前行插入或包裹 Markdown 符号，保存逻辑不变。
 */
@Composable
fun MemoInputPage(
    memoId: Long,
    memoInputViewModel: MemoInputViewModel = hiltViewModel(),
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = remember { SnackbarHostState() }
    val navController = LocalRootNavController.current
    val memosViewModel = LocalMemosViewModel.current
    // 按 id 直查数据库加载（P1-18）：不再从笔记流首帧快照取，
    // 进程恢复到编辑页时笔记流还没到也不会空白、保存丢弃。
    // initial* 是打开时的快照（守卫保存比对基准），随草稿一起
    // rememberSaveable，进程恢复后仍能判冲突且不覆盖已恢复草稿。
    var loadedNote by remember { mutableStateOf<Note?>(null) }
    var loadFinished by remember { mutableStateOf(false) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var initialContent by rememberSaveable { mutableStateOf("") }
    var initialTitle by rememberSaveable { mutableStateOf("") }
    var initialAttachmentPathsJoined by rememberSaveable { mutableStateOf("") }
    val initialAttachmentPaths = remember(initialAttachmentPathsJoined) {
        if (initialAttachmentPathsJoined.isEmpty()) emptyList()
        else initialAttachmentPathsJoined.split("\u001F")
    }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var title by rememberSaveable { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var conflictResult by remember {
        mutableStateOf<TagNoteRepo.GuardedSaveResult?>(null)
    }
    LaunchedEffect(memoId) {
        val note = runCatching { memosViewModel.queryAnyNoteById(memoId) }
            .getOrNull()
        loadedNote = note
        loadFinished = true
        if (note != null && !initialized) {
            initialContent = note.content
            initialTitle = note.noteTitle ?: ""
            initialAttachmentPathsJoined =
                note.attachments.joinToString("\u001F") { it.path }
            text = TextFieldValue(note.content, TextRange(note.content.length))
            title = note.noteTitle ?: ""
            memoInputViewModel.setAttachments(note.attachments)
            initialized = true
        } else if (note != null &&
            memoInputViewModel.uploadAttachments.isEmpty()
        ) {
            // 进程恢复：草稿文字已恢复但附件列表在 ViewModel 里丢了，
            // 按库中附件补回，避免保存时把附件摘掉
            memoInputViewModel.setAttachments(note.attachments)
        }
    }
    val tagSortMode by SharedPreferencesUtils.tagSortMode.collectAsState(TagSortMode.RECENT)
    val allTags = LocalTags.current
    val tagList = remember(allTags, tagSortMode) {
        allTags.filterNot { it.isCityTag }.sortedByPreference(tagSortMode)
    }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var savedMorph by remember { mutableStateOf(false) }
    val motionHaptics = rememberMotionHaptics()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    val attachments = memoInputViewModel.uploadAttachments.toList()
    val isDirty = text.text != initialContent || title != initialTitle ||
        attachments.map { it.path } != initialAttachmentPaths
    val isNew = initialContent.isEmpty() && initialTitle.isEmpty() &&
        initialAttachmentPaths.isEmpty()

    val recordState = rememberAudioRecorderState(
        onRecorded = { attachment -> memoInputViewModel.uploadAttachments.add(attachment) },
        onError = {
            toast(context.getString(R.string.record_failed))
        },
        onPermissionDenied = {
            toast(context.getString(R.string.record_permission_denied))
        }
    )

    LaunchedEffect(recordState.isRecording) {
        if (recordState.isRecording) {
            focusRequester.freeFocus()
            focusManager.clearFocus()
            softwareKeyboardController?.hide()
        }
    }

    fun requestBack() {
        when {
            recordState.isRecording -> recordState.cancel()
            isDirty -> showDiscardDialog = true
            else -> {
                focusManager.clearFocus()
                focusRequester.freeFocus()
                navController.debouncedPopBackStack()
            }
        }
    }

    BackHandler { requestBack() }

    DisposableEffect(Unit) {
        onDispose { AudioPlayback.stop() }
    }

    fun uploadImage(uri: Uri) = coroutineScope.launch {
        handlePickFiles(setOf(uri)) {
            memoInputViewModel.uploadAttachments.addAll(it)
        }
    }

    val takePhoto =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                photoImageUri?.let { uploadImage(it) }
            }
        }

    fun launchCamera() {
        try {
            val imagesFolder = File(context.cacheDir, "capture_picture")
            if (!imagesFolder.exists()) imagesFolder.mkdirs()
            val file = File.createTempFile("capture_picture_", ".jpg", imagesFolder)
            val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
            photoImageUri = uri
            takePhoto.launch(uri)
        } catch (e: ActivityNotFoundException) {
            toast(e.localizedMessage ?: "Unable to take picture.")
        }
    }

    val pickMultipleMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        coroutineScope.launch {
            handlePickFiles(uris.toSet()) {
                memoInputViewModel.uploadAttachments.addAll(it)
            }
        }
    }

    fun pickImages() =
        pickMultipleMedia.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))

    // 保存（P1-18/19/20）：防连点、守卫保存、失败保留草稿不返回。
    // 编辑期间被同步删/改时弹冲突框，由用户选覆盖或另存为新笔记，
    // 绝不整行覆盖复活、也不静默丢弃输入。
    fun submit(
        forceOverwrite: Boolean = false,
        saveAsNew: Boolean = false,
    ) {
        if (submitting) return
        if (!loadFinished) return
        if (loadedNote == null && !saveAsNew) {
            toast(R.string.edit_note_not_found.str)
            return
        }
        submitting = true
        coroutineScope.launch {
            try {
                AudioPlayback.stop()
                focusRequester.freeFocus()
                focusManager.clearFocus()
                val newAttachments = memoInputViewModel.uploadAttachments.toList()
                val newTitle = title.trim().ifBlank { null }
                if (saveAsNew) {
                    // 另存为新笔记：等落库成功才返回，失败保留草稿
                    val done = kotlinx.coroutines.CompletableDeferred<Boolean>()
                    memosViewModel.insertOrUpdate(
                        Note(
                            noteTitle = newTitle,
                            content = text.text,
                            attachments = newAttachments,
                        ),
                        onInserted = { done.complete(true) },
                        onError = { done.complete(false) },
                    )
                    if (!done.await()) {
                        submitting = false
                        return@launch
                    }
                } else {
                    val result = memosViewModel.updateNoteGuarded(
                        noteId = memoId,
                        newContent = text.text,
                        newTitle = newTitle,
                        newAttachments = newAttachments,
                        expectedContent = initialContent,
                        expectedTitle = initialTitle.ifBlank { null },
                        expectedAttachmentPaths = initialAttachmentPaths,
                        forceOverwrite = forceOverwrite,
                    )
                    if (result != TagNoteRepo.GuardedSaveResult.SAVED) {
                        submitting = false
                        conflictResult = result
                        return@launch
                    }
                    // 保存成功后清理被移除的附件文件（失败/冲突时不删）
                    val removed = initialAttachmentPaths
                        .filterNot { path -> newAttachments.any { it.path == path } }
                        .map { path ->
                            Attachment(path = path, fileName = File(path).name)
                        }
                    if (removed.isNotEmpty()) {
                        memosViewModel.deleteUnreferencedAttachments(removed)
                    }
                }
                memoInputViewModel.clearAttachments()
                // 保存成功顶栏对勾短暂 morph（280ms），不弹 Toast 打扰
                motionHaptics.light()
                savedMorph = true
                delay(Motion.Standard.toLong() + 140L)
                navController.debouncedPopBackStack()
            } catch (e: kotlinx.coroutines.CancellationException) {
                submitting = false
                throw e
            } catch (e: Exception) {
                // 保存失败：提示且留在编辑页，草稿不丢（P1-20）
                submitting = false
                toast(R.string.note_save_failed.str)
            }
        }
    }

    // # 标签联想：光标前最近的 # 片段（与速记输入一致的规则）
    val tagFragment = remember(text) { tagFragmentAtCursor(text) }
    val tagSuggestions = remember(tagFragment, tagList) {
        if (tagFragment == null) emptyList()
        else tagList.filter {
            it.tag.removePrefix("#").contains(tagFragment.second, ignoreCase = true)
        }.take(12)
    }

    // SaltTheme.colors 是 @Composable 属性，必须在 remember 之外读取
    val markdownSubText = SaltTheme.colors.subText
    val markdownTransformation = remember(palette.primary, markdownSubText) {
        MarkdownVisualTransformation(
            primary = palette.primary,
            subText = markdownSubText,
            codeBackground = palette.soft
        )
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = SaltTheme.colors.background,
        topBar = {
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .motionClickable { requestBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = SaltTheme.colors.text,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = stringResource(if (isNew) R.string.edit_new_note else R.string.edit_note),
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.text,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                if (isDirty) R.string.edit_state_unsaved else R.string.edit_state_saved
                            ),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = if (isDirty) palette.primary else SaltTheme.colors.subText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    val canSubmit = loadFinished && !submitting &&
                        (text.text.isNotEmpty() || attachments.isNotEmpty() || title.isNotBlank())
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (canSubmit) palette.strong else SaltTheme.colors.subBackground)
                            .clickable(enabled = canSubmit) { submit() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = savedMorph,
                            transitionSpec = { dialogEnterTransition() togetherWith dialogExitTransition() },
                            label = "saveMorph",
                        ) { saved ->
                            if (saved) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.edit_done),
                                    tint = palette.onStrong,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.edit_done),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canSubmit) palette.onStrong else SaltTheme.colors.subText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = SaltTheme.colors.stroke, thickness = 1.dp)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .motionEnter(kind = MotionEnterKind.Up, durationMs = Motion.Standard)
                    .fillMaxWidth()
                    .background(SaltTheme.colors.background)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = SaltTheme.colors.stroke, thickness = 1.dp)
                if (recordState.isRecording) {
                    RecordingBar(
                        elapsedMs = recordState.elapsedMs,
                        amplitude = recordState.amplitude,
                        onCancel = { recordState.cancel() },
                        onFinish = { recordState.finish() }
                    )
                } else {
                if (tagSuggestions.isNotEmpty() && tagFragment != null) {
                    LazyRow(
                        contentPadding = PaddingValues(vertical = tokens.spaceS),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)
                    ) {
                        itemsIndexed(tagSuggestions, key = { _, it -> it.tag }) { index, tag ->
                            Box(
                                modifier = Modifier
                                    .motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Chip)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SaltTheme.colors.background)
                                    .clickable {
                                        val insert = "${tag.tag} "
                                        text = text.copy(
                                            text.text.replaceRange(
                                                tagFragment.first, text.selection.start, insert
                                            ),
                                            TextRange(tagFragment.first + insert.length)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "#${tag.tag.removePrefix("#")}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SaltTheme.colors.text,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                // 单行工具栏（约 48dp 贴键盘上方）：格式 + 插入全部横滑，字数固定行尾
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            FormatTextButton("H", stringResource(R.string.format_heading), FontWeight.Bold) {
                                text = toggleLinePrefix(text, "## ", Regex("^#{1,6}\\s+"))
                            }
                        }
                        item {
                            FormatTextButton("B", stringResource(R.string.format_bold), FontWeight.Bold) {
                                text = toggleWrap(text, "**")
                            }
                        }
                        item {
                            FormatTextButton(
                                "I", stringResource(R.string.format_italic),
                                FontWeight.Normal, FontStyle.Italic
                            ) { text = toggleWrap(text, "*") }
                        }
                        item {
                            FormatIconButton(
                                Icons.Outlined.FormatListBulleted,
                                stringResource(R.string.format_list)
                            ) { text = toggleLinePrefix(text, "- ", Regex("^[-*+]\\s+")) }
                        }
                        item {
                            FormatIconButton(
                                Icons.Outlined.FormatQuote,
                                stringResource(R.string.format_quote)
                            ) { text = toggleLinePrefix(text, "> ", Regex("^>\\s?")) }
                        }
                        item {
                            FormatIconButton(
                                Icons.Outlined.Code, stringResource(R.string.format_code)
                            ) { text = toggleWrap(text, "`") }
                        }
                        item {
                            FormatIconButton(
                                Icons.Outlined.Link, stringResource(R.string.format_link)
                            ) { text = insertLink(text) }
                        }
                        item {
                            FormatIconButton(
                                Icons.Outlined.HorizontalRule,
                                stringResource(R.string.format_divider)
                            ) { text = insertDivider(text) }
                        }
                        item {
                            Box(
                                Modifier
                                    .padding(horizontal = 6.dp)
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(SaltTheme.colors.stroke)
                            )
                        }
                        item {
                            FormatIconButton(Icons.Outlined.Tag, R.string.tag.str) {
                                text = text.copy(
                                    text.text.replaceRange(text.selection.min, text.selection.max, "#"),
                                    TextRange(text.selection.min + 1)
                                )
                            }
                        }
                        item {
                            FormatIconButton(Icons.Outlined.Image, R.string.add_image.str) { pickImages() }
                        }
                        item {
                            FormatIconButton(Icons.Outlined.PhotoCamera, R.string.take_photo.str) { launchCamera() }
                        }
                        item {
                            FormatIconButton(Icons.Outlined.Mic, R.string.record_audio.str) { recordState.start() }
                        }
                    }
                    Text(
                        text = stringResource(R.string.stats_chars_unit, text.text.length),
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
                }
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxHeight()
                .background(SaltTheme.colors.background)
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 8.dp)
        ) {
            // 元信息行：日期小字 + Markdown 标识
            val metaDate = remember(loadedNote?.createTime) {
                val instant = Instant.ofEpochMilli(loadedNote?.createTime ?: System.currentTimeMillis())
                DateTimeFormatter.ofPattern("yyyy/MM/dd EEE HH:mm", Locale.getDefault())
                    .withZone(ZoneId.systemDefault()).format(instant)
            }
            Row(
                modifier = Modifier.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metaDate,
                    fontSize = DocumentTypography.captionSize,
                    lineHeight = DocumentTypography.captionLineHeight,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(tokens.spaceS))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SaltTheme.colors.subBackground)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Markdown · .md",
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            BasicTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textStyle = SaltTheme.textStyles.paragraph.copy(
                    fontSize = DocumentTypography.titleSize,
                    lineHeight = DocumentTypography.titleLineHeight,
                    letterSpacing = DocumentTypography.headingLetterSpacing,
                    fontWeight = DocumentTypography.headingWeight,
                    color = SaltTheme.colors.text
                ),
                cursorBrush = SolidColor(palette.primary),
                singleLine = true,
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text(
                            text = stringResource(R.string.title_hint),
                            fontSize = DocumentTypography.titleSize,
                            lineHeight = DocumentTypography.titleLineHeight,
                            letterSpacing = DocumentTypography.headingLetterSpacing,
                            fontWeight = DocumentTypography.headingWeight,
                            color = SaltTheme.colors.subText.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                }
            )

            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 6.dp)
                    .focusRequester(focusRequester),
                textStyle = SaltTheme.textStyles.paragraph.copy(
                    fontSize = DocumentTypography.bodySize,
                    lineHeight = DocumentTypography.bodyLineHeight,
                    letterSpacing = DocumentTypography.bodyLetterSpacing,
                    color = SaltTheme.colors.text
                ),
                cursorBrush = SolidColor(palette.primary),
                visualTransformation = markdownTransformation,
                decorationBox = { inner ->
                    if (text.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.edit_body_hint),
                            fontSize = DocumentTypography.bodySize,
                            lineHeight = DocumentTypography.bodyLineHeight,
                            color = SaltTheme.colors.subText.copy(alpha = 0.6f)
                        )
                    }
                    inner()
                }
            )

            if (!recordState.isRecording && attachments.isNotEmpty()) {
                val audios = attachments.filter { it.type == Attachment.Type.AUDIO }
                val images = attachments.filter { it.type != Attachment.Type.AUDIO }
                audios.forEach { resource ->
                    Box(modifier = Modifier.padding(vertical = tokens.spaceXs)) {
                        InputAudio(attachment = resource, isEdit = true, delete = {
                            memoInputViewModel.deleteResource(it)
                        })
                    }
                }
                if (images.isNotEmpty()) {
                    // 图片墙长按拖拽重排：拖起跟手、占位让位（animateItem 弹簧补位）
                    var draggingPath by remember { mutableStateOf<String?>(null) }
                    var dragOffset by remember { mutableStateOf(Offset.Zero) }
                    var cellSize by remember { mutableStateOf(IntSize.Zero) }
                    val dragHaptics = com.ldlywt.note.ui.motion.rememberMotionHaptics()
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .padding(bottom = tokens.spaceS),
                        contentPadding = PaddingValues(horizontal = tokens.spaceL, vertical = tokens.spaceS),
                        horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                        verticalArrangement = Arrangement.spacedBy(tokens.sectionGap)
                    ) {
                        gridItemsIndexed(images, key = { _, it -> it.path }) { index, resource ->
                            val isDragging = draggingPath == resource.path
                            Box(
                                modifier = Modifier
                                    .animateItem(
                                        placementSpec = Motion.cardSpring(),
                                    )
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationX = dragOffset.x
                                            translationY = dragOffset.y
                                            scaleX = 1.05f
                                            scaleY = 1.05f
                                            alpha = 0.92f
                                            shadowElevation = 12f
                                        }
                                    }
                                    .onSizeChanged { if (cellSize == IntSize.Zero) cellSize = it }
                                    .pointerInput(resource.path, images.size) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingPath = resource.path
                                                dragOffset = Offset.Zero
                                                dragHaptics.longPress()
                                            },
                                            onDragEnd = {
                                                draggingPath = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingPath = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffset += dragAmount
                                                if (cellSize.width > 0 && cellSize.height > 0) {
                                                    val currentIndex = images.indexOfFirst {
                                                        it.path == resource.path
                                                    }
                                                    val colShift = kotlin.math.round(
                                                        dragOffset.x / cellSize.width
                                                    ).toInt()
                                                    val rowShift = kotlin.math.round(
                                                        dragOffset.y / cellSize.height
                                                    ).toInt()
                                                    val targetIndex = (currentIndex +
                                                        rowShift * 2 + colShift)
                                                        .coerceIn(0, images.lastIndex)
                                                    if (targetIndex != currentIndex &&
                                                        currentIndex >= 0
                                                    ) {
                                                        memoInputViewModel.moveAttachment(
                                                            resource.path,
                                                            images[targetIndex].path,
                                                        )
                                                        dragOffset = Offset.Zero
                                                    }
                                                }
                                            },
                                        )
                                    }
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        navController.navigate(
                                            Screen.PictureDisplay(
                                                images.map { it.path },
                                                index,
                                                listOf(loadedNote?.createTime ?: System.currentTimeMillis())
                                            )
                                        )
                                    }
                            ) {
                                AsyncImage(
                                    model = resource.path,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(tokens.spaceS)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .clickable { memoInputViewModel.deleteResource(resource.path) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        item {
                            val dashColor = SaltTheme.colors.subText.copy(alpha = 0.5f)
                            Box(
                                modifier = Modifier
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .drawBehind {
                                        drawRoundRect(
                                            color = dashColor,
                                            cornerRadius = CornerRadius(16.dp.toPx()),
                                            style = Stroke(
                                                width = 1.5.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(
                                                    floatArrayOf(10f, 8f), 0f
                                                )
                                            )
                                        )
                                    }
                                    .clickable { pickImages() },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = stringResource(R.string.add_image),
                                        tint = SaltTheme.colors.subText,
                                        modifier = Modifier.size(tokens.iconGlyph + 4.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.add_image),
                                        fontSize = 12.sp,
                                        color = SaltTheme.colors.subText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 编辑期间被同步删/改的冲突确认（P1-18）
    if (conflictResult != null) {
        val deleted = conflictResult == TagNoteRepo.GuardedSaveResult.CONFLICT_DELETED
        AlertDialog(
            onDismissRequest = { conflictResult = null },
            title = { Text(stringResource(R.string.edit_conflict_title)) },
            text = {
                Text(
                    stringResource(
                        if (deleted) R.string.edit_conflict_deleted_message
                        else R.string.edit_conflict_message
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    conflictResult = null
                    submit(saveAsNew = true)
                }) {
                    Text(stringResource(R.string.edit_conflict_save_new))
                }
            },
            dismissButton = {
                Row {
                    if (!deleted) {
                        TextButton(onClick = {
                            conflictResult = null
                            submit(forceOverwrite = true)
                        }) {
                            Text(stringResource(R.string.edit_conflict_overwrite))
                        }
                    }
                    TextButton(onClick = { conflictResult = null }) {
                        Text(stringResource(R.string.edit_keep))
                    }
                }
            },
        )
    }

    // 未保存返回确认：弹窗缩放淡入（统一 320ms 弹簧）
    ConfirmDialog(
        visible = showDiscardDialog,
        title = stringResource(R.string.edit_discard_title),
        content = stringResource(R.string.edit_discard_message),
        confirmText = stringResource(R.string.edit_discard),
        dismissText = stringResource(R.string.edit_keep),
        onDismissRequest = { showDiscardDialog = false },
        onConfirmRequest = {
            showDiscardDialog = false
            focusManager.clearFocus()
            focusRequester.freeFocus()
            navController.debouncedPopBackStack()
        }
    )

    LaunchedEffect(Unit) {
        delay(300)
        if (!recordState.isRecording) {
            focusRequester.requestFocus()
        }
    }
}

@Composable
private fun FormatTextButton(
    label: String,
    description: String,
    fontWeight: FontWeight,
    fontStyle: FontStyle = FontStyle.Normal,
    onClick: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .motionClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            color = SaltTheme.colors.text,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FormatIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = SaltTheme.colors.text,
            modifier = Modifier.size(tokens.iconGlyph)
        )
    }
}

/** 光标前 # 标签片段：返回 (# 位置, 片段)，无则 null。规则与速记输入一致。 */
private fun tagFragmentAtCursor(value: TextFieldValue): Pair<Int, String>? {
    if (!value.selection.collapsed) return null
    val cursor = value.selection.start
    val before = value.text.substring(0, cursor)
    val lastHash = before.lastIndexOf('#')
    if (lastHash == -1) return null
    if (lastHash > 0 && !before[lastHash - 1].isWhitespace()) return null
    val fragment = before.substring(lastHash + 1)
    if (fragment.contains(' ') || fragment.contains('\n') || fragment.contains('#')) return null
    return lastHash to fragment
}

/** 对选区包裹/解包 Markdown 标记（如 **、*、`）。无选区时插入标记对并把光标放中间。 */
private fun toggleWrap(value: TextFieldValue, marker: String): TextFieldValue {
    val s = value.text
    val start = value.selection.min
    val end = value.selection.max
    val m = marker.length
    // 已被包裹：解包
    if (start >= m && end + m <= s.length &&
        s.substring(start - m, start) == marker && s.substring(end, end + m) == marker
    ) {
        val newText = s.removeRange(end, end + m).removeRange(start - m, start)
        return value.copy(newText, TextRange(start - m, end - m))
    }
    // 选区本身带标记：解包
    if (end - start >= 2 * m && s.startsWith(marker, start) && s.startsWith(marker, end - m)) {
        val inner = s.substring(start + m, end - m)
        return value.copy(s.replaceRange(start, end, inner), TextRange(start, start + inner.length))
    }
    val selected = s.substring(start, end)
    val newText = s.replaceRange(start, end, marker + selected + marker)
    return value.copy(newText, TextRange(start + m, end + m))
}

/** 当前行行首前缀开关（标题 ## / 列表 - / 引用 >）。 */
private fun toggleLinePrefix(
    value: TextFieldValue,
    prefix: String,
    existing: Regex
): TextFieldValue {
    val s = value.text
    val lineStart = s.lastIndexOf('\n', (value.selection.min - 1).coerceAtLeast(0))
        .let { if (value.selection.min == 0) 0 else it + 1 }
    val lineEnd = s.indexOf('\n', lineStart).let { if (it == -1) s.length else it }
    val line = s.substring(lineStart, lineEnd)
    val match = existing.find(line)
    return if (match != null && match.range.first == 0) {
        val removed = match.value.length
        value.copy(
            s.removeRange(lineStart, lineStart + removed),
            TextRange(
                (value.selection.min - removed).coerceAtLeast(lineStart),
                (value.selection.max - removed).coerceAtLeast(lineStart)
            )
        )
    } else {
        value.copy(
            s.replaceRange(lineStart, lineStart, prefix),
            TextRange(value.selection.min + prefix.length, value.selection.max + prefix.length)
        )
    }
}

private fun insertLink(value: TextFieldValue): TextFieldValue {
    val s = value.text
    val start = value.selection.min
    val end = value.selection.max
    val selected = s.substring(start, end).ifEmpty { "text" }
    val insert = "[$selected](https://)"
    val urlStart = start + selected.length + 3
    return value.copy(s.replaceRange(start, end, insert), TextRange(urlStart, urlStart + 8))
}

private fun insertDivider(value: TextFieldValue): TextFieldValue {
    val s = value.text
    val pos = value.selection.max
    val before = if (pos == 0 || s[pos - 1] == '\n') "" else "\n"
    val insert = "$before---\n"
    return value.copy(s.replaceRange(pos, pos, insert), TextRange(pos + insert.length))
}

/**
 * 渲染式 Markdown 视觉变换：隐藏常见语法符号并样式化，数据仍是 Markdown 原文。
 * 隐藏：# 标题标记、**加粗**、*斜体*、~~删除线~~、`代码`、[链接](url) 的括号与地址、
 * 任务列表的 [ ]/[x]。替换（等长）：列表标记 -> •、引用 > -> │、任务框 -> ☐/☑。
 * #标签 主题色高亮。OffsetMapping 按可见字符逐个映射，隐藏区光标落到其后首个可见位置。
 */
private class MarkdownVisualTransformation(
    private val primary: Color,
    private val subText: Color,
    private val codeBackground: Color
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val s = text.text
        val hidden = BooleanArray(s.length)
        val replacements = HashMap<Int, Char>()
        val styles = mutableListOf<Triple<Int, Int, SpanStyle>>()
        val paragraphStyles = mutableListOf<Triple<Int, Int, ParagraphStyle>>()

        fun hide(from: Int, to: Int) {
            for (i in from until to.coerceAtMost(s.length)) hidden[i] = true
        }

        // 逐行处理块级语法
        var lineStart = 0
        while (lineStart <= s.length) {
            val lineEnd = s.indexOf('\n', lineStart).let { if (it == -1) s.length else it }
            val line = s.substring(lineStart, lineEnd)
            val heading = Regex("^(#{1,6})[ \\t]+").find(line)
            val quote = Regex("^>[ \\t]?").find(line)
            val task = Regex("^(\\s*)[-*+][ \\t]+\\[([ xX])\\][ \\t]+").find(line)
            val list = Regex("^(\\s*)[-*+][ \\t]+").find(line)
            val rule = Regex("^\\s*(-{3,}|\\*{3,}|_{3,})\\s*$").find(line)
            when {
                heading != null -> {
                    hide(lineStart, lineStart + heading.value.length)
                    val level = heading.groupValues[1].length
                    styles += Triple(
                        lineStart + heading.value.length, lineEnd,
                        SpanStyle(
                            fontSize = DocumentTypography.headingSize(level),
                            fontWeight = DocumentTypography.headingWeight,
                            letterSpacing = DocumentTypography.headingLetterSpacing,
                        )
                    )
                    paragraphStyles += Triple(
                        lineStart, lineEnd,
                        ParagraphStyle(lineHeight = DocumentTypography.headingLineHeight(level)),
                    )
                }
                rule != null -> styles += Triple(
                    lineStart, lineEnd, SpanStyle(color = subText.copy(alpha = 0.6f))
                )
                task != null -> {
                    val markerPos = lineStart + task.groupValues[1].length
                    replacements[markerPos] =
                        if (task.groupValues[2].equals("x", ignoreCase = true)) '☑' else '☐'
                    hide(markerPos + 1, lineStart + task.value.length - 1)
                    if (task.groupValues[2].equals("x", ignoreCase = true)) {
                        styles += Triple(
                            lineStart + task.value.length, lineEnd,
                            SpanStyle(
                                color = subText,
                                textDecoration = TextDecoration.LineThrough
                            )
                        )
                    }
                }
                quote != null -> {
                    replacements[lineStart] = '│'
                    styles += Triple(
                        lineStart, lineEnd,
                        SpanStyle(color = subText, fontStyle = FontStyle.Italic)
                    )
                }
                list != null -> {
                    val markerPos = lineStart + list.groupValues[1].length
                    replacements[markerPos] = '•'
                }
            }
            if (lineEnd == s.length) break
            lineStart = lineEnd + 1
        }

        // 行内语法扫描
        var i = 0
        while (i < s.length) {
            if (hidden[i] || s[i] == '\n') {
                i++
                continue
            }
            val rest = s.substring(i)
            val lineEnd = s.indexOf('\n', i).let { if (it == -1) s.length else it }
            fun closing(marker: String, from: Int): Int {
                val idx = s.indexOf(marker, from)
                return if (idx == -1 || idx >= lineEnd) -1 else idx
            }
            when {
                rest.startsWith("**") || rest.startsWith("__") -> {
                    val marker = rest.substring(0, 2)
                    val close = closing(marker, i + 2)
                    if (close > i + 2) {
                        hide(i, i + 2); hide(close, close + 2)
                        styles += Triple(i + 2, close, SpanStyle(fontWeight = FontWeight.Bold))
                        i = close + 2
                    } else i++
                }
                rest.startsWith("~~") -> {
                    val close = closing("~~", i + 2)
                    if (close > i + 2) {
                        hide(i, i + 2); hide(close, close + 2)
                        styles += Triple(
                            i + 2, close,
                            SpanStyle(textDecoration = TextDecoration.LineThrough)
                        )
                        i = close + 2
                    } else i++
                }
                s[i] == '`' -> {
                    val close = closing("`", i + 1)
                    if (close > i + 1) {
                        hide(i, i + 1); hide(close, close + 1)
                        styles += Triple(
                            i + 1, close,
                            SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
                        )
                        i = close + 1
                    } else i++
                }
                s[i] == '*' || (s[i] == '_' && (i == 0 || !s[i - 1].isLetterOrDigit())) -> {
                    val close = closing(s[i].toString(), i + 1)
                    if (close > i + 1) {
                        hide(i, i + 1); hide(close, close + 1)
                        styles += Triple(i + 1, close, SpanStyle(fontStyle = FontStyle.Italic))
                        i = close + 1
                    } else i++
                }
                s[i] == '[' -> {
                    val closeBracket = closing("](", i + 1)
                    val closeParen = if (closeBracket == -1) -1 else closing(")", closeBracket + 2)
                    if (closeBracket > i + 1 && closeParen > closeBracket + 2) {
                        hide(i, i + 1)
                        hide(closeBracket, closeParen + 1)
                        styles += Triple(
                            i + 1, closeBracket,
                            SpanStyle(
                                color = primary,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                        i = closeParen + 1
                    } else i++
                }
                s[i] == '#' && (i == 0 || s[i - 1].isWhitespace()) &&
                    i + 1 < s.length && !s[i + 1].isWhitespace() && s[i + 1] != '#' -> {
                    var end = i + 1
                    while (end < s.length && !s[end].isWhitespace() && s[end] != '#') end++
                    styles += Triple(
                        i, end,
                        SpanStyle(color = primary, fontWeight = FontWeight.Medium)
                    )
                    i = end
                }
                else -> i++
            }
        }

        // 构建输出与双向偏移映射
        val origToTrans = IntArray(s.length + 1)
        val out = StringBuilder()
        val transToOrigList = mutableListOf<Int>()
        for (idx in s.indices) {
            origToTrans[idx] = out.length
            if (!hidden[idx]) {
                transToOrigList += idx
                out.append(replacements[idx] ?: s[idx])
            }
        }
        origToTrans[s.length] = out.length
        transToOrigList += s.length

        val annotated = buildAnnotatedString {
            append(out.toString())
            styles.forEach { (from, to, style) ->
                val tFrom = origToTrans[from.coerceIn(0, s.length)]
                val tTo = origToTrans[to.coerceIn(0, s.length)]
                if (tFrom < tTo) addStyle(style, tFrom, tTo)
            }
            // 标题行高（飞书约 1.4 倍）：段落样式覆盖变换后的整行
            paragraphStyles.forEach { (from, to, style) ->
                val tFrom = origToTrans[from.coerceIn(0, s.length)]
                val tTo = origToTrans[to.coerceIn(0, s.length)]
                if (tFrom < tTo) addStyle(style, tFrom, tTo)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, s.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrigList[offset.coerceIn(0, out.length)]
        }
        return TransformedText(annotated, mapping)
    }
}
