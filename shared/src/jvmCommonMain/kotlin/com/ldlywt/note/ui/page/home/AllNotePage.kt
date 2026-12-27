package com.ldlywt.note.ui.page.home

import com.ldlywt.note.component.DesktopNoteInteractions
import com.ldlywt.note.component.LocalDesktopNoteInteractions
import com.ldlywt.note.component.LocalNoteDetailHandler

import com.ldlywt.note.component.AppPopupMenu
import com.ldlywt.note.component.AppPopupMenuItem
import com.ldlywt.note.component.AppTextButton
import com.ldlywt.note.ui.theme.AppTheme

import com.ldlywt.note.platform.AppPointerButton
import com.ldlywt.note.platform.PlatformBackHandler
import com.ldlywt.note.platform.appPointerButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.DrawerMenuButton
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.NoteActionMenu
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.component.noteCreateTimeText
import com.ldlywt.note.component.noteUpdateTimeText
import com.ldlywt.note.component.AppDragHandle
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.utils.SortTime
import com.ldlywt.note.ui.page.input.ChatInputDialog
import com.ldlywt.note.ui.page.main.WorkBuddyTopBar
import com.ldlywt.note.ui.page.router.COLLECTED_KEY
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.copy
import kotlin.math.abs
import kotlin.math.roundToInt
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun AllNotePage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    onSwitchToAi: () -> Unit = {},
    externalShowInputDialog: Boolean = false,
    onExternalShowInputDialogChange: (Boolean) -> Unit = {},
    externalShareDraft: String? = null,
    onExternalShareDraftConsumed: () -> Unit = {}
) {
    val noteState: NoteState = LocalMemosState.current
    val detailHandler = LocalNoteDetailHandler.current
    // 桌面三栏交互（阶段 2）：非 null 时启用悬停/右键/多选/拖拽/标签过滤；
    // 手机端为 null，本页行为与改版前一致。
    val interactions = LocalDesktopNoteInteractions.current
    val filterTag = interactions?.filterTag
    var pendingDeleteBean by remember { mutableStateOf<NoteShowBean?>(null) }
    val memosViewModel = LocalMemosViewModel.current
    var parentNoteForComment by rememberSaveable { mutableStateOf<NoteShowBean?>(null) }
    var showDateRangePicker by rememberSaveable { mutableStateOf(false) }
    // 滚动位置必须 saveable：进详情页 / 切 AI 分段后本页 composition 会被销毁，
    // 普通 remember 会丢位置，返回时跳回顶部。LazyListState.Saver 随导航返回栈恢复。
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val galleryState = rememberSaveable(saver = LazyStaggeredGridState.Saver) { LazyStaggeredGridState() }
    val coroutineScope = rememberCoroutineScope()

    var isGalleryMode by rememberSaveable { mutableStateOf(false) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }

    // 初始值用 null：DataStore 未读出前不能拿默认值冒充用户排序，
    // 否则返回首页时 effect 会误判排序变化而 scrollToTop。
    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(null)
    val autoLink by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val showCommentCard by SettingsPreferences.showCommentCard.collectAsState(true)
    var lastScrolledSortTime by rememberSaveable { mutableStateOf<SortTime?>(null) }

    // 首页展示的笔记：关闭开关时过滤掉作为评论的独立笔记（parentNoteId != null）；
    // 桌面左栏标签云点击后在中栏内按标签过滤（不跳全屏），手机端 filterTag 恒 null。
    val displayNotes = remember(noteState.notes, showCommentCard, filterTag) {
        val base = if (showCommentCard) {
            noteState.notes
        } else {
            noteState.notes.filter { it.note.parentNoteId == null }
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
    // 每条原笔记的评论条数，供卡片底部显示
    val commentCountMap = remember(noteState.notes) {
        noteState.notes
            .mapNotNull { it.note.parentNoteId }
            .groupingBy { it }
            .eachCount()
    }

    fun exitSelectionMode() {
        selectionMode = false
        selectedIds.clear()
    }

    PlatformBackHandler(enabled = selectionMode) {
        exitSelectionMode()
    }

    LaunchedEffect(sortTime, noteState.notes) {
        val currentSort = sortTime ?: return@LaunchedEffect
        if (lastScrolledSortTime != currentSort) {
            scrollToTop(coroutineScope, listState)
            if (noteState.notes.isNotEmpty()) {
                lastScrolledSortTime = currentSort
            }
        }
    }

    // 状态管理：控制背景遮罩
    var isInputActive by remember { mutableStateOf(false) }

    // 顶部栏与底部输入框常驻显示（不随滚动隐藏），仅压缩高度以留出内容空间

    Box(modifier = Modifier.fillMaxSize()) {
        RYScaffold(
            // 常规状态：参考图风格顶栏（菜单 + 笔记/AI 分段胶囊 + 更多）；
            // 批量选择状态：保留紧凑顶栏展示已选数量与操作按钮。
            customTopBar = if (selectionMode) null else ({
                WorkBuddyTopBar(
                    selectedTab = 0,
                    onOpenDrawer = onOpenDrawer,
                    onSelectTab = { if (it == 1) onSwitchToAi() },
                    onSearch = {
                        navController.navigate(Screen.Search) {
                            launchSingleTop = true
                        }
                    },
                    moreMenu = { expanded, onDismissRequest ->
                        HomeMoreMenu(
                            expanded = expanded,
                            onDismissRequest = onDismissRequest,
                            isGalleryMode = isGalleryMode,
                            onSelectNotes = {
                                isGalleryMode = false
                                exitSelectionMode()
                            },
                            onSelectGallery = {
                                isGalleryMode = true
                                exitSelectionMode()
                            },
                            dateRangeBlock = { showDateRangePicker = true },
                            onSortChanged = { scrollToTop(coroutineScope, listState) },
                            onBatchDelete = {
                                isGalleryMode = false
                                selectionMode = true
                                selectedIds.clear()
                            },
                            onDataManager = {
                                navController.navigate(Screen.DataManager) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                )
            }),
            compactTopBar = selectionMode,
            navigationIcon = if (selectionMode && interactions == null) ({ DrawerMenuButton(onClick = onOpenDrawer) }) else null,
            titleContent = if (selectionMode) ({
                Text(
                    text = stringResource(Res.string.selected_count, selectedIds.size),
                    style = AppTheme.textStyles.main.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }) else null,
            actions = if (selectionMode) ({
                IconButton(onClick = {
                    if (selectedIds.size == noteState.notes.size) {
                        selectedIds.clear()
                    } else {
                        selectedIds.clear()
                        selectedIds.addAll(noteState.notes.map { it.note.noteId })
                    }
                }) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = stringResource(Res.string.select_all),
                        tint = AppTheme.colors.text
                    )
                }
                IconButton(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { showBatchDeleteConfirm = true }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(Res.string.delete),
                        tint = if (selectedIds.isNotEmpty()) AppTheme.colors.text else AppTheme.colors.subText
                    )
                }
                IconButton(onClick = { exitSelectionMode() }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.cancel),
                        tint = AppTheme.colors.text
                    )
                }
            }) else null,
            content = {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // 桌面标签过滤条：显示当前过滤条件，点击 × 清除（手机端不出现）
                        if (interactions != null && filterTag != null) {
                            DesktopFilterBar(
                                filterTag = filterTag,
                                count = displayNotes.size,
                                onClear = { interactions.filterTag = null },
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (isGalleryMode) {
                                val galleryNotes = remember(displayNotes) {
                                    displayNotes.filter { note ->
                                        note.note.attachments.any { it.type == Attachment.Type.IMAGE }
                                    }
                                }
                                if (galleryNotes.isEmpty()) {
                                    EmptyComponent(text = stringResource(Res.string.gallery_empty_hint))
                                } else {
                                    LazyVerticalStaggeredGrid(
                                        state = galleryState,
                                        columns = StaggeredGridCells.Fixed(2),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        items(galleryNotes, key = { it.note.noteId }) { noteBean ->
                                            // 桌面：画廊项同样显示选中高亮，点击进右栏
                                            val gallerySelected = interactions != null &&
                                                interactions.selectedNoteId == noteBean.note.noteId
                                            Box(
                                                modifier = if (gallerySelected) {
                                                    Modifier.border(
                                                        2.dp,
                                                        LocalAppPalette.current.primary,
                                                        RoundedCornerShape(16.dp)
                                                    )
                                                } else Modifier
                                            ) {
                                                GalleryItem(noteBean) {
                                                    if (interactions != null) {
                                                        interactions.handleCardClick(
                                                            noteBean.note.noteId, false, false, displayIds
                                                        )
                                                    } else if (detailHandler?.invoke(noteBean.note.noteId) != true) {
                                                        navController.navigate(Screen.MemoPreview(noteBean.note.noteId))
                                                    }
                                                }
                                            }
                                        }
                                        item {
                                            Spacer(modifier = Modifier.height(84.dp))
                                        }
                                    }
                                }
                            } else if (displayNotes.isEmpty() && filterTag != null) {
                                EmptyComponent(text = stringResource(Res.string.desktop_filter_empty))
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(
                                        count = displayNotes.size,
                                        key = { index -> displayNotes[index].note.noteId }
                                    ) { index ->
                                        val noteBean = displayNotes[index]
                                        val cardContent: @Composable () -> Unit = {
                                        NoteCard(
                                            noteShowBean = noteBean,
                                            onNoteClick = { clickedId ->
                                                when {
                                                    interactions != null -> interactions.handleCardClick(
                                                        clickedId, false, false, displayIds
                                                    )
                                                    detailHandler?.invoke(clickedId) == true -> Unit
                                                    else -> navController.navigate(
                                                        Screen.MemoPreview(clickedId)
                                                    )
                                                }
                                            },
                                            commentCount = commentCountMap[noteBean.note.noteId] ?: 0,
                                            onCommentClick = {
                                                parentNoteForComment = it
                                                onExternalShowInputDialogChange(true)
                                            },
                                            selectionMode = selectionMode,
                                            selected = selectedIds.contains(noteBean.note.noteId),
                                            onSelectedChange = { checked ->
                                                if (checked) {
                                                    if (!selectedIds.contains(noteBean.note.noteId)) {
                                                        selectedIds.add(noteBean.note.noteId)
                                                    }
                                                } else {
                                                    selectedIds.remove(noteBean.note.noteId)
                                                }
                                            },
                                            autoLink = autoLink,
                                            createTimeText = noteCreateTimeText(noteBean.note),
                                            updateTimeText = noteUpdateTimeText(noteBean.note),
                                            // 「...」按钮 / 长按弹出的浮动菜单（锚定按钮右下角）
                                            menuContent = { expanded, anchorX, anchorY, onDismiss ->
                                                NoteActionMenu(
                                                    expanded = expanded,
                                                    navHostController = navController,
                                                    noteShowBean = noteBean,
                                                    anchorX = anchorX,
                                                    anchorY = anchorY,
                                                    onCommentClick = {
                                                        parentNoteForComment = it
                                                        onExternalShowInputDialogChange(true)
                                                    },
                                                    onDismissRequest = onDismiss,
                                                )
                                            },
                                        )
                                        }
                                        if (interactions != null && !selectionMode) {
                                            DesktopNoteCardChrome(
                                                noteBean = noteBean,
                                                interactions = interactions,
                                                orderedIds = displayIds,
                                                onToggleCollect = {
                                                    memosViewModel.insertOrUpdate(
                                                        noteBean.note.copy(
                                                            isCollected = !noteBean.note.isCollected
                                                        )
                                                    )
                                                },
                                                onDeleteRequest = { pendingDeleteBean = noteBean },
                                                content = cardContent,
                                            )
                                        } else {
                                            cardContent()
                                        }
                                    }
                                    item {
                                        Spacer(modifier = Modifier.height(84.dp))
                                    }
                                }
                            }
                        }
                    }

                    // 遮罩层：仅在输入框活跃时显示
                    AnimatedVisibility(
                        visible = isInputActive,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
//                                .background(Color.Black.copy(alpha = 0.4f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onExternalShowInputDialogChange(false)
                                    parentNoteForComment = null
                                }
                        )
                    }
                }
            }
        )

        // 真实输入框：直接放在 Box 底部，不使用 Scaffold 的 bottomBar 以获得更好的 IME 同步
        // 常驻显示，不随滚动隐藏
        ChatInputDialog(
            modifier = Modifier.align(Alignment.BottomCenter),
            isShow = externalShowInputDialog,
            parentNote = parentNoteForComment,
            initialText = externalShareDraft,
            onInitialTextConsumed = onExternalShareDraftConsumed,
            onExpandedChange = { isInputActive = it },
            dismiss = {
                onExternalShowInputDialogChange(false)
                parentNoteForComment = null
            }
        )
    }

    if (showDateRangePicker) {
        ModernDateRangePicker(
            onDismissRequest = { showDateRangePicker = false },
            onConfirm = { startTime, endTime ->
                navController.navigate(
                    Screen.DateRangePage(
                        startTime = startTime,
                        endTime = endTime
                    )
                )
                showDateRangePicker = false
            }
        )
    }

    // 桌面悬停/右键删除确认（手机端 pendingDeleteBean 恒 null）
    pendingDeleteBean?.let { bean ->
        ConfirmDialog(
            visible = true,
            title = stringResource(Res.string.delete_to_trash_title),
            content = stringResource(Res.string.delete_to_trash_message),
            onDismissRequest = { pendingDeleteBean = null },
            onConfirmRequest = {
                pendingDeleteBean = null
                interactions?.removeFromMultiSelection(listOf(bean.note.noteId))
                coroutineScope.launch { memosViewModel.moveNoteToTrash(bean.note) }
            }
        )
    }

    if (showBatchDeleteConfirm) {
        val selectedNotes = noteState.notes.filter { selectedIds.contains(it.note.noteId) }
        ConfirmDialog(
            visible = true,
            title = stringResource(Res.string.delete_selected_title),
            content = stringResource(Res.string.delete_selected_message, selectedNotes.size),
            onDismissRequest = { showBatchDeleteConfirm = false },
            onConfirmRequest = {
                showBatchDeleteConfirm = false
                coroutineScope.launch {
                    memosViewModel.moveNotesToTrash(selectedNotes)
                    exitSelectionMode()
                }
            }
        )
    }
}

