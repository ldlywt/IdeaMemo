package com.ldlywt.note.ui.page.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed as isCtrlKeyPressed
import androidx.compose.ui.input.key.isMetaPressed as isMetaKeyPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.AppItemEdit
import com.ldlywt.note.component.AppPopupMenu
import com.ldlywt.note.component.AppPopupMenuItem
import com.ldlywt.note.component.AppText
import com.ldlywt.note.component.AppTextButton
import com.ldlywt.note.component.AudioPlayerCard
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.DesktopNoteInteractions
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.ImageCard
import com.ldlywt.note.component.LocalDesktopNoteInteractions
import com.ldlywt.note.component.MarkdownText
import com.ldlywt.note.component.RYDialog
import com.ldlywt.note.platform.exportMarkdownToTarget
import com.ldlywt.note.platform.rememberExportTarget
import com.ldlywt.note.platform.rememberSaveFilePicker
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.router.COLLECTED_KEY
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.SortTime
import com.ldlywt.note.utils.TopicUtils
import com.ldlywt.note.utils.copy
import com.ldlywt.note.utils.lunchIo
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * 桌面中栏 v2（改造阶段 2）：笔记分区专用，不再复用手机端 AllNotePage。
 *
 * 位置：shared 的 jvmMain——只参与桌面 target 编译，Android 完全看不到本文件，
 * 手机端首页路径不变。数据全部真实：笔记来自 LocalMemosState（排序由
 * NoteViewModel 按 sortTime 流驱动），标签过滤与左栏共用
 * [DesktopNoteInteractions.filterTag]，速记经 NoteViewModel.insertOrUpdate
 * 落库（正文 #标签由数据层 TopicUtils 解析建关联，与手机端同一条路）。
 *
 * Memos 式改版阶段 2 结构：标题行（当前过滤 + 篇数 + 排序菜单）→
 * 顶部编辑器（Ctrl+Enter 存卡、Enter 换行，句首 #标签 为归类标签并以
 * 实心胶囊区分、正文 #标签 实时解析并支持补全点选）→ 按天分组的紧凑
 * 卡片流（吸顶日期头带当日篇数；有图为图片卡、纯语音为波形卡、其余
 * 文本卡）。左栏热力图点天经 [filterDay] 按 createTime 筛选本流，
 * 与标签/收藏过滤可叠加，各自在标题行可清除。
 *
 * 交互保留阶段 2 全部能力：悬停操作条、右键菜单、Ctrl/Shift 多选、
 * 横向拖卡到左栏标签打标、选中/多选高亮；卡片顺序同步到
 * [DesktopNoteInteractions.visibleNoteIds]，↑/↓ 快捷键按当前过滤列表切换。
 * 语音播放复用现有 AudioPlayerCard（JVM AudioPlayback：wav 内嵌播放，
 * m4a 等格式回退系统播放器，与详情页一致）。
 *
 * Memos 式改版阶段 3：卡片图片单图限宽 420dp/限高 180dp、多图网格
 * 限高 104dp + 末格 +N（桌面专属参数，手机端默认不变）；右键菜单补齐
 * 加标签/AI 标签/复制/分享/导出/按标签筛选/多选/删除与字数时间信息
 * （悬停条「...」同菜单）；标题行可切单/双/三列与紧凑模式并持久化
 * （SettingsPreferences 桌面键），点卡详情抽屉见 DesktopShell。
 * 颜色全跟随主题色（橙色主题即橙色系）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DesktopNotesColumn(
    focusQuickInput: Boolean,
    onQuickInputFocused: () -> Unit,
    filterDay: LocalDate?,
    onClearDayFilter: () -> Unit,
    onShareNote: (Long) -> Unit = {},
) {
    val noteState = LocalMemosState.current
    val viewModel = LocalMemosViewModel.current
    val interactions = LocalDesktopNoteInteractions.current
    val filterTag = interactions?.filterTag
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val autoLink by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val showCommentCard by SettingsPreferences.showCommentCard.collectAsState(true)
    // 阶段 3：列数/紧凑模式持久化（桌面专属键，重启保持；手机端不读）
    val timelineColumns by SettingsPreferences.desktopTimelineColumns.collectAsState(1)
    val compactCards by SettingsPreferences.desktopCompactCards.collectAsState(false)

    // 与 AllNotePage 同口径：评论卡显隐开关 + 左栏标签/收藏/无标签栏内过滤；
    // 热力图日期过滤按 createTime（与热力图计数同口径），与标签过滤叠加
    val displayNotes = remember(noteState.notes, showCommentCard, filterTag, filterDay) {
        val visible = if (showCommentCard) {
            noteState.notes
        } else {
            noteState.notes.filter { it.note.parentNoteId == null }
        }
        val base = if (filterDay == null) {
            visible
        } else {
            visible.filter { bean ->
                Instant.ofEpochMilli(bean.note.createTime)
                    .atZone(ZoneId.systemDefault()).toLocalDate() == filterDay
            }
        }
        when {
            filterTag == null -> base
            filterTag == COLLECTED_KEY -> base.filter { it.note.isCollected }
            filterTag == NO_TAG_KEY -> base.filter { bean ->
                bean.tagList.none { it.tag.isNotBlank() && !it.isCityTag }
            }
            else -> {
                val name = filterTag.removePrefix("#")
                // tagList 含父标签（#a/b 同时关联 #a），按父标签过滤天然含子标签
                base.filter { bean ->
                    bean.tagList.any { it.tag.removePrefix("#") == name }
                }
            }
        }
    }
    val displayIds = remember(displayNotes) { displayNotes.map { it.note.noteId } }
    val commentCountMap = remember(noteState.notes) {
        noteState.notes
            .mapNotNull { it.note.parentNoteId }
            .groupingBy { it }
            .eachCount()
    }

    // ↑/↓ 快捷键按当前展示顺序切换（过滤后不跳到列表外的笔记）
    if (interactions != null) {
        SideEffect { interactions.visibleNoteIds = displayIds }
        DisposableEffect(interactions) {
            onDispose { interactions.visibleNoteIds = emptyList() }
        }
    }

    var pendingDeleteBean by remember { mutableStateOf<NoteShowBean?>(null) }
    var pendingTagBean by remember { mutableStateOf<NoteShowBean?>(null) }

    // 中栏随窗口变宽时内容限宽居中，避免卡片（尤其图片）被拉满整屏；
    // 双/三列时放宽上限让每列保持可读宽度，窄窗下按实际宽度均分
    val contentMaxWidth = when (timelineColumns) {
        2 -> 1120.dp
        3 -> 1560.dp
        else -> 720.dp
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxHeight().widthIn(max = contentMaxWidth).fillMaxWidth()) {
        DesktopNotesHeader(
            filterTag = filterTag,
            filterDay = filterDay,
            onClearDayFilter = onClearDayFilter,
            count = displayNotes.size,
            sortTime = sortTime,
            onSortChange = { target ->
                scope.launch {
                    SharedPreferencesUtils.updateSortTime(target)
                    listState.scrollToItem(0)
                }
            },
            onClearFilter = { interactions?.filterTag = null },
            columns = timelineColumns,
            compact = compactCards,
            onColumnsChange = { target ->
                scope.launch { SettingsPreferences.changeDesktopTimelineColumns(target) }
            },
            onCompactChange = { enabled ->
                scope.launch { SettingsPreferences.changeDesktopCompactCards(enabled) }
            },
        )
        DesktopQuickInput(
            focusSignal = focusQuickInput,
            onFocused = onQuickInputFocused,
            filterTag = filterTag,
            onSubmit = { content ->
                // 收藏过滤下速记直接收藏；真实标签过滤下把该标签放到句首归类，
                // 保证新卡片出现在当前列表里而不是存完就「消失」
                val parsed = TopicUtils.getTopicListByString(content)
                    .map { it.tag.removePrefix("#") }
                val tagName = filterTag
                    ?.takeIf { it != COLLECTED_KEY && it != NO_TAG_KEY }
                    ?.removePrefix("#")
                val finalContent = if (tagName != null && tagName !in parsed) {
                    "#$tagName $content"
                } else {
                    content
                }
                viewModel.insertOrUpdate(
                    Note(
                        content = finalContent,
                        isCollected = filterTag == COLLECTED_KEY,
                    )
                )
                // 正在看过去某天时新卡（今天）不在该日流里，清日期过滤让它可见
                if (filterDay != null && filterDay != LocalDate.now()) {
                    onClearDayFilter()
                }
                toast(Res.string.quick_memo_saved.str())
                scope.launch { listState.animateScrollToItem(0) }
            },
        )

        if (displayNotes.isEmpty()) {
            EmptyComponent(
                modifier = Modifier.fillMaxSize(),
                text = stringResource(
                    when {
                        filterDay != null -> Res.string.desktop_filter_empty_day
                        filterTag != null -> Res.string.desktop_filter_empty
                        else -> Res.string.desktop_no_notes_yet
                    }
                ),
            )
        } else {
            val useUpdateTime = sortTime == SortTime.UPDATE_TIME_DESC ||
                sortTime == SortTime.UPDATE_TIME_ASC
            // 按天分组（保持当前排序的先后）：吸顶日期头 + 紧凑卡片流
            val dayGroups = remember(displayNotes, useUpdateTime) {
                displayNotes.groupBy { noteDay(it, useUpdateTime) }
            }
            // 单/双/三列：同一天内按列数分行（行内等宽、顶对齐），
            // 吸顶日期头与排序/过滤口径不变；紧凑模式收紧行列间距
            val columnGap = if (compactCards) 6.dp else 10.dp
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 2.dp,
                    bottom = 40.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (compactCards) 6.dp else 8.dp),
            ) {
                dayGroups.forEach { (day, dayNotes) ->
                    stickyHeader(key = "day-$day") {
                        DesktopDayHeader(day = day, count = dayNotes.size)
                    }
                    val rows = dayNotes.chunked(timelineColumns)
                    items(
                        rows,
                        key = { row ->
                            "row-$timelineColumns-" +
                                row.joinToString("-") { it.note.noteId.toString() }
                        },
                    ) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(columnGap),
                            verticalAlignment = Alignment.Top,
                        ) {
                            row.forEach { noteBean ->
                                Box(modifier = Modifier.weight(1f)) {
                                    DesktopTimelineCardCell(
                                        noteBean = noteBean,
                                        commentCount = commentCountMap[noteBean.note.noteId] ?: 0,
                                        autoLink = autoLink,
                                        compact = compactCards,
                                        interactions = interactions,
                                        orderedIds = displayIds,
                                        onToggleCollect = {
                                            viewModel.insertOrUpdate(
                                                noteBean.note.copy(
                                                    isCollected = !noteBean.note.isCollected
                                                )
                                            )
                                        },
                                        onDeleteRequest = { pendingDeleteBean = noteBean },
                                        onAddTagRequest = { pendingTagBean = noteBean },
                                        onShareNote = onShareNote,
                                    )
                                }
                            }
                            // 末行不满列时占位，保持各列等宽不对齐拉伸
                            repeat(timelineColumns - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
    }

    pendingDeleteBean?.let { bean ->
        ConfirmDialog(
            visible = true,
            title = stringResource(Res.string.delete_to_trash_title),
            content = stringResource(Res.string.delete_to_trash_message),
            onDismissRequest = { pendingDeleteBean = null },
            onConfirmRequest = {
                pendingDeleteBean = null
                interactions?.removeFromMultiSelection(listOf(bean.note.noteId))
                scope.launch { viewModel.moveNoteToTrash(bean.note) }
            },
        )
    }

    // 右键「加标签」：点选已有标签或输入新标签，落库走 addTagToNotes
    // （正文补 #标签 token，与拖拽打标/批量加标签同一条路）
    pendingTagBean?.let { bean ->
        DesktopCardTagDialog(
            onDismiss = { pendingTagBean = null },
            onPickTag = { tag ->
                pendingTagBean = null
                scope.launch {
                    val applied = viewModel.addTagToNotes(listOf(bean.note.noteId), tag)
                    if (applied > 0) {
                        toast(
                            Res.string.desktop_tag_applied.str(
                                applied, tag.removePrefix("#")
                            )
                        )
                    }
                }
            },
        )
    }
}

/**
 * 时间线卡片单元：卡片本体 + 桌面外壳（悬停/右键/多选/拖拽）。
 * 单/双/三列共用，列宽由外层 Row weight 均分。
 */
@Composable
private fun DesktopTimelineCardCell(
    noteBean: NoteShowBean,
    commentCount: Int,
    autoLink: Boolean,
    compact: Boolean,
    interactions: DesktopNoteInteractions?,
    orderedIds: List<Long>,
    onToggleCollect: () -> Unit,
    onDeleteRequest: () -> Unit,
    onAddTagRequest: () -> Unit,
    onShareNote: (Long) -> Unit,
) {
    val card: @Composable () -> Unit = {
        DesktopNoteCardV2(
            noteBean = noteBean,
            commentCount = commentCount,
            autoLink = autoLink,
            compact = compact,
            onClick = {
                interactions?.handleCardClick(
                    noteBean.note.noteId, false, false, orderedIds
                )
            },
            onTagClick = { tag ->
                interactions?.filterTag = tag
            },
        )
    }
    if (interactions != null) {
        DesktopNoteCardChromeV2(
            noteBean = noteBean,
            interactions = interactions,
            orderedIds = orderedIds,
            onToggleCollect = onToggleCollect,
            onDeleteRequest = onDeleteRequest,
            onAddTagRequest = onAddTagRequest,
            onShareNote = onShareNote,
            content = card,
        )
    } else {
        card()
    }
}

/** 单卡加标签弹框：点选已有标签立即应用，或输入新标签名确认（同批量加标签）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopCardTagDialog(
    onDismiss: () -> Unit,
    onPickTag: (String) -> Unit,
) {
    val tags = LocalTags.current
        .filter { it.tag.isNotBlank() && !it.isCityTag }
        .take(30)
    var input by remember { mutableStateOf("") }
    val normalized = input.trim().removePrefix("#").trim('/')
    val palette = LocalAppPalette.current
    RYDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = {
            AppText(
                text = stringResource(Res.string.desktop_add_tag),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.text,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        tags.forEach { tag ->
                            Text(
                                text = "#${tag.tag.removePrefix("#")}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.primary,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.soft)
                                    .clickable { onPickTag(tag.tag) }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
                AppItemEdit(
                    text = input,
                    onChange = { input = it.replace("#", "").replace("\n", "") },
                    modifier = Modifier.fillMaxWidth(),
                    hint = stringResource(Res.string.desktop_new_tag_hint),
                )
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = { if (normalized.isNotBlank()) onPickTag(normalized) },
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.confirm),
                enabled = normalized.isNotBlank(),
            )
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.cancel),
                textColor = AppTheme.colors.subText,
                backgroundColor = AppTheme.colors.subBackground,
            )
        },
    )
}

/** 笔记在当前排序口径下的日期（分组与卡片时间共用同一字段）。 */
private fun noteDay(bean: NoteShowBean, useUpdateTime: Boolean): LocalDate {
    val millis = if (useUpdateTime) bean.note.updateTime else bean.note.createTime
    return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
}

/** 标题行：时间线/当前过滤名 + 篇数 + 日期筛选片 + 清除过滤 + 布局（列数/紧凑）+ 排序菜单。 */
@Composable
private fun DesktopNotesHeader(
    filterTag: String?,
    filterDay: LocalDate?,
    onClearDayFilter: () -> Unit,
    count: Int,
    sortTime: SortTime,
    onSortChange: (SortTime) -> Unit,
    onClearFilter: () -> Unit,
    columns: Int,
    compact: Boolean,
    onColumnsChange: (Int) -> Unit,
    onCompactChange: (Boolean) -> Unit,
) {
    val palette = LocalAppPalette.current
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var layoutMenuExpanded by remember { mutableStateOf(false) }
    val title = when (filterTag) {
        null -> stringResource(Res.string.desktop_timeline)
        COLLECTED_KEY -> stringResource(Res.string.nav_favorite)
        NO_TAG_KEY -> stringResource(Res.string.no_tag)
        else -> "#${filterTag.removePrefix("#")}"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.desktop_notes_count, count),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AppTheme.colors.subText.copy(alpha = 0.10f))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
        if (filterTag != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.soft)
                    .clickable(onClick = onClearFilter),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.clear),
                    tint = palette.primary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        if (filterDay != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.soft)
                    .clickable(onClick = onClearDayFilter)
                    .padding(start = 9.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = filterDay.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.clear),
                    tint = palette.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        // 布局菜单（阶段 3）：单/双/三列 + 紧凑模式，选中态主题色对勾，
        // 选择经 SettingsPreferences 持久化、重启保持
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (compact) palette.soft else Color.Transparent
                    )
                    .clickable { layoutMenuExpanded = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ViewColumn,
                    contentDescription = stringResource(Res.string.desktop_layout),
                    tint = if (compact) palette.primary else AppTheme.colors.subText,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(
                        when (columns) {
                            2 -> Res.string.desktop_layout_double
                            3 -> Res.string.desktop_layout_triple
                            else -> Res.string.desktop_layout_single
                        }
                    ),
                    fontSize = 12.5.sp,
                    color = if (compact) palette.primary else AppTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            AppPopupMenu(
                expanded = layoutMenuExpanded,
                onDismissRequest = { layoutMenuExpanded = false },
                modifier = Modifier.width(210.dp),
            ) {
                listOf(
                    1 to Res.string.desktop_layout_single,
                    2 to Res.string.desktop_layout_double,
                    3 to Res.string.desktop_layout_triple,
                ).forEach { (value, labelRes) ->
                    AppPopupMenuItem(
                        onClick = {
                            layoutMenuExpanded = false
                            onColumnsChange(value)
                        },
                        text = stringResource(labelRes),
                        selected = columns == value,
                    )
                }
                HorizontalDivider(
                    color = AppTheme.colors.stroke,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
                AppPopupMenuItem(
                    onClick = {
                        layoutMenuExpanded = false
                        onCompactChange(!compact)
                    },
                    text = stringResource(Res.string.desktop_compact_mode),
                    selected = compact,
                )
            }
        }
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { sortMenuExpanded = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sort,
                    contentDescription = stringResource(Res.string.home_sort),
                    tint = AppTheme.colors.subText,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(sortLabelRes(sortTime)),
                    fontSize = 12.5.sp,
                    color = AppTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            AppPopupMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false },
                modifier = Modifier.width(210.dp),
            ) {
                SortTime.entries.forEach { option ->
                    AppPopupMenuItem(
                        onClick = {
                            sortMenuExpanded = false
                            onSortChange(option)
                        },
                        text = stringResource(sortLabelRes(option)),
                        selected = option == sortTime,
                    )
                }
            }
        }
    }
}

