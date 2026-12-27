package com.ldlywt.note.ui.page.desktop

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.AppPopupMenu
import com.ldlywt.note.component.AppPopupMenuItem
import com.ldlywt.note.component.AudioPlayerCard
import com.ldlywt.note.component.LocalDesktopNoteInteractions
import com.ldlywt.note.component.MarkdownText
import com.ldlywt.note.component.MarkdownVisualTransformation
import com.ldlywt.note.platform.DesktopShortcut
import com.ldlywt.note.platform.DesktopShortcutBus
import com.ldlywt.note.platform.exportMarkdownToTarget
import com.ldlywt.note.platform.rememberExportTarget
import com.ldlywt.note.platform.rememberImagePicker
import com.ldlywt.note.platform.rememberSaveFilePicker
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.copy
import com.ldlywt.note.utils.handlePickedFiles
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * 桌面右栏 v2（改造阶段 3）：文档式编辑，替代阶段 1 复用的手机编辑页 embedded。
 *
 * 位置：shared 的 jvmMain——只参与桌面 target 编译，Android 完全看不到本文件，
 * 手机端编辑页（MemoInputPage）路径不变。数据全部真实：笔记来自
 * LocalMemosState，保存经 NoteViewModel.insertOrUpdate 落库，底层始终存
 * Markdown 原文（.md）；标签事实来源仍是正文 #标签 token（TopicUtils 解析
 * 建关联），元信息行的增删标签即增删正文 token。
 *
 * 结构：工具行（预览/编辑切换 + AI 打标/收藏/分享/更多[导出/复制/删除] +
 * 保存状态 + 关闭）→ 文档流滚动区（封面图 → 大标题 → 元信息行[时间/字数/
 * 阅读时长/待办进度] → #标签行[可增删、点击中栏过滤] → 章节目录 →
 * 正文 → 其余附件）。
 *
 * 编辑模式为渲染式 Markdown（MarkdownVisualTransformation 隐藏语法符号、
 * 不露源码，与手机端同一套规则）+ 格式工具行；预览模式按块渲染
 * （章节标题分级排版、待办行可点勾选并回写正文、其余走 MarkdownText）。
 *
 * 保存语义：打字编辑不自动保存，Ctrl+S / 保存按钮落库且不关闭右栏；
 * 待办勾选、标签增删是离散动作，无其他未保存修改时立即落库，有则并入
 * 下一次保存。dirty 上提 DesktopShell 做切换/Esc 放弃确认（与阶段 2 一致），
 * 关闭按钮 dirty 时弹放弃确认。笔记无置顶字段（只有标签置顶），工具行
 * 只接现有功能入口，不做假置顶。
 */