/**
 * 首页「更多」弹框内容：视图 / 排序 / 时间 / 数据同步 / 批量删除（搜索已提为顶栏圆形按钮）。
 * 按钮与弹窗锚点由 WorkBuddyTopBar 统一提供。
 */
@Composable
private fun HomeMoreMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    isGalleryMode: Boolean,
    onSelectNotes: () -> Unit,
    onSelectGallery: () -> Unit,
    dateRangeBlock: () -> Unit,
    onSortChanged: () -> Unit,
    onBatchDelete: () -> Unit,
    onDataManager: () -> Unit,
) {
    // 排序二级列表：点「排序方式」后在当前弹窗内切换为排序选项。
    var showSort by remember { mutableStateOf(false) }
    AppPopupMenu(
        expanded = expanded,
        onDismissRequest = { onDismissRequest(); showSort = false },
        modifier = Modifier.width(200.dp),
        offset = DpOffset((-8).dp, 8.dp)
    ) {
        if (showSort) {
            // 二级：排序方式列表（带返回行）
            MoreMenuItem(
                text = stringResource(Res.string.home_sort),
                icon = Icons.Rounded.ArrowBack,
                onClick = { showSort = false }
            )
            SortListContent(onPick = {
                onDismissRequest()
                showSort = false
                onSortChanged()
            })
        } else {
            MoreMenuItem(
                text = stringResource(Res.string.home_view_list),
                icon = Icons.Rounded.ViewList,
                selected = !isGalleryMode,
                onClick = { onDismissRequest(); onSelectNotes() }
            )
            MoreMenuItem(
                text = stringResource(Res.string.home_view_gallery),
                icon = Icons.Rounded.GridView,
                selected = isGalleryMode,
                onClick = { onDismissRequest(); onSelectGallery() }
            )
            MoreMenuItem(
                text = stringResource(Res.string.home_sort),
                icon = Icons.Rounded.Sort,
                onClick = { showSort = true }
            )
            MoreMenuItem(
                text = stringResource(Res.string.date_range),
                icon = Icons.Rounded.CalendarMonth,
                onClick = { onDismissRequest(); dateRangeBlock() }
            )
            MoreMenuItem(
                text = stringResource(Res.string.home_data_sync),
                icon = Icons.Outlined.Storage,
                onClick = { onDismissRequest(); onDataManager() }
            )
            MoreMenuItem(
                text = stringResource(Res.string.batch_delete),
                icon = Icons.Rounded.Delete,
                onClick = { onDismissRequest(); onBatchDelete() }
            )
        }
    }
}