private fun sortLabelRes(sortTime: SortTime) = when (sortTime) {
    SortTime.UPDATE_TIME_DESC -> Res.string.update_time_desc
    SortTime.UPDATE_TIME_ASC -> Res.string.update_time_asc
    SortTime.CREATE_TIME_DESC -> Res.string.create_time_desc
    SortTime.CREATE_TIME_ASC -> Res.string.create_time_asc
}

/**
 * 时间线顶部编辑器（Memos 式阶段 2）：Ctrl+Enter 存卡、Enter 换行；
 * 句首连续 #标签 为归类标签（实心胶囊），正文其它 #标签 为普通标签
 * （浅底胶囊），两者都由数据层 TopicUtils 解析建关联、与手机端同一条路；
 * 输入 #片段时给出已有标签补全（点选补全并加空格）。保存后清空并保持
 * 焦点，可连续记录；工具栏「快速记录」经 [focusSignal] 把焦点拉到这里。
 * 聚焦时描边切主题色，右下保存钮与 Ctrl+Enter 同效。
 */
@Composable
private fun DesktopQuickInput(
    focusSignal: Boolean,
    onFocused: () -> Unit,
    filterTag: String?,
    onSubmit: (String) -> Unit,
) {
    val palette = LocalAppPalette.current
    var value by remember { mutableStateOf(TextFieldValue("")) }
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val allTags = LocalTags.current

    LaunchedEffect(focusSignal) {
        if (focusSignal) {
            focusRequester.requestFocus()
            onFocused()
        }
    }

    fun submit() {
        val content = value.text.trim()
        if (content.isEmpty()) return
        onSubmit(content)
        value = TextFieldValue("")
    }

    // 光标前正在输入的 #片段（无空格/换行），用于标签补全
    val fragment = remember(value) {
        val before = value.text.substring(0, value.selection.start.coerceIn(0, value.text.length))
        val hashIndex = before.lastIndexOf('#')
        if (hashIndex < 0) {
            null
        } else {
            val candidate = before.substring(hashIndex + 1)
            if (candidate.any { it == ' ' || it == '\n' }) null else candidate
        }
    }
    val suggestions = remember(fragment, allTags) {
        if (fragment == null) {
            emptyList()
        } else {
            allTags
                .filter { it.tag.isNotBlank() && !it.isCityTag }
                .map { it.tag.removePrefix("#") }
                .filter {
                    it.contains(fragment, ignoreCase = true) &&
                        !it.equals(fragment, ignoreCase = true)
                }
                .distinct()
                .take(6)
        }
    }
    val parsedTags = remember(value.text) {
        TopicUtils.getTopicListByString(value.text)
            .map { it.tag.removePrefix("#") }
            .distinct()
    }
    // 句首归类标签：正文开头连续的 #标签（含父级展开，与落库关联一致）
    val leadingTags = remember(value.text) {
        val leading = Regex("""^\s*(#[^\s#]+(?:\s+#[^\s#]+)*)""")
            .find(value.text)?.groupValues?.get(1).orEmpty()
        TopicUtils.getTopicListByString(leading)
            .map { it.tag.removePrefix("#") }
            .distinct()
    }
    val canSubmit = value.text.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (palette.isDark) AppTheme.colors.subBackground else Color.White
            )
            .border(
                width = if (focused) 1.dp else 0.5.dp,
                color = if (focused) {
                    palette.primary.copy(alpha = 0.65f)
                } else {
                    AppTheme.colors.stroke
                },
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusRequester.requestFocus() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp, max = 140.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                        (event.isCtrlKeyPressed || event.isMetaKeyPressed)
                    ) {
                        submit()
                        true
                    } else {
                        false
                    }
                },
            textStyle = AppTheme.textStyles.paragraph.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = AppTheme.colors.text,
            ),
            cursorBrush = SolidColor(palette.primary),
            decorationBox = { innerTextField ->
                Box {
                    if (value.text.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.quick_memo_hint),
                            fontSize = 15.sp,
                            color = AppTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(suggestions, key = { it }) { suggestion ->
                    Text(
                        text = "#$suggestion",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.soft)
                            .clickable {
                                val cursor = value.selection.start
                                    .coerceIn(0, value.text.length)
                                val before = value.text.substring(0, cursor)
                                val hashIndex = before.lastIndexOf('#')
                                if (hashIndex >= 0) {
                                    val completed = value.text.substring(0, hashIndex) +
                                        "#$suggestion " + value.text.substring(cursor)
                                    val newCursor = hashIndex + suggestion.length + 2
                                    value = TextFieldValue(
                                        text = completed,
                                        selection = TextRange(newCursor),
                                    )
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 标签胶囊：句首归类标签实心、正文标签浅底（与落库关联一致）
            parsedTags.take(4).forEach { tag ->
                val isLeading = tag in leadingTags
                Text(
                    text = "#$tag",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLeading) Color.White else palette.primary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isLeading) palette.primary else palette.soft)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (parsedTags.size > 4) {
                Text(
                    text = "+${parsedTags.size - 4}",
                    fontSize = 11.sp,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            // 真实标签过滤下提示新卡句首会自动带上该归类标签
            val tagName = filterTag
                ?.takeIf { it != COLLECTED_KEY && it != NO_TAG_KEY }
                ?.removePrefix("#")
            if (tagName != null && tagName !in parsedTags) {
                Text(
                    text = "#$tagName",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.primary.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Text(
                text = stringResource(Res.string.desktop_quick_enter_hint),
                fontSize = 11.5.sp,
                color = AppTheme.colors.subText.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (canSubmit) palette.primary
                        else AppTheme.colors.subText.copy(alpha = 0.12f)
                    )
                    .clickable(enabled = canSubmit) { submit() }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.desktop_save),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canSubmit) Color.White else AppTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ctrl+Enter",
                    fontSize = 10.5.sp,
                    color = if (canSubmit) {
                        Color.White.copy(alpha = 0.8f)
                    } else {
                        AppTheme.colors.subText
                    },
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
}

/** 吸顶日期分组头：今天 / 昨天 / MM-dd（跨年带年份）+ 当日篇数 + 分隔线。 */
@Composable
private fun DesktopDayHeader(day: LocalDate, count: Int) {
    val palette = LocalAppPalette.current
    val today = remember { LocalDate.now() }
    val label = when (day) {
        today -> stringResource(Res.string.desktop_today)
        today.minusDays(1) -> stringResource(Res.string.desktop_yesterday)
        else -> day.format(
            DateTimeFormatter.ofPattern(
                if (day.year == today.year) "MM-dd" else "yyyy-MM-dd"
            )
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppTheme.colors.background)
            .padding(start = 2.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (day == today) palette.primary else palette.muted),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (day == today) palette.primary else AppTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = stringResource(Res.string.desktop_notes_count, count),
            fontSize = 11.sp,
            color = AppTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.5.dp)
                .background(AppTheme.colors.stroke),
        )
    }
}

/**
 * 笔记卡片混排：
 * - 有图片 → 图片卡（共享 ImageCard 桌面专属参数：单图限宽 420dp/限高
 *   180dp，多图网格限高 104dp、6 张以上末格 +N；紧凑模式再收紧为
 *   单图 128dp/网格 76dp。手机端默认 240dp 不受影响）；
 * - 无图有语音 → 语音波形卡（波形播放条 + 时长 + 正文转写文本）；
 * - 其余 → 文本卡（标题 + Markdown 摘要）。
 * 图片卡带语音时在摘要下同样挂波形条；底部统一时间/标签/评论/收藏行。
 */
@Composable
private fun DesktopNoteCardV2(
    noteBean: NoteShowBean,
    commentCount: Int,
    autoLink: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    onTagClick: (String) -> Unit,
) {
    val note = noteBean.note
    val palette = LocalAppPalette.current
    val images = remember(note.attachments) {
        note.attachments.filter { it.type == Attachment.Type.IMAGE && it.path.isNotBlank() }
    }
    val audios = remember(note.attachments) {
        note.attachments.filter { it.type == Attachment.Type.AUDIO && it.path.isNotBlank() }
    }
    val files = remember(note.attachments) {
        note.attachments.filter {
            it.type != Attachment.Type.IMAGE && it.type != Attachment.Type.AUDIO
        }
    }
    val isVoiceCard = images.isEmpty() && audios.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (palette.isDark) AppTheme.colors.subBackground else Color.White
            )
            .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        if (images.isNotEmpty()) {
            // 共享图片区桌面专属参数：单图限宽 420dp/限高 180dp、多图网格
            // 限高 104dp（+N），左对齐不拉满整卡；紧凑模式单图 128dp/
            // 网格 76dp。手机端默认 240dp 不受影响。点图打开详情抽屉。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (compact) 10.dp else 12.dp,
                        end = if (compact) 10.dp else 12.dp,
                        top = if (compact) 8.dp else 10.dp,
                    )
            ) {
                ImageCard(
                    note = note,
                    onImageClick = { _, _ -> onClick() },
                    maxImageHeight = if (compact) 128.dp else 180.dp,
                    maxImageWidth = 420.dp,
                    maxGridHeight = if (compact) 76.dp else 104.dp,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 11.dp else 14.dp,
                    vertical = if (compact) 7.dp else 10.dp,
                ),
        ) {
            if (!note.noteTitle.isNullOrBlank()) {
                Text(
                    text = note.noteTitle!!,
                    fontSize = if (compact) 14.sp else 15.5.sp,
                    lineHeight = if (compact) 19.sp else 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
            }

            if (isVoiceCard) {
                // 语音波形卡：波形 + 时长 + 点击播放（现有 JVM 播放），
                // 下方正文即语音转写文本（数据层转写存于 content）
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    audios.forEach { attachment ->
                        AudioPlayerCard(
                            attachment = attachment,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (note.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))
                    MarkdownText(
                        markdown = note.content,
                        maxLines = if (compact) 2 else 4,
                        style = AppTheme.textStyles.paragraph.copy(
                            fontSize = if (compact) 13.sp else 14.5.sp,
                            lineHeight = if (compact) 18.5.sp else 22.sp,
                            color = AppTheme.colors.text,
                        ),
                        onTagClick = onTagClick,
                        autoLink = autoLink,
                    )
                }
            } else {
                if (note.content.isNotBlank()) {
                    MarkdownText(
                        markdown = note.content,
                        maxLines = when {
                            compact && images.isNotEmpty() -> 2
                            compact -> 3
                            images.isNotEmpty() -> 3
                            else -> 5
                        },
                        style = AppTheme.textStyles.paragraph.copy(
                            fontSize = if (compact) 13.sp else 14.5.sp,
                            lineHeight = if (compact) 18.5.sp else 21.sp,
                            color = AppTheme.colors.text,
                        ),
                        onTagClick = onTagClick,
                        autoLink = autoLink,
                    )
                }
                if (audios.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        audios.forEach { attachment ->
                            AudioPlayerCard(
                                attachment = attachment,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (noteBean.parentNote != null) {
                Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))
                Text(
                    text = noteBean.parentNote.content,
                    maxLines = if (compact) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = AppTheme.colors.subText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppTheme.colors.background)
                        .padding(11.dp),
                )
            }

            if (files.isNotEmpty()) {
                Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    files.take(if (compact) 1 else 3).forEach { file ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppTheme.colors.background)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AttachFile,
                                contentDescription = null,
                                tint = AppTheme.colors.subText,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = file.fileName.ifBlank {
                                    file.description.ifBlank {
                                        File(file.path).name
                                    }
                                },
                                fontSize = 12.5.sp,
                                color = AppTheme.colors.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 5.dp else 8.dp))
            DesktopCardFooter(
                noteBean = noteBean,
                commentCount = commentCount,
                onTagClick = onTagClick,
            )
        }
    }
}

/** 卡片底部行：时间 + 标签胶囊（点击中栏过滤）+ 评论数 + 收藏标记。 */
@Composable
private fun DesktopCardFooter(
    noteBean: NoteShowBean,
    commentCount: Int,
    onTagClick: (String) -> Unit,
) {
    val note = noteBean.note
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = remember(note.createTime, note.updateTime) {
                formatCardTime(note.createTime)
            },
            fontSize = 12.sp,
            color = AppTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
        )
        val displayTags = noteBean.tagList.filter { it.tag.isNotBlank() && !it.isCityTag }
        if (displayTags.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                displayTags.take(2).forEach { tag ->
                    Text(
                        text = "#${tag.tag.removePrefix("#")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(50))
                            .background(palette.soft)
                            .clickable { onTagClick(tag.tag) }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (displayTags.size > 2) {
                    Text(
                        text = "+${displayTags.size - 2}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.soft)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        if (commentCount > 0) {
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.Outlined.Comment,
                contentDescription = stringResource(Res.string.comment_count, commentCount),
                tint = AppTheme.colors.subText,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = commentCount.toString(),
                fontSize = 12.sp,
                color = AppTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
            )
        }
        if (note.isCollected) {
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = stringResource(Res.string.note_collect),
                tint = palette.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** 卡片时间：今天 HH:mm、昨天带日期、今年 MM-dd HH:mm、跨年 yyyy-MM-dd。 */
private fun formatCardTime(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(millis).atZone(zone)
    val today = LocalDate.now(zone)
    val pattern = when {
        dateTime.toLocalDate() == today -> "HH:mm"
        dateTime.year == today.year -> "MM-dd HH:mm"
        else -> "yyyy-MM-dd"
    }
    return dateTime.format(DateTimeFormatter.ofPattern(pattern))
}

/**
 * 桌面卡片外壳 v2：选中/多选高亮、悬停操作条（收藏/编辑/复制/删除/更多）、
 * 右键菜单（阶段 3 补齐：打开/收藏/加标签/AI 标签/复制/分享/导出/
 * 按标签筛选/多选/删除 + 字数与创建/编辑时间，悬停「...」同菜单）、
 * Ctrl/Shift 多选拦截、横向拖拽打标。与阶段 2 AllNotePage 内的
 * DesktopNoteCardChrome 同语义，描边对齐紧凑卡片（无外边距、圆角 14）。
 * 指针处理走 Initial pass：修饰键点击与右键在此消费不触发卡片点击；
 * 普通点击不消费仍由卡片 clickable 打开；横向拖动超 slop 后才消费移动，
 * 纵向滚动与卡内按钮（播放/标签）点击不受影响。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DesktopNoteCardChromeV2(
    noteBean: NoteShowBean,
    interactions: DesktopNoteInteractions,
    orderedIds: List<Long>,
    onToggleCollect: () -> Unit,
    onDeleteRequest: () -> Unit,
    onAddTagRequest: () -> Unit,
    onShareNote: (Long) -> Unit,
    content: @Composable () -> Unit,
) {
    val noteId = noteBean.note.noteId
    val viewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()
    var aiTagBusy by remember { mutableStateOf(false) }
    // 导出 Markdown：与卡片「...」菜单（NoteActionMenu）同一条路
    val exportFileName = noteBean.note.content.take(4).ifBlank { "note" }
    val exportLauncher = rememberSaveFilePicker(
        suggestedName = "$exportFileName.md",
        mimeType = "text/markdown",
    ) { target ->
        rememberExportTarget(target)
        lunchIo {
            exportMarkdownToTarget(list = arrayListOf(noteBean), target = target)
            toast(Res.string.excute_success.str)
        }
    }
    val palette = LocalAppPalette.current
    val isOpen = interactions.selectedNoteId == noteId
    val isMultiSelected = noteId in interactions.multiSelectedIds
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(Offset.Zero) }
    val rootPosition = remember { mutableStateOf(Offset.Zero) }
    val cardSize = remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    Box(
        modifier = Modifier
            .hoverable(hoverSource)
            .onGloballyPositioned {
                rootPosition.value = it.positionInRoot()
                cardSize.value = it.size
            }
            .pointerInput(noteId, orderedIds) {
                val slop = viewConfiguration.touchSlop
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Initial)
                        if (down.type != PointerEventType.Press) continue
                        val change = down.changes.firstOrNull() ?: continue
                        when {
                            down.button == PointerButton.Secondary -> {
                                change.consume()
                                menuOffset = change.position
                                menuExpanded = true
                            }
                            down.button != null && down.button != PointerButton.Primary -> Unit
                            down.keyboardModifiers.isCtrlPressed ||
                                down.keyboardModifiers.isMetaPressed ||
                                down.keyboardModifiers.isShiftPressed -> {
                                change.consume()
                                interactions.handleCardClick(
                                    noteId = noteId,
                                    ctrlPressed = down.keyboardModifiers.isCtrlPressed ||
                                        down.keyboardModifiers.isMetaPressed,
                                    shiftPressed = down.keyboardModifiers.isShiftPressed,
                                    orderedIds = orderedIds,
                                )
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                    if (event.type == PointerEventType.Release ||
                                        event.changes.none { it.pressed }
                                    ) break
                                }
                            }
                            else -> {
                                val start = change.position
                                var dragging = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val move = event.changes
                                            .firstOrNull { it.id == change.id } ?: break
                                        when (event.type) {
                                            PointerEventType.Move -> {
                                                val delta = move.position - start
                                                if (!dragging &&
                                                    delta.getDistance() > slop &&
                                                    abs(delta.x) > abs(delta.y)
                                                ) {
                                                    dragging = true
                                                    val ids =
                                                        if (noteId in interactions.multiSelectedIds) {
                                                            interactions.multiSelectedIds.toList()
                                                        } else {
                                                            listOf(noteId)
                                                        }
                                                    interactions.startDrag(
                                                        ids,
                                                        rootPosition.value + move.position,
                                                    )
                                                }
                                                if (dragging) {
                                                    move.consume()
                                                    interactions.updateDrag(
                                                        rootPosition.value + move.position
                                                    )
                                                }
                                            }
                                            PointerEventType.Release -> {
                                                if (dragging) {
                                                    move.consume()
                                                    interactions.endDrag()
                                                    dragging = false
                                                }
                                                break
                                            }
                                            else -> if (!move.pressed) break
                                        }
                                    }
                                } finally {
                                    if (dragging) interactions.cancelDrag()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        content()

        if (isOpen || isMultiSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (isMultiSelected) palette.primary.copy(alpha = 0.06f)
                        else Color.Transparent,
                        RoundedCornerShape(14.dp)
                    )
                    .border(
                        width = 2.dp,
                        color = if (isMultiSelected) palette.primary
                        else palette.primary.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp)
                    )
            )
        }
        if (isMultiSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(palette.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = hovered && !interactions.isDragging,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AppTheme.colors.popup)
                    .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(50))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HoverActionButtonV2(
                    icon = if (noteBean.note.isCollected) Icons.Filled.Star
                    else Icons.Outlined.StarBorder,
                    label = stringResource(
                        if (noteBean.note.isCollected) Res.string.note_uncollect
                        else Res.string.note_collect
                    ),
                    tint = if (noteBean.note.isCollected) palette.primary
                    else AppTheme.colors.text,
                    onClick = onToggleCollect,
                )
                HoverActionButtonV2(
                    icon = Icons.Outlined.Edit,
                    label = stringResource(Res.string.edit),
                    onClick = {
                        interactions.handleCardClick(noteId, false, false, orderedIds)
                    },
                )
                HoverActionButtonV2(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(Res.string.copy),
                    onClick = { copy(noteBean.note) },
                )
                HoverActionButtonV2(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(Res.string.delete),
                    tint = Color(0xFFD34242),
                    onClick = onDeleteRequest,
                )
                HoverActionButtonV2(
                    icon = Icons.Rounded.MoreHoriz,
                    label = stringResource(Res.string.more),
                    onClick = {
                        menuOffset = Offset(
                            cardSize.value.width.toFloat(),
                            44f,
                        )
                        menuExpanded = true
                    },
                )
            }
        }

        // 右键 / 悬停「...」共用菜单（阶段 3 补齐，与手机卡片菜单同口径）
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        menuOffset.x.roundToInt(),
                        menuOffset.y.roundToInt()
                    )
                }
                .size(1.dp)
        ) {
            val note = noteBean.note
            val hasTag = TopicUtils.pattern.containsMatchIn(note.content)
            val firstTag = noteBean.tagList
                .firstOrNull { it.tag.isNotBlank() && !it.isCityTag }?.tag
            AppPopupMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.width(228.dp),
            ) {
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        interactions.handleCardClick(noteId, false, false, orderedIds)
                    },
                    text = stringResource(Res.string.desktop_open),
                    iconPainter = rememberVectorPainter(Icons.Outlined.Edit),
                )
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        onToggleCollect()
                    },
                    text = stringResource(
                        if (note.isCollected) Res.string.note_uncollect
                        else Res.string.note_collect
                    ),
                    iconPainter = rememberVectorPainter(
                        if (note.isCollected) Icons.Filled.Star
                        else Icons.Outlined.StarBorder
                    ),
                )
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        onAddTagRequest()
                    },
                    text = stringResource(Res.string.desktop_add_tag),
                    iconPainter = rememberVectorPainter(
                        Icons.AutoMirrored.Outlined.Label
                    ),
                )
                // AI 生成标签：仅尚无 #标签 时显示（与 NoteActionMenu 一致）
                if (!hasTag) {
                    AppPopupMenuItem(
                        onClick = {
                            menuExpanded = false
                            if (!aiTagBusy) scope.launch {
                                val key = SharedPreferencesUtils.deepSeekApiKey.first()
                                if (key.isNullOrBlank()) {
                                    toast(Res.string.ai_key_missing_hint.str)
                                    return@launch
                                }
                                aiTagBusy = true
                                val result = runCatching {
                                    viewModel.generateAiTag(note)
                                }
                                aiTagBusy = false
                                result.onSuccess { tag ->
                                    if (tag != null) {
                                        toast(Res.string.ai_tag_item_done.str(tag))
                                    } else {
                                        toast(Res.string.ai_tag_item_skip.str)
                                    }
                                }.onFailure { t ->
                                    toast(
                                        Res.string.ai_tag_item_failed.str(
                                            t.message ?: ""
                                        )
                                    )
                                }
                            }
                        },
                        text = stringResource(
                            if (aiTagBusy) Res.string.ai_generating
                            else Res.string.ai_tag_item
                        ),
                        iconPainter = rememberVectorPainter(
                            Icons.Outlined.AutoAwesome
                        ),
                    )
                }
                HorizontalDivider(
                    color = AppTheme.colors.stroke,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        copy(note)
                    },
                    text = stringResource(Res.string.copy),
                    iconPainter = rememberVectorPainter(Icons.Outlined.ContentCopy),
                )
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        onShareNote(noteId)
                    },
                    text = stringResource(Res.string.share),
                    iconPainter = rememberVectorPainter(Icons.Outlined.Share),
                )
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        exportLauncher()
                    },
                    text = stringResource(Res.string.export),
                    iconPainter = rememberVectorPainter(
                        Icons.Outlined.FileDownload
                    ),
                )
                if (firstTag != null) {
                    AppPopupMenuItem(
                        onClick = {
                            menuExpanded = false
                            interactions.filterTag = firstTag
                        },
                        text = stringResource(Res.string.desktop_filter_by_tag) +
                            " #${firstTag.removePrefix("#")}",
                        iconPainter = rememberVectorPainter(
                            Icons.Outlined.FilterList
                        ),
                    )
                }
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        interactions.handleCardClick(
                            noteId = noteId,
                            ctrlPressed = true,
                            shiftPressed = false,
                            orderedIds = orderedIds,
                        )
                    },
                    text = stringResource(
                        if (isMultiSelected) Res.string.desktop_deselect
                        else Res.string.desktop_select
                    ),
                    iconPainter = rememberVectorPainter(
                        if (isMultiSelected) Icons.Rounded.CheckCircle
                        else Icons.Rounded.RadioButtonUnchecked
                    ),
                    iconColor = if (isMultiSelected) palette.primary else null,
                )
                HorizontalDivider(
                    color = AppTheme.colors.stroke,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        onDeleteRequest()
                    },
                    text = stringResource(Res.string.delete),
                    iconPainter = rememberVectorPainter(Icons.Outlined.DeleteOutline),
                    iconColor = Color(0xFFD34242),
                )
                HorizontalDivider(
                    color = AppTheme.colors.stroke,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
                // 底部信息：字数 / 创建 / 最后编辑（与手机卡片菜单一致）
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(
                            Res.string.note_word_count, note.content.length
                        ),
                        fontSize = 11.sp,
                        color = AppTheme.colors.subText,
                    )
                    Text(
                        text = stringResource(
                            Res.string.note_created_at,
                            formatMenuTime(note.createTime),
                        ),
                        fontSize = 11.sp,
                        color = AppTheme.colors.subText,
                    )
                    if (note.updateTime - note.createTime > 1000) {
                        Text(
                            text = stringResource(
                                Res.string.note_last_edited,
                                formatMenuTime(note.updateTime),
                            ),
                            fontSize = 11.sp,
                            color = AppTheme.colors.subText,
                        )
                    }
                }
            }
        }
    }
}

/** 右键菜单底部时间：yyyy-MM-dd HH:mm。 */
private fun formatMenuTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

@Composable
private fun HoverActionButtonV2(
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
            modifier = Modifier.size(17.dp),
        )
    }
}