private enum class DocMode { PREVIEW, EDIT }

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun DesktopDocumentPane(
    noteId: Long,
    navController: NavHostController,
    onClose: () -> Unit,
    onDeleteRequest: () -> Unit,
    onDirtyChange: (Boolean) -> Unit,
) {
    val viewModel = LocalMemosViewModel.current
    val noteState = LocalMemosState.current
    val interactions = LocalDesktopNoteInteractions.current
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()

    // 打开时的笔记快照作为编辑基线；Shell 以 key(noteId) 挂载本组件，
    // 切换笔记即重建，基线不会串到另一条笔记。
    val initialBean = remember { noteState.notes.firstOrNull { it.note.noteId == noteId } }
    if (initialBean == null) {
        // 笔记已被删除/尚未刷入列表：显示占位，Shell 选中态变化后自动重建
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(Res.string.desktop_select_note_hint),
                fontSize = 14.sp,
                color = AppTheme.colors.subText,
            )
        }
        return
    }
    val latestBean = noteState.notes.firstOrNull { it.note.noteId == noteId } ?: initialBean

    var savedContent by remember { mutableStateOf(initialBean.note.content) }
    var savedTitle by remember { mutableStateOf(initialBean.note.noteTitle ?: "") }
    var savedAttachments by remember { mutableStateOf(initialBean.note.attachments) }
    var text by remember {
        mutableStateOf(
            TextFieldValue(
                initialBean.note.content,
                TextRange(initialBean.note.content.length)
            )
        )
    }
    var title by remember { mutableStateOf(initialBean.note.noteTitle ?: "") }
    var attachments by remember { mutableStateOf(initialBean.note.attachments) }
    var collected by remember { mutableStateOf(initialBean.note.isCollected) }
    // 空笔记（新建）直接进编辑并聚焦；已有内容默认预览阅读
    val isBlankNote = initialBean.note.content.isBlank() &&
        initialBean.note.noteTitle.isNullOrBlank() && initialBean.note.attachments.isEmpty()
    var mode by remember { mutableStateOf(if (isBlankNote) DocMode.EDIT else DocMode.PREVIEW) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var addingTag by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    val isDirty = text.text != savedContent || title != savedTitle ||
        attachments.map { it.path } != savedAttachments.map { it.path }
    val canSave = text.text.isNotEmpty() || title.isNotBlank() || attachments.isNotEmpty()

    // dirty 上提（Shell 切换守卫）；离开组合时清零，避免误判残留 dirty
    LaunchedEffect(isDirty) { onDirtyChange(isDirty) }
    DisposableEffect(Unit) { onDispose { onDirtyChange(false) } }

    /** 当前文档对应的 Note（以最新库中版本为底，保留收藏/时间等字段）。 */
    fun currentNote(content: String = text.text): Note = latestBean.note.copy(
        content = content,
        noteTitle = title.trim().ifBlank { null },
        isCollected = collected,
        attachments = attachments,
    )

    /** 落库并更新基线；保存后不关闭右栏（文档式编辑与手机端「完成」不同）。 */
    fun save(content: String = text.text, silent: Boolean = false) {
        if (!canSave && content.isEmpty()) return
        val removed = savedAttachments.filter { old ->
            attachments.none { it.path == old.path }
        }
        viewModel.insertOrUpdate(
            currentNote(content).copy(updateTime = System.currentTimeMillis()),
            removed,
        )
        savedContent = content
        savedTitle = title
        savedAttachments = attachments
        if (!silent) toast(Res.string.desktop_saved.str)
    }

    // Ctrl+S 保存（窗口层捕获经 DesktopShortcutBus；collector 只启动一次，
    // save/isDirty 经 rememberUpdatedState 取最新闭包）
    val latestSave by rememberUpdatedState { if (isDirty) save() }
    LaunchedEffect(Unit) {
        DesktopShortcutBus.events.collect { shortcut ->
            if (shortcut == DesktopShortcut.SAVE) latestSave()
        }
    }

    /**
     * 离散动作改写正文（待办勾选 / 标签增删）：无其他未保存修改时立即落库，
     * 有则只改本地文本、并入下一次 Ctrl+S，避免悄悄保存用户打字中的草稿。
     */
    fun mutateContent(newContent: String) {
        val wasClean = !isDirty
        val cursor = text.selection.start.coerceIn(0, newContent.length)
        text = TextFieldValue(newContent, TextRange(cursor))
        if (wasClean) save(content = newContent, silent = true)
    }

    fun requestClose() {
        if (isDirty) showDiscardDialog = true else onClose()
    }

    fun toggleCollect() {
        collected = !collected
        // dirty 时只记本地状态、随下一次保存落库，避免收藏写覆盖未保存草稿
        if (!isDirty) {
            viewModel.insertOrUpdate(currentNote().copy(isCollected = collected))
        }
        toast(
            if (collected) Res.string.note_collect.str else Res.string.note_uncollect.str
        )
    }

    fun runAiTag() {
        if (aiBusy) return
        when {
            text.text.isBlank() -> toast(Res.string.desktop_ai_empty.str)
            TopicUtils.pattern.containsMatchIn(text.text) ->
                toast(Res.string.ai_tag_item_skip.str)
            isDirty -> toast(Res.string.desktop_save_first.str)
            else -> scope.launch {
                val key = SharedPreferencesUtils.deepSeekApiKey.first()
                if (key.isNullOrBlank()) {
                    toast(Res.string.ai_key_missing_hint.str)
                    return@launch
                }
                aiBusy = true
                val result = runCatching { viewModel.generateAiTag(currentNote()) }
                aiBusy = false
                result.onSuccess { tag ->
                    if (tag != null) {
                        // generateAiTag 已把 #标签 写回库中正文，本地同步镜像
                        val tagged = "#$tag ${text.text}"
                        text = TextFieldValue(tagged, TextRange(tagged.length))
                        savedContent = tagged
                        toast(Res.string.ai_tag_item_done.str(tag))
                    } else {
                        toast(Res.string.ai_tag_item_skip.str)
                    }
                }.onFailure { t ->
                    toast(Res.string.ai_tag_item_failed.str(t.message ?: ""))
                }
            }
        }
    }

    val pickImages = rememberImagePicker(maxItems = 3) { picked ->
        scope.launch {
            handlePickedFiles(picked) { added -> attachments = attachments + added }
        }
    }

    // 导出 .md：用当前文档内容（含未保存修改）组装 bean，回调取最新值
    val latestExportBean by rememberUpdatedState(
        NoteShowBean(note = currentNote(), tagList = latestBean.tagList)
    )
    val exportLauncher = rememberSaveFilePicker(
        suggestedName = exportFileName(title, text.text),
        mimeType = "text/markdown",
    ) { target ->
        rememberExportTarget(target)
        scope.launch {
            exportMarkdownToTarget(list = listOf(latestExportBean), target = target)
            toast(Res.string.excute_success.str)
        }
    }

    val bodyFocusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var bodyLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // 文档流滚动区里打字时光标跟随：按光标矩形把当前行滚进视口
    // （渲染式变换下偏移为近似值，足够定位到当前行附近）
    LaunchedEffect(text, mode) {
        if (mode != DocMode.EDIT) return@LaunchedEffect
        val layout = bodyLayout ?: return@LaunchedEffect
        val offset = text.selection.start
            .coerceIn(0, layout.layoutInput.text.length)
        runCatching {
            bringIntoViewRequester.bringIntoView(layout.getCursorRect(offset))
        }
    }
    LaunchedEffect(mode) {
        if (mode == DocMode.EDIT) {
            runCatching { bodyFocusRequester.requestFocus() }
        }
    }

    val markdownSubText = AppTheme.colors.subText
    val markdownTransformation = remember(palette.primary, markdownSubText) {
        MarkdownVisualTransformation(
            primary = palette.primary,
            subText = markdownSubText,
            codeBackground = palette.soft,
        )
    }

    val images = attachments.filter { it.type == Attachment.Type.IMAGE && it.path.isNotBlank() }
    val audios = attachments.filter { it.type == Attachment.Type.AUDIO && it.path.isNotBlank() }
    val files = attachments.filter {
        it.type != Attachment.Type.IMAGE && it.type != Attachment.Type.AUDIO
    }
    val cityTagNames = remember(latestBean.tagList) {
        latestBean.tagList.filter { it.isCityTag }
            .map { it.tag.removePrefix("#") }.toSet()
    }
    val docTags = remember(text.text, cityTagNames) {
        TopicUtils.pattern.findAll(text.text)
            .map { it.value.removePrefix("#") }
            .filter { it !in cityTagNames }
            .distinct()
            .toList()
    }
    val blocks = remember(text.text) { parseDocBlocks(text.text) }
    val headings = blocks.filterIsInstance<DocBlock.Heading>()
    val todos = blocks.filterIsInstance<DocBlock.Todo>()

    val scrollState = rememberScrollState()
    var columnRootY by remember { mutableStateOf(0f) }
    val headingOffsets = remember { mutableStateMapOf<Int, Int>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
    ) {
        // ---- 工具行 ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DocModeSwitch(mode = mode, onModeChange = { mode = it })
            Spacer(modifier = Modifier.width(6.dp))
            if (aiBusy) {
                Box(
                    modifier = Modifier.size(30.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = palette.primary,
                        strokeWidth = 2.dp,
                    )
                }
            } else {
                DocToolButton(
                    icon = Icons.Outlined.AutoAwesome,
                    label = stringResource(Res.string.ai_tag_item),
                    onClick = { runAiTag() },
                )
            }
            DocToolButton(
                icon = if (collected) Icons.Filled.Star else Icons.Outlined.StarBorder,
                label = stringResource(
                    if (collected) Res.string.note_uncollect else Res.string.note_collect
                ),
                tint = if (collected) palette.primary else AppTheme.colors.text,
                onClick = { toggleCollect() },
            )
            DocToolButton(
                icon = Icons.Outlined.Share,
                label = stringResource(Res.string.share),
                onClick = {
                    // 分享页读库中版本：有未保存修改先落库再打开
                    if (isDirty) save(silent = true)
                    navController.navigate(Screen.Share(noteId))
                },
            )
            Box {
                DocToolButton(
                    icon = Icons.Outlined.MoreVert,
                    label = stringResource(Res.string.more),
                    onClick = { moreMenuExpanded = true },
                )
                AppPopupMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { moreMenuExpanded = false },
                    modifier = Modifier.width(190.dp),
                ) {
                    AppPopupMenuItem(
                        onClick = {
                            moreMenuExpanded = false
                            exportLauncher()
                        },
                        text = stringResource(Res.string.export),
                        iconPainter = rememberVectorPainter(Icons.Outlined.FileDownload),
                    )
                    AppPopupMenuItem(
                        onClick = {
                            moreMenuExpanded = false
                            copy(currentNote())
                        },
                        text = stringResource(Res.string.copy),
                        iconPainter = rememberVectorPainter(Icons.Outlined.ContentCopy),
                    )
                    AppPopupMenuItem(
                        onClick = {
                            moreMenuExpanded = false
                            onDeleteRequest()
                        },
                        text = stringResource(Res.string.delete),
                        iconPainter = rememberVectorPainter(Icons.Outlined.DeleteOutline),
                        iconColor = Color(0xFFD34242),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            // 保存状态胶囊：dirty 可点保存，干净显示已保存
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isDirty) palette.primary
                        else AppTheme.colors.subText.copy(alpha = 0.10f)
                    )
                    .clickable(enabled = isDirty && canSave) { save() }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isDirty) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = AppTheme.colors.subText,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = stringResource(
                        if (isDirty) Res.string.desktop_save else Res.string.desktop_saved
                    ),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDirty) Color.White else AppTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            DocToolButton(
                icon = Icons.Outlined.Close,
                label = stringResource(Res.string.clear),
                onClick = { requestClose() },
            )
        }
        HorizontalDivider(color = AppTheme.colors.stroke)

        // ---- 文档流 ----
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .onGloballyPositioned { columnRootY = it.positionInRoot().y }
                .padding(horizontal = 28.dp, vertical = 20.dp),
        ) {
            // 封面图：首张图片附件大图展示，编辑模式可移除（其余图在文末）
            if (images.isNotEmpty()) {
                Box {
                    AsyncImage(
                        model = File(images.first().path),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .heightIn(max = 300.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    if (mode == DocMode.EDIT) {
                        AttachmentRemoveButton(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            onClick = {
                                attachments = attachments.filterNot {
                                    it.path == images.first().path
                                }
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            // 大标题
            if (mode == DocMode.EDIT) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it.replace("\n", "") },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = AppTheme.textStyles.paragraph.copy(
                        fontSize = 27.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colors.text,
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (title.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.title_hint),
                                fontSize = 27.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTheme.colors.subText.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    },
                )
            } else if (title.isNotBlank()) {
                Text(
                    text = title,
                    fontSize = 27.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.colors.text,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 元信息行：创建时间 / 更新时间 / 字数 / 阅读时长 / 待办进度 / .md 标识
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                MetaText(formatDocTime(initialBean.note.createTime))
                if (latestBean.note.updateTime != initialBean.note.createTime) {
                    MetaText(
                        stringResource(
                            Res.string.updated_at,
                            formatDocTime(latestBean.note.updateTime)
                        )
                    )
                }
                MetaText(stringResource(Res.string.stats_chars_unit, text.text.length))
                if (text.text.isNotBlank()) {
                    MetaText(
                        stringResource(
                            Res.string.desktop_reading_minutes,
                            (text.text.length / 400).coerceAtLeast(1)
                        )
                    )
                }
                if (todos.isNotEmpty()) {
                    MetaText(
                        stringResource(
                            Res.string.desktop_todo_progress,
                            todos.count { it.checked },
                            todos.size
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.soft)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Markdown · .md",
                        fontSize = 11.sp,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (isDirty) {
                    Text(
                        text = stringResource(Res.string.desktop_unsaved),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // #标签行：点击中栏过滤、× 移除正文 token、+ 添加（写回正文开头）
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                docTags.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.soft)
                            .clickable { interactions?.filterTag = "#$tag" }
                            .padding(start = 11.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "#$tag",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable {
                                    mutateContent(removeTagToken(text.text, tag))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(Res.string.delete),
                                tint = palette.primary.copy(alpha = 0.75f),
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
                if (!addingTag) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(50))
                            .clickable { addingTag = true }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(Res.string.desktop_add_tag),
                            tint = AppTheme.colors.subText,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(Res.string.desktop_add_tag),
                            fontSize = 13.sp,
                            color = AppTheme.colors.subText,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            if (addingTag) {
                Spacer(modifier = Modifier.height(8.dp))
                AddTagRow(
                    input = tagInput,
                    onInputChange = { tagInput = it.replace("#", "").replace("\n", "") },
                    existingTags = docTags,
                    onConfirm = { name ->
                        val normalized = name.trim().removePrefix("#").trim('/')
                        when {
                            normalized.isBlank() -> Unit
                            !TAG_NAME_REGEX.matches(normalized) ->
                                toast(Res.string.desktop_tag_invalid.str)
                            normalized in docTags -> {
                                addingTag = false
                                tagInput = ""
                            }
                            else -> {
                                val body = text.text
                                mutateContent(
                                    if (body.isBlank()) "#$normalized"
                                    else "#$normalized $body"
                                )
                                addingTag = false
                                tagInput = ""
                            }
                        }
                    },
                    onCancel = {
                        addingTag = false
                        tagInput = ""
                    },
                )
            }

            // 章节目录：两个以上标题时显示，点击滚动定位
            if (headings.size >= 2) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(Res.string.desktop_outline),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    headings.forEach { heading ->
                        Text(
                            text = heading.text,
                            fontSize = 12.sp,
                            color = AppTheme.colors.subText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AppTheme.colors.subText.copy(alpha = 0.08f))
                                .clickable {
                                    val target = headingOffsets[heading.lineIndex]
                                    if (target != null) {
                                        scope.launch {
                                            scrollState.animateScrollTo(
                                                (target - 16).coerceAtLeast(0)
                                            )
                                        }
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = AppTheme.colors.stroke)
            Spacer(modifier = Modifier.height(16.dp))

            // ---- 正文 ----
            if (mode == DocMode.EDIT) {
                DocFormatBar(
                    onHeading = {
                        text = toggleLinePrefix(text, "## ", Regex("^#{1,6}\\s+"))
                    },
                    onBold = { text = toggleWrap(text, "**") },
                    onItalic = { text = toggleWrap(text, "*") },
                    onList = { text = toggleLinePrefix(text, "- ", Regex("^[-*+]\\s+")) },
                    onTodo = {
                        text = toggleLinePrefix(
                            text, "- [ ] ", Regex("^[-*+]\\s+\\[[ xX]\\]\\s+")
                        )
                    },
                    onQuote = { text = toggleLinePrefix(text, "> ", Regex("^>\\s?")) },
                    onCode = { text = toggleWrap(text, "`") },
                    onLink = { text = insertLink(text) },
                    onDivider = { text = insertDivider(text) },
                    onTag = {
                        text = text.copy(
                            text.text.replaceRange(
                                text.selection.min, text.selection.max, "#"
                            ),
                            TextRange(text.selection.min + 1)
                        )
                    },
                    onImage = { pickImages() },
                )
                // 正文 #片段联想（与手机编辑页一致）
                val fragment = remember(text) { tagFragmentAtCursor(text) }
                val allTags = LocalTags.current
                val suggestions = remember(fragment, allTags) {
                    if (fragment == null) {
                        emptyList()
                    } else {
                        allTags.filter { it.tag.isNotBlank() && !it.isCityTag }
                            .filter {
                                it.tag.removePrefix("#")
                                    .contains(fragment.second, ignoreCase = true)
                            }
                            .take(8)
                    }
                }
                if (fragment != null && suggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        suggestions.forEach { tag ->
                            Text(
                                text = "#${tag.tag.removePrefix("#")}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.soft)
                                    .clickable {
                                        val insert = "${tag.tag} "
                                        text = text.copy(
                                            text.text.replaceRange(
                                                fragment.first, text.selection.start, insert
                                            ),
                                            TextRange(fragment.first + insert.length)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                BasicTextField(
                    value = text,
                    // 输入法偶发送来的 selection 可能超出新文本长度，先夹紧再入状态，
                    // 避免 Desktop 文本输入服务 getBoundingBox(offset) 越界崩溃
                    onValueChange = { incoming ->
                        val safe = TextRange(
                            incoming.selection.start.coerceIn(0, incoming.text.length),
                            incoming.selection.end.coerceIn(0, incoming.text.length),
                        )
                        text = if (incoming.selection == safe) incoming else incoming.copy(selection = safe)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 320.dp)
                        .bringIntoViewRequester(bringIntoViewRequester)
                        .focusRequester(bodyFocusRequester),
                    onTextLayout = { bodyLayout = it },
                    textStyle = AppTheme.textStyles.paragraph.copy(
                        fontSize = 16.sp,
                        lineHeight = 27.sp,
                        color = AppTheme.colors.text,
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    visualTransformation = markdownTransformation,
                    decorationBox = { inner ->
                        if (text.text.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.edit_body_hint),
                                fontSize = 16.sp,
                                lineHeight = 27.sp,
                                color = AppTheme.colors.subText.copy(alpha = 0.55f),
                            )
                        }
                        inner()
                    },
                )
            } else {
                if (text.text.isBlank()) {
                    Text(
                        text = stringResource(Res.string.edit_body_hint),
                        fontSize = 15.5.sp,
                        lineHeight = 26.sp,
                        color = AppTheme.colors.subText.copy(alpha = 0.7f),
                    )
                }
                blocks.forEach { block ->
                    when (block) {
                        is DocBlock.Heading -> {
                            DocHeading(
                                heading = block,
                                modifier = Modifier.onGloballyPositioned {
                                    headingOffsets[block.lineIndex] =
                                        (it.positionInRoot().y - columnRootY +
                                            scrollState.value).roundToInt()
                                },
                            )
                        }
                        is DocBlock.Todo -> {
                            DocTodoRow(
                                todo = block,
                                onToggle = {
                                    mutateContent(
                                        toggleTodoLine(text.text, block.lineIndex)
                                    )
                                },
                                onTagClick = { tag -> interactions?.filterTag = tag },
                            )
                        }
                        is DocBlock.Markdown -> {
                            MarkdownText(
                                markdown = block.text,
                                isTextSelectable = true,
                                style = AppTheme.textStyles.paragraph.copy(
                                    fontSize = 15.5.sp,
                                    lineHeight = 26.sp,
                                    color = AppTheme.colors.text,
                                ),
                                onTagClick = { tag -> interactions?.filterTag = tag },
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }

            // ---- 其余附件：图片网格 / 语音 / 文件 ----
            if (images.size > 1 || audios.isNotEmpty() || files.isNotEmpty() ||
                (mode == DocMode.EDIT && images.isEmpty())
            ) {
                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = AppTheme.colors.stroke)
                Spacer(modifier = Modifier.height(14.dp))
            }
            if (audios.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    audios.forEach { attachment ->
                        AudioPlayerCard(
                            attachment = attachment,
                            modifier = Modifier.fillMaxWidth(),
                            trailing = if (mode == DocMode.EDIT) {
                                {
                                    AttachmentRemoveButton(
                                        onClick = {
                                            attachments = attachments.filterNot {
                                                it.path == attachment.path
                                            }
                                        },
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            val gridImages = if (images.isNotEmpty()) images.drop(1) else emptyList()
            if (gridImages.isNotEmpty() || (mode == DocMode.EDIT && images.isEmpty())) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cellWidth = (maxWidth - 10.dp) / 2
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        gridImages.forEach { image ->
                            Box(
                                modifier = Modifier
                                    .width(cellWidth)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                AsyncImage(
                                    model = File(image.path),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                                if (mode == DocMode.EDIT) {
                                    AttachmentRemoveButton(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp),
                                        onClick = {
                                            attachments = attachments.filterNot {
                                                it.path == image.path
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        if (mode == DocMode.EDIT) {
                            Box(
                                modifier = Modifier
                                    .width(cellWidth)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        0.5.dp, AppTheme.colors.stroke,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { pickImages() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = stringResource(
                                            Res.string.add_image
                                        ),
                                        tint = AppTheme.colors.subText,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(Res.string.add_image),
                                        fontSize = 12.sp,
                                        color = AppTheme.colors.subText,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (files.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    files.forEach { file ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppTheme.colors.subBackground)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AttachFile,
                                contentDescription = null,
                                tint = AppTheme.colors.subText,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = file.fileName.ifBlank {
                                    file.description.ifBlank { File(file.path).name }
                                },
                                fontSize = 13.sp,
                                color = AppTheme.colors.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (mode == DocMode.EDIT) {
                                AttachmentRemoveButton(
                                    onClick = {
                                        attachments = attachments.filterNot {
                                            it.path == file.path
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 24.dp),
                color = AppTheme.colors.stroke,
            )
            DesktopFollowupsSection(noteId = noteId)
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(Res.string.edit_discard_title)) },
            text = { Text(stringResource(Res.string.edit_discard_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onClose()
                }) { Text(stringResource(Res.string.edit_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(Res.string.edit_keep))
                }
            },
        )
    }
}

/** 预览 / 编辑分段切换。 */
@Composable
private fun DocModeSwitch(mode: DocMode, onModeChange: (DocMode) -> Unit) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AppTheme.colors.subText.copy(alpha = 0.10f))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            DocMode.PREVIEW to (Icons.Outlined.Visibility to Res.string.preview),
            DocMode.EDIT to (Icons.Outlined.EditNote to Res.string.edit),
        ).forEach { (target, iconLabel) ->
            val selected = mode == target
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) palette.primary else Color.Transparent)
                    .clickable { onModeChange(target) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = iconLabel.first,
                    contentDescription = null,
                    tint = if (selected) Color.White else AppTheme.colors.subText,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(iconLabel.second),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) Color.White else AppTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun DocToolButton(
    icon: ImageVector,
    label: String,
    tint: Color = AppTheme.colors.text,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun MetaText(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = AppTheme.colors.subText,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun AttachmentRemoveButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(Res.string.delete),
            tint = Color.White,
            modifier = Modifier.size(14.dp),
        )
    }
}

/** 添加标签行：输入框（回车确认）+ 已有标签补全点选。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTagRow(
    input: String,
    onInputChange: (String) -> Unit,
    existingTags: List<String>,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val allTags = LocalTags.current
    val suggestions = remember(input, allTags, existingTags) {
        allTags.filter { it.tag.isNotBlank() && !it.isCityTag }
            .map { it.tag.removePrefix("#") }
            .filter { it !in existingTags }
            .filter { input.isBlank() || it.contains(input, ignoreCase = true) }
            .distinct()
            .take(8)
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.soft)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "#",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false,
                )
                BasicTextField(
                    value = input,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .width(140.dp)
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.Enter || event.key == Key.NumPadEnter)
                            ) {
                                onConfirm(input)
                                true
                            } else {
                                false
                            }
                        },
                    textStyle = AppTheme.textStyles.paragraph.copy(
                        fontSize = 13.sp,
                        color = palette.primary,
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (input.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.desktop_new_tag_hint),
                                fontSize = 13.sp,
                                color = palette.primary.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    },
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.confirm),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onConfirm(input) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Text(
                text = stringResource(Res.string.cancel),
                fontSize = 13.sp,
                color = AppTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        if (suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                suggestions.forEach { suggestion ->
                    Text(
                        text = "#$suggestion",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.soft.copy(alpha = 0.6f))
                            .clickable { onConfirm(suggestion) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/** 编辑模式格式工具行：点按对选区/当前行写 Markdown 符号（底层存 .md）。 */
@Composable
private fun DocFormatBar(
    onHeading: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onList: () -> Unit,
    onTodo: () -> Unit,
    onQuote: () -> Unit,
    onCode: () -> Unit,
    onLink: () -> Unit,
    onDivider: () -> Unit,
    onTag: () -> Unit,
    onImage: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppTheme.colors.subBackground)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormatTextButton("H", stringResource(Res.string.format_heading), FontWeight.Bold, onHeading)
        FormatTextButton("B", stringResource(Res.string.format_bold), FontWeight.Bold, onBold)
        FormatTextButton(
            "I", stringResource(Res.string.format_italic),
            FontWeight.Normal, onItalic, FontStyle.Italic
        )
        FormatIconButton(
            Icons.Outlined.FormatListBulleted,
            stringResource(Res.string.format_list), onList
        )
        FormatTextButton(
            "☐", stringResource(Res.string.desktop_format_todo),
            FontWeight.Normal, onTodo
        )
        FormatIconButton(
            Icons.Outlined.FormatQuote,
            stringResource(Res.string.format_quote), onQuote
        )
        FormatIconButton(Icons.Outlined.Code, stringResource(Res.string.format_code), onCode)
        FormatIconButton(Icons.Outlined.Link, stringResource(Res.string.format_link), onLink)
        FormatIconButton(
            Icons.Outlined.HorizontalRule,
            stringResource(Res.string.format_divider), onDivider
        )
        FormatIconButton(Icons.Outlined.Tag, stringResource(Res.string.desktop_add_tag), onTag)
        FormatIconButton(Icons.Outlined.Image, stringResource(Res.string.add_image), onImage)
    }
}

@Composable
private fun FormatTextButton(
    label: String,
    @Suppress("UNUSED_PARAMETER") description: String,
    fontWeight: FontWeight,
    onClick: () -> Unit,
    fontStyle: FontStyle = FontStyle.Normal,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            color = AppTheme.colors.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun FormatIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = AppTheme.colors.text,
            modifier = Modifier.size(19.dp),
        )
    }
}

/** 章节标题排版：分级字号，二级标题带主题色竖条，一级标题下加分隔线。 */
@Composable
private fun DocHeading(heading: DocBlock.Heading, modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    val fontSize = when (heading.level) {
        1 -> 23.sp
        2 -> 19.5.sp
        3 -> 17.sp
        else -> 15.5.sp
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (heading.level <= 2) 14.dp else 10.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (heading.level == 2) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(19.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.primary)
                )
                Spacer(modifier = Modifier.width(9.dp))
            }
            Text(
                text = heading.text,
                fontSize = fontSize,
                lineHeight = fontSize * 1.35f,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
        }
        if (heading.level == 1) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = AppTheme.colors.stroke)
        }
    }
}

/** 待办行：勾选框可点切换并回写正文（- [ ] ↔ - [x]），完成态删除线。 */
@Composable
private fun DocTodoRow(
    todo: DocBlock.Todo,
    onToggle: () -> Unit,
    onTagClick: (String) -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (todo.indent * 18).dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (todo.checked) palette.primary else Color.Transparent)
                .border(
                    1.5.dp,
                    if (todo.checked) palette.primary
                    else AppTheme.colors.subText.copy(alpha = 0.55f),
                    RoundedCornerShape(6.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (todo.checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        if (todo.checked) {
            Text(
                text = stripInlineMarkdown(todo.text),
                fontSize = 15.5.sp,
                lineHeight = 24.sp,
                color = AppTheme.colors.subText,
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.weight(1f),
            )
        } else {
            MarkdownText(
                markdown = todo.text,
                style = AppTheme.textStyles.paragraph.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 24.sp,
                    color = AppTheme.colors.text,
                ),
                onTagClick = onTagClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ---- 文档块解析（纯函数） ----

private sealed interface DocBlock {
    data class Heading(val level: Int, val text: String, val lineIndex: Int) : DocBlock
    data class Todo(
        val lineIndex: Int,
        val checked: Boolean,
        val text: String,
        val indent: Int,
    ) : DocBlock

    data class Markdown(val text: String) : DocBlock
}

private val HEADING_REGEX = Regex("^(#{1,6})[ \\t]+(.+?)\\s*#*\\s*$")
private val TODO_REGEX = Regex("^(\\s*)[-*+][ \\t]+\\[([ xX])\\][ \\t]+(.*)$")
private val TAG_NAME_REGEX = Regex("^[\\u4e00-\\u9fa5a-zA-Z0-9/]+$")

/**
 * 正文按块切分：标题行、待办行单独成块（可定位/可勾选），代码围栏整块保留，
 * 其余连续行合并为 Markdown 块交给 MarkdownText 渲染（表格/引用/列表等）。
 */
private fun parseDocBlocks(content: String): List<DocBlock> {
    val lines = content.split("\n")
    val blocks = mutableListOf<DocBlock>()
    val buffer = mutableListOf<String>()
    var inFence = false

    fun flush() {
        val chunk = buffer.joinToString("\n").trim('\n')
        if (chunk.isNotBlank()) blocks += DocBlock.Markdown(chunk)
        buffer.clear()
    }

    lines.forEachIndexed { index, line ->
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("```") -> {
                inFence = !inFence
                buffer += line
            }
            inFence -> buffer += line
            else -> {
                val heading = HEADING_REGEX.find(line)
                val todo = TODO_REGEX.find(line)
                when {
                    heading != null -> {
                        flush()
                        blocks += DocBlock.Heading(
                            level = heading.groupValues[1].length,
                            text = stripInlineMarkdown(heading.groupValues[2]),
                            lineIndex = index,
                        )
                    }
                    todo != null -> {
                        flush()
                        blocks += DocBlock.Todo(
                            lineIndex = index,
                            checked = todo.groupValues[2].equals("x", ignoreCase = true),
                            text = todo.groupValues[3],
                            indent = (todo.groupValues[1].length / 2).coerceAtMost(4),
                        )
                    }
                    line.isBlank() -> flush()
                    else -> buffer += line
                }
            }
        }
    }
    flush()
    return blocks
}

/** 切换指定行的待办勾选状态，返回新正文（其余行原样保留）。 */
private fun toggleTodoLine(content: String, lineIndex: Int): String {
    val lines = content.split("\n").toMutableList()
    val line = lines.getOrNull(lineIndex) ?: return content
    val match = TODO_REGEX.find(line) ?: return content
    val checked = match.groupValues[2].equals("x", ignoreCase = true)
    val bracketStart = line.indexOf('[')
    if (bracketStart < 0 || bracketStart + 1 >= line.length) return content
    lines[lineIndex] = line.replaceRange(
        bracketStart + 1, bracketStart + 2, if (checked) " " else "x"
    )
    return lines.joinToString("\n")
}

/**
 * 移除正文中所有 #标签 token（连同其后一个空格）。
 * 负向预查保证移除 #a 时不误伤 #a/b（后者是独立 token、独立胶囊）。
 */
private fun removeTagToken(content: String, tag: String): String {
    val regex = Regex(
        Regex.escape("#$tag") + "(?![\\u4e00-\\u9fa5a-zA-Z0-9/])[ ]?"
    )
    return regex.replace(content, "").trimStart('\n')
}

/** 标题/已完成待办的纯文本展示：去掉行内 Markdown 标记。 */
private fun stripInlineMarkdown(text: String): String = text
    .replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1")
    .replace("**", "")
    .replace("__", "")
    .replace("~~", "")
    .replace("`", "")
    .replace("*", "")
    .trim()

private fun exportFileName(title: String, content: String): String {
    val base = title.trim().ifBlank {
        content.lineSequence().firstOrNull { it.isNotBlank() }
            ?.trim()?.removePrefix("#")?.trim().orEmpty()
    }.take(24).replace(Regex("[\\\\/:*?\"<>|]"), "_")
    return "${base.ifBlank { "note" }}.md"
}

private fun formatDocTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))

// ---- 格式编辑辅助（与手机编辑页 MemoInputPage 同语义，桌面独立实现） ----

/** 光标前 # 标签片段：返回 (# 位置, 片段)，无则 null。 */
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
    if (start >= m && end + m <= s.length &&
        s.substring(start - m, start) == marker && s.substring(end, end + m) == marker
    ) {
        val newText = s.removeRange(end, end + m).removeRange(start - m, start)
        return value.copy(newText, TextRange(start - m, end - m))
    }
    if (end - start >= 2 * m && s.startsWith(marker, start) && s.startsWith(marker, end - m)) {
        val inner = s.substring(start + m, end - m)
        return value.copy(
            s.replaceRange(start, end, inner),
            TextRange(start, start + inner.length)
        )
    }
    val selected = s.substring(start, end)
    val newText = s.replaceRange(start, end, marker + selected + marker)
    return value.copy(newText, TextRange(start + m, end + m))
}

/** 当前行行首前缀开关（标题 ## / 列表 - / 待办 - [ ] / 引用 >）。 */
private fun toggleLinePrefix(
    value: TextFieldValue,
    prefix: String,
    existing: Regex,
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
            TextRange(
                value.selection.min + prefix.length,
                value.selection.max + prefix.length
            )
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
    return value.copy(
        s.replaceRange(start, end, insert),
        TextRange(urlStart, urlStart + 8)
    )
}

private fun insertDivider(value: TextFieldValue): TextFieldValue {
    val s = value.text
    val pos = value.selection.max
    val before = if (pos == 0 || s[pos - 1] == '\n') "" else "\n"
    val insert = "$before---\n"
    return value.copy(s.replaceRange(pos, pos, insert), TextRange(pos + insert.length))
}

/** 追记（评论）区：与手机端详情页共用 parent_note_id 数据源，按创建时间倒序展示。 */
@Composable
private fun DesktopFollowupsSection(noteId: Long) {
    val viewModel = LocalMemosViewModel.current
    val palette = LocalAppPalette.current
    val comments by remember(noteId) { viewModel.getCommentsByParentId(noteId) }
        .collectAsState(initial = emptyList())
    var draft by remember(noteId) { mutableStateOf("") }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(Res.string.detail_followups),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = comments.size.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(palette.primary.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
    Spacer(Modifier.height(12.dp))
    if (comments.isEmpty()) {
        Text(
            text = stringResource(Res.string.detail_no_followup),
            fontSize = 13.sp,
            color = AppTheme.colors.subText,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            comments.forEach { comment ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppTheme.colors.subBackground)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = comment.note.content,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = AppTheme.colors.text,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatDocTime(comment.note.createTime),
                        fontSize = 11.sp,
                        color = AppTheme.colors.subText,
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(AppTheme.colors.subBackground)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
            if (draft.isEmpty()) {
                Text(
                    text = stringResource(Res.string.detail_followup_hint),
                    fontSize = 13.sp,
                    color = AppTheme.colors.subText,
                )
            }
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 13.sp,
                    color = AppTheme.colors.text,
                ),
                cursorBrush = SolidColor(palette.primary),
            )
        }
        Spacer(Modifier.width(8.dp))
        TextButton(
            enabled = draft.isNotBlank(),
            onClick = {
                val content = draft.trim()
                if (content.isNotEmpty()) {
                    viewModel.insertOrUpdate(Note(content = content, parentNoteId = noteId))
                    draft = ""
                }
            },
        ) { Text(stringResource(Res.string.send), fontSize = 13.sp) }
    }
}