/**
 * 自定义菜单项：图标在文字左侧（区别于 Salt AppPopupMenuItem 的右侧图标），
 * 图标置于圆角小底托中并统一用 rounded 风格，选中项整体高亮。
 * 公开供 AI 页等复用。
 */
@Composable
fun MoreMenuItem(
    text: String,
    icon: ImageVector,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AppTheme.colors.subText.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppTheme.colors.text,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            color = AppTheme.colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        // 选中态：右侧小圆点指示，克制不抢眼
        if (selected) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.highlight)
            )
        }
    }
}

/** 排序方式二级列表：4 种排序，当前项高亮，点击即写入设置并回调刷新。 */
@Composable
private fun SortListContent(onPick: () -> Unit) {
    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val scope = rememberCoroutineScope()
    val options = listOf(
        SortTime.UPDATE_TIME_DESC to Res.string.update_time_desc,
        SortTime.UPDATE_TIME_ASC to Res.string.update_time_asc,
        SortTime.CREATE_TIME_DESC to Res.string.create_time_desc,
        SortTime.CREATE_TIME_ASC to Res.string.create_time_asc,
    )
    options.forEach { (value, labelRes) ->
        MoreMenuItem(
            text = stringResource(labelRes),
            icon = if (value == SortTime.UPDATE_TIME_DESC || value == SortTime.UPDATE_TIME_ASC) {
                Icons.Rounded.Update
            } else {
                Icons.Rounded.Event
            },
            selected = sortTime == value,
            onClick = {
                scope.launch {
                    SharedPreferencesUtils.updateSortTime(value)
                    onPick()
                }
            }
        )
    }
}

@Composable
fun GalleryItem(noteBean: NoteShowBean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(6.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppTheme.colors.subBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            val firstImage = noteBean.note.attachments.firstOrNull { it.type == Attachment.Type.IMAGE }
            if (firstImage != null) {
                AsyncImage(
                    model = File(firstImage.path),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                )
            }
            Text(
                text = noteBean.note.content,
                style = AppTheme.textStyles.main.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

private fun scrollToTop(
    coroutineScope: CoroutineScope,
    listState: LazyListState
) {
    coroutineScope.launch {
        delay(200)
        listState.scrollToItem(0)
    }
}

@Composable
private fun Toolbar(
    navController: NavHostController,
    dateRangeBlock: () -> Unit,
    onSortChanged: () -> Unit,
    onBatchDelete: () -> Unit
) {
    // 右上角只保留一个筛选图标，日期范围 / 排序 / 批量删除统一收进菜单。
    // 搜索按钮在调用处单独放到最右侧，AI / 数据管理已挪到标题下方的胶囊 tab。
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Outlined.FilterList,
                contentDescription = stringResource(Res.string.date_range),
                tint = AppTheme.colors.text
            )
        }
        AppPopupMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(210.dp),
            offset = DpOffset((-210).dp, 0.dp)
        ) {
            AppPopupMenuItem(
                onClick = {
                    expanded = false
                    dateRangeBlock()
                },
                text = stringResource(Res.string.date_range)
            )
            SortFilterMenuContent(onSortChanged = {
                expanded = false
                onSortChanged()
            })
            AppPopupMenuItem(
                onClick = {
                    expanded = false
                    onBatchDelete()
                },
                text = stringResource(Res.string.batch_delete)
            )
        }
    }
}

@Composable
fun SortFilterMenuContent(onSortChanged: () -> Unit = {}) {
    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val scope = rememberCoroutineScope()

    SortMenuItem(
        text = stringResource(Res.string.update_time_desc),
        selected = sortTime == SortTime.UPDATE_TIME_DESC,
        onClick = {
            scope.launch {
                SharedPreferencesUtils.updateSortTime(SortTime.UPDATE_TIME_DESC)
                onSortChanged()
            }
        }
    )
    SortMenuItem(
        text = stringResource(Res.string.update_time_asc),
        selected = sortTime == SortTime.UPDATE_TIME_ASC,
        onClick = {
            scope.launch {
                SharedPreferencesUtils.updateSortTime(SortTime.UPDATE_TIME_ASC)
                onSortChanged()
            }
        }
    )
    SortMenuItem(
        text = stringResource(Res.string.create_time_desc),
        selected = sortTime == SortTime.CREATE_TIME_DESC,
        onClick = {
            scope.launch {
                SharedPreferencesUtils.updateSortTime(SortTime.CREATE_TIME_DESC)
                onSortChanged()
            }
        }
    )
    SortMenuItem(
        text = stringResource(Res.string.create_time_asc),
        selected = sortTime == SortTime.CREATE_TIME_ASC,
        onClick = {
            scope.launch {
                SharedPreferencesUtils.updateSortTime(SortTime.CREATE_TIME_ASC)
                onSortChanged()
            }
        }
    )
}

@Composable
fun SortMenuItem(text: String, selected: Boolean, onClick: () -> Unit) {
    AppPopupMenuItem(
        onClick = onClick,
        selected = selected,
        text = text
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernDateRangePicker(
    onDismissRequest: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var startYear by remember { mutableIntStateOf(LocalDate.now().year) }
    var startMonth by remember { mutableIntStateOf(LocalDate.now().monthValue) }
    var startDay by remember { mutableIntStateOf(LocalDate.now().dayOfMonth) }

    var endYear by remember { mutableIntStateOf(LocalDate.now().year) }
    var endMonth by remember { mutableIntStateOf(LocalDate.now().monthValue) }
    var endDay by remember { mutableIntStateOf(LocalDate.now().dayOfMonth) }

    var selectingStartDate by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = AppTheme.colors.background,
        dragHandle = { AppDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // 顶部只保留标题与「确定」，不再放「取消」文字按钮；
            // 关闭统一由点击遮罩或下滑弹框完成。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.date_range),
                    style = AppTheme.textStyles.main.copy(fontWeight = FontWeight.Bold)
                )
                AppTextButton(
                    onClick = {
                        val start = LocalDate.of(startYear, startMonth, startDay)
                            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val end = LocalDate.of(endYear, endMonth, endDay)
                            .atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        onConfirm(start, end)
                    },
                    text = stringResource(Res.string.confirm),
                    textColor = AppTheme.colors.highlight,
                    backgroundColor = Color.Transparent
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.colors.subBackground)
                    .padding(4.dp)
            ) {
                val tabModifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { selectingStartDate = !selectingStartDate }
                    .padding(vertical = 8.dp)

                Box(
                    modifier = tabModifier.then(
                        if (selectingStartDate) Modifier.background(AppTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$startYear-$startMonth-$startDay",
                        style = AppTheme.textStyles.main.copy(
                            fontSize = 14.sp,
                            fontWeight = if (selectingStartDate) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }

                Box(
                    modifier = tabModifier.then(
                        if (!selectingStartDate) Modifier.background(AppTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$endYear-$endMonth-$endDay",
                        style = AppTheme.textStyles.main.copy(
                            fontSize = 14.sp,
                            fontWeight = if (!selectingStartDate) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (selectingStartDate) {
                WheelDatePicker(
                    year = startYear,
                    month = startMonth,
                    day = startDay,
                    onYearChange = { startYear = it },
                    onMonthChange = { startMonth = it },
                    onDayChange = { startDay = it }
                )
            } else {
                WheelDatePicker(
                    year = endYear,
                    month = endMonth,
                    day = endDay,
                    onYearChange = { endYear = it },
                    onMonthChange = { endMonth = it },
                    onDayChange = { endDay = it }
                )
            }
        }
    }
}

@Composable
fun WheelDatePicker(
    year: Int,
    month: Int,
    day: Int,
    onYearChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    onDayChange: (Int) -> Unit
) {
    val currentYear = LocalDate.now().year
    val years = remember { (currentYear - 20..currentYear + 5).toList() }
    val months = remember { (1..12).toList() }
    val days = remember(year, month) {
        val daysInMonth = java.time.YearMonth.of(year, month).lengthOfMonth()
        (1..daysInMonth).toList()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.weight(1f)) {
            WheelPicker<Int>(items = years, initialItem = year, onItemSelected = onYearChange)
        }
        Box(modifier = Modifier.weight(1f)) {
            WheelPicker<Int>(items = months, initialItem = month, onItemSelected = onMonthChange)
        }
        Box(modifier = Modifier.weight(1f)) {
            WheelPicker<Int>(items = days, initialItem = day, onItemSelected = onDayChange)
        }
    }
}

@Composable
fun <T> WheelPicker(
    items: List<T>,
    initialItem: T,
    onItemSelected: (T) -> Unit
) {
    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = items.indexOf(initialItem).coerceAtLeast(0)
    )

    LaunchedEffect(lazyListState.isScrollInProgress) {
        if (!lazyListState.isScrollInProgress) {
            val centerIndex = lazyListState.firstVisibleItemIndex
            if (centerIndex < items.size) {
                onItemSelected(items[centerIndex])
                lazyListState.animateScrollToItem(centerIndex)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(AppTheme.colors.highlight.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
        )

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            // 顶部 80dp 让首项落在中间高亮框；底部留 (视口 - 单项) = 160dp，
            // 否则末尾项（如 12 月、31 日、最远年份）无法滚动到高亮框，导致选不到。
            contentPadding = PaddingValues(top = 80.dp, bottom = 160.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(items.size) { index ->
                val item = items[index]
                val isSelected by remember { derivedStateOf { lazyListState.firstVisibleItemIndex == index } }
                Text(
                    text = item.toString(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    textAlign = TextAlign.Center,
                    style = AppTheme.textStyles.main.copy(
                        fontSize = 18.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) AppTheme.colors.text else AppTheme.colors.subText
                    )
                )
            }
        }
    }
}

/** 桌面中栏标签过滤条：当前过滤标签 + 条数 + 清除按钮。 */
@Composable
private fun DesktopFilterBar(filterTag: String, count: Int, onClear: () -> Unit) {
    val palette = LocalAppPalette.current
    val label = when (filterTag) {
        COLLECTED_KEY -> stringResource(Res.string.nav_favorite)
        NO_TAG_KEY -> stringResource(Res.string.no_tag)
        else -> "#${filterTag.removePrefix("#")}"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(palette.soft)
                .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = count.toString(),
                fontSize = 12.sp,
                color = AppTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.clear),
                    tint = palette.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * 桌面笔记卡片外壳（阶段 2）：在不改 NoteCard 本体的前提下叠加
 * 选中/多选高亮、悬停操作条（收藏/编辑/复制/删除）、右键菜单
 * （打开/收藏/复制/删除）、Ctrl/Shift 多选拦截、横向拖拽打标。
 * 指针处理走 Initial pass：修饰键点击与右键在此消费，不触发卡片点击；
 * 普通点击不消费，仍由 NoteCard 的 combinedClickable 触发打开；
 * 横向拖动超过 slop 后才消费移动事件，纵向滚动不受影响。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DesktopNoteCardChrome(
    noteBean: NoteShowBean,
    interactions: DesktopNoteInteractions,
    orderedIds: List<Long>,
    onToggleCollect: () -> Unit,
    onDeleteRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val noteId = noteBean.note.noteId
    val palette = LocalAppPalette.current
    val isOpen = interactions.selectedNoteId == noteId
    val isMultiSelected = noteId in interactions.multiSelectedIds
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(Offset.Zero) }
    // 卡片在根坐标系的位置（拖拽浮标/落点命中用）；不参与组合读取，避免重组
    val rootPosition = remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .hoverable(hoverSource)
            .onGloballyPositioned { rootPosition.value = it.positionInRoot() }
            .pointerInput(noteId, orderedIds) {
                val slop = viewConfiguration.touchSlop
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Initial)
                        if (down.type != PointerEventType.Press) continue
                        val change = down.changes.firstOrNull() ?: continue
                        val button = down.appPointerButton()
                        when {
                            button == AppPointerButton.Secondary -> {
                                change.consume()
                                menuOffset = change.position
                                menuExpanded = true
                            }
                            button != null && button != AppPointerButton.Primary -> Unit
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
                                // 消费后续抬起，避免卡片点击误触发
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                    if (event.type == PointerEventType.Release ||
                                        event.changes.none { it.pressed }
                                    ) break
                                }
                            }
                            else -> {
                                // 普通按下：跟踪横向拖拽（拖到左栏标签打标）。
                                // 未达 slop 或纵向为主时不消费，滚动/点击照常。
                                val start = change.position
                                var dragging = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val move = event.changes.firstOrNull { it.id == change.id }
                                            ?: break
                                        when (event.type) {
                                            PointerEventType.Move -> {
                                                val delta = move.position - start
                                                if (!dragging &&
                                                    delta.getDistance() > slop &&
                                                    abs(delta.x) > abs(delta.y)
                                                ) {
                                                    dragging = true
                                                    val ids = if (noteId in interactions.multiSelectedIds) {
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

        // 选中高亮：与 NoteCard 内边距（横 16 / 纵 6、圆角 20）对齐的描边层
        if (isOpen || isMultiSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(
                        if (isMultiSelected) palette.primary.copy(alpha = 0.06f)
                        else Color.Transparent,
                        RoundedCornerShape(20.dp)
                    )
                    .border(
                        width = 2.dp,
                        color = if (isMultiSelected) palette.primary
                        else palette.primary.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(20.dp)
                    )
            )
        }
        if (isMultiSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 24.dp, top = 14.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(palette.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoneAll,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        // 悬停操作条：收藏 / 编辑 / 复制 / 删除，浮现在卡片右上角
        AnimatedVisibility(
            visible = hovered && !interactions.isDragging,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AppTheme.colors.popup)
                    .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(50))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HoverActionButton(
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
                HoverActionButton(
                    icon = Icons.Outlined.Edit,
                    label = stringResource(Res.string.edit),
                    onClick = {
                        interactions.handleCardClick(noteId, false, false, orderedIds)
                    },
                )
                HoverActionButton(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(Res.string.copy),
                    onClick = { copy(noteBean.note) },
                )
                HoverActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(Res.string.delete),
                    tint = Color(0xFFD34242),
                    onClick = onDeleteRequest,
                )
            }
        }

        // 右键菜单锚点：定位到右键点击处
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
            AppPopupMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.width(190.dp),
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
                        if (noteBean.note.isCollected) Res.string.note_uncollect
                        else Res.string.note_collect
                    ),
                    iconPainter = rememberVectorPainter(
                        if (noteBean.note.isCollected) Icons.Filled.Star
                        else Icons.Outlined.StarBorder
                    ),
                )
                AppPopupMenuItem(
                    onClick = {
                        menuExpanded = false
                        copy(noteBean.note)
                    },
                    text = stringResource(Res.string.copy),
                    iconPainter = rememberVectorPainter(Icons.Outlined.ContentCopy),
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
            }
        }
    }
}

@Composable
private fun HoverActionButton(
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
