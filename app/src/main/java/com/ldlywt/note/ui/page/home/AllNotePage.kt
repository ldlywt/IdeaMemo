package com.ldlywt.note.ui.page.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.glassSurface
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.GlassBouncySpring
import com.ldlywt.note.component.GlassOffsetSpring
import com.ldlywt.note.component.GlassSizeSpring
import com.ldlywt.note.component.GlassSpring
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ui.page.input.ChatInputDialog
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.ui.glass.GlassTheme
import com.ldlywt.note.ui.glass.kit.TextButton
import com.ldlywt.note.ui.glass.kit.PopupMenu
import com.ldlywt.note.ui.glass.kit.PopupMenuItem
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
    externalShowInputDialog: Boolean = false,
    onExternalShowInputDialogChange: (Boolean) -> Unit = {},
    externalShareDraft: String? = null,
    onExternalShareDraftConsumed: () -> Unit = {}
) {
    val noteState: NoteState = LocalMemosState.current
    val memosViewModel = LocalMemosViewModel.current
    var parentNoteForComment by rememberSaveable { mutableStateOf<NoteShowBean?>(null) }
    var showDateRangePicker by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var isGalleryMode by rememberSaveable { mutableStateOf(false) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }

    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val autoLink by SettingsPreferences.autoLinkEnabled.collectAsState(true)
    val showCommentCard by SettingsPreferences.showCommentCard.collectAsState(true)
    var lastScrolledSortTime by rememberSaveable { mutableStateOf<SortTime?>(null) }

    // 首页展示的笔记：关闭开关时过滤掉作为评论的独立笔记（parentNoteId != null）
    val displayNotes = remember(noteState.notes, showCommentCard) {
        if (showCommentCard) {
            noteState.notes
        } else {
            noteState.notes.filter { it.note.parentNoteId == null }
        }
    }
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

    BackHandler(enabled = selectionMode) {
        exitSelectionMode()
    }

    LaunchedEffect(sortTime, noteState.notes) {
        if (lastScrolledSortTime != sortTime) {
            scrollToTop(coroutineScope, listState)
            if (noteState.notes.isNotEmpty()) {
                lastScrolledSortTime = sortTime
            }
        }
    }

    // 状态管理：控制背景遮罩
    var isInputActive by remember { mutableStateOf(false) }

    // 首页上下滚动时渐隐/渐显顶部栏与底部输入框：
    // 手指向上滑（available.y < 0）渐隐隐藏，手指向下滑（available.y > 0）渐显恢复。
    val chromeVisibleState = remember { mutableStateOf(true) }
    val scrollAccumulator = remember { mutableFloatStateOf(0f) }
    // 0..1 连续进度：上滑收缩玻璃栏、下滑展开，交给 spring 平滑
    val chromeProgress = remember { mutableFloatStateOf(1f) }
    val scrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy == 0f) return Offset.Zero
                // 正在输入或批量选择时保持工具栏常驻，避免误隐藏
                if (isInputActive || selectionMode) {
                    chromeVisibleState.value = true
                    scrollAccumulator.floatValue = 0f
                    chromeProgress.floatValue = 1f
                    return Offset.Zero
                }
                chromeProgress.floatValue =
                    (chromeProgress.floatValue - dy / 320f).coerceIn(0f, 1f)
                val acc = scrollAccumulator.floatValue + dy
                scrollAccumulator.floatValue = acc
                val threshold = 16f
                if (acc < -threshold) {
                    chromeVisibleState.value = false
                    scrollAccumulator.floatValue = 0f
                } else if (acc > threshold) {
                    chromeVisibleState.value = true
                    scrollAccumulator.floatValue = 0f
                }
                return Offset.Zero
            }
        }
    }
    val showChrome = chromeVisibleState.value || isInputActive || selectionMode
    val animatedChromeProgress by animateFloatAsState(
        targetValue = if (showChrome) chromeProgress.floatValue else 0f,
        animationSpec = GlassSpring,
        label = "chromeGlassProgress",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        RYScaffold(
            navController = null,
            topBarVisible = showChrome,
            glassProgress = animatedChromeProgress,
            navigationIcon = {
                // 圆形浅色背景的菜单按钮，贴合参考图风格
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(40.dp)
                        .glassSurface(CircleShape, strength = 0.9f)
                        .clickable(onClick = onOpenDrawer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Menu",
                        tint = GlassTheme.colors.text,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            titleContent = {
                if (selectionMode) {
                    Text(
                        text = stringResource(R.string.selected_count, selectedIds.size),
                        style = GlassTheme.textStyles.main.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                } else {
                    Text(
                        text = stringResource(R.string.home_all_notes),
                        style = GlassTheme.textStyles.main.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            },
            actions = {
                if (selectionMode) {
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
                            contentDescription = stringResource(R.string.select_all),
                            tint = GlassTheme.colors.text
                        )
                    }
                    IconButton(
                        enabled = selectedIds.isNotEmpty(),
                        onClick = { showBatchDeleteConfirm = true }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = if (selectedIds.isNotEmpty()) GlassTheme.colors.text else GlassTheme.colors.subText
                        )
                    }
                    IconButton(onClick = { exitSelectionMode() }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = GlassTheme.colors.text
                        )
                    }
                } else {
                    // 搜索：圆形浅色背景按钮
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .glassSurface(CircleShape, strength = 0.9f)
                            .clickable {
                                navController.navigate(Screen.Search) {
                                    launchSingleTop = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.search_hint),
                            tint = GlassTheme.colors.text,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    // 更多：黑色圆形按钮 + 带图标的浮动菜单
                    HomeMoreMenu(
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
                        }
                    )
                }
            },
            content = {
                Box(modifier = Modifier.fillMaxSize().nestedScroll(scrollConnection)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = showChrome,
                            enter = fadeIn(GlassSpring) + expandVertically(expandFrom = Alignment.Top, animationSpec = GlassSizeSpring),
                            exit = fadeOut(GlassSpring) + shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = GlassSizeSpring),
                        ) {
                            HomeQuickTabs(
                                onStatistics = {
                                    navController.navigate(Screen.Statistics) {
                                        launchSingleTop = true
                                    }
                                },
                                onAiSummary = {
                                    coroutineScope.launch {
                                        val isPro = SharedPreferencesUtils.proActivated.first()
                                        val target = if (isPro) Screen.AiSummary else Screen.DonatePage
                                        navController.navigate(target) { launchSingleTop = true }
                                    }
                                },
                                onDataManager = {
                                    navController.navigate(Screen.DataManager) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (isGalleryMode) {
                                val galleryNotes = remember(noteState.notes, showCommentCard) {
                                    displayNotes.filter { note ->
                                        note.note.attachments.any { it.type == Attachment.Type.IMAGE }
                                    }
                                }
                                if (galleryNotes.isEmpty()) {
                                    EmptyComponent(text = stringResource(R.string.gallery_empty_hint))
                                } else {
                                    LazyVerticalStaggeredGrid(
                                        columns = StaggeredGridCells.Fixed(2),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        items(galleryNotes, key = { it.note.noteId }) { noteBean ->
                                            GalleryItem(noteBean) {
                                                navController.navigate(Screen.MemoPreview(noteBean.note.noteId))
                                            }
                                        }
                                        item {
                                            Spacer(modifier = Modifier.height(100.dp))
                                        }
                                    }
                                }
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

                                        Box(
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = GlassSpring,
                                                placementSpec = GlassOffsetSpring,
                                                fadeOutSpec = GlassSpring,
                                            )
                                        ) {
                                        NoteCard(
                                            noteShowBean = noteBean,
                                            navHostController = navController,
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
                                            autoLink = autoLink
                                        )
                                        }
                                    }
                                    item {
                                        Spacer(modifier = Modifier.height(100.dp))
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
        // 随首页上下滚动渐隐/渐显，与顶部栏保持同步；输入活跃时始终常驻
        AnimatedVisibility(
            visible = showChrome,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(GlassSpring) + slideInVertically(animationSpec = GlassOffsetSpring) { it / 4 },
            exit = fadeOut(GlassSpring) + slideOutVertically(animationSpec = GlassOffsetSpring) { it / 4 },
        ) {
            ChatInputDialog(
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

    if (showBatchDeleteConfirm) {
        val selectedNotes = noteState.notes.filter { selectedIds.contains(it.note.noteId) }
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.delete_selected_title),
            content = stringResource(R.string.delete_selected_message, selectedNotes.size),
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

/** 右上角黑色「更多」圆形按钮，点击弹出浮动菜单（视图 / 排序 / 时间 / 批量删除）。 */
@Composable
private fun HomeMoreMenu(
    isGalleryMode: Boolean,
    onSelectNotes: () -> Unit,
    onSelectGallery: () -> Unit,
    dateRangeBlock: () -> Unit,
    onSortChanged: () -> Unit,
    onBatchDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    // 排序二级列表：点「排序方式」后在当前弹窗内切换为排序选项。
    var showSort by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF1C1C1E))
                .clickable { expanded = true; showSort = false },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(R.string.more),
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        PopupMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false; showSort = false },
            modifier = Modifier.width(200.dp),
            offset = DpOffset((-8).dp, 8.dp)
        ) {
            if (showSort) {
                // 二级：排序方式列表（带返回行）
                MoreMenuItem(
                    text = stringResource(R.string.home_sort),
                    icon = Icons.Rounded.ArrowBack,
                    onClick = { showSort = false }
                )
                SortListContent(onPick = {
                    expanded = false
                    showSort = false
                    onSortChanged()
                })
            } else {
                MoreMenuItem(
                    text = stringResource(R.string.home_view_list),
                    icon = Icons.Rounded.ViewList,
                    selected = !isGalleryMode,
                    onClick = { expanded = false; onSelectNotes() }
                )
                MoreMenuItem(
                    text = stringResource(R.string.home_view_gallery),
                    icon = Icons.Rounded.GridView,
                    selected = isGalleryMode,
                    onClick = { expanded = false; onSelectGallery() }
                )
                MoreMenuItem(
                    text = stringResource(R.string.home_sort),
                    icon = Icons.Rounded.Sort,
                    onClick = { showSort = true }
                )
                MoreMenuItem(
                    text = stringResource(R.string.date_range),
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = { expanded = false; dateRangeBlock() }
                )
                MoreMenuItem(
                    text = stringResource(R.string.batch_delete),
                    icon = Icons.Rounded.Delete,
                    onClick = { expanded = false; onBatchDelete() }
                )
            }
        }
    }
}

/**
 * 自定义菜单项：图标在文字左侧（区别于 Salt PopupMenuItem 的右侧图标），
 * 图标置于圆角小底托中并统一用 rounded 风格，选中项整体高亮。
 */
@Composable
private fun MoreMenuItem(
    text: String,
    icon: ImageVector,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (selected) GlassTheme.colors.highlight.copy(alpha = 0.12f) else Color.Unspecified)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (selected) GlassTheme.colors.highlight.copy(alpha = 0.20f)
                    else GlassTheme.colors.subText.copy(alpha = 0.10f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) GlassTheme.colors.highlight else GlassTheme.colors.text,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            color = if (selected) GlassTheme.colors.highlight else GlassTheme.colors.text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** 排序方式二级列表：4 种排序，当前项高亮，点击即写入设置并回调刷新。 */
@Composable
private fun SortListContent(onPick: () -> Unit) {
    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val scope = rememberCoroutineScope()
    val options = listOf(
        SortTime.UPDATE_TIME_DESC to R.string.update_time_desc,
        SortTime.UPDATE_TIME_ASC to R.string.update_time_asc,
        SortTime.CREATE_TIME_DESC to R.string.create_time_desc,
        SortTime.CREATE_TIME_ASC to R.string.create_time_asc,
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

/** 标题下方的三个胶囊入口：统计 / AI / 数据。 */
@Composable
private fun HomeQuickTabs(
    onStatistics: () -> Unit,
    onAiSummary: () -> Unit,
    onDataManager: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickPill(
            text = stringResource(R.string.home_tab_statistics),
            icon = null,
            vectorIcon = Icons.Outlined.BarChart,
            onClick = onStatistics,
            modifier = Modifier.weight(1f)
        )
        QuickPill(
            text = stringResource(R.string.home_tab_ai),
            icon = null,
            vectorIcon = Icons.Outlined.AutoAwesome,
            onClick = onAiSummary,
            modifier = Modifier.weight(1f)
        )
        QuickPill(
            text = stringResource(R.string.home_tab_data),
            icon = painterResource(R.drawable.ic_database),
            onClick = onDataManager,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickPill(
    text: String,
    icon: Painter?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    vectorIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = GlassBouncySpring,
        label = "quickPillPress",
    )
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .glassSurface(RoundedCornerShape(50), strength = 0.9f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (vectorIcon != null) {
            Icon(
                imageVector = vectorIcon,
                contentDescription = null,
                tint = GlassTheme.colors.highlight,
                modifier = Modifier.size(20.dp)
            )
        } else if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = GlassTheme.colors.highlight,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = GlassTheme.colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GalleryItem(noteBean: NoteShowBean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(6.dp)
            .glassSurface(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
            }
            Text(
                text = noteBean.note.content,
                style = GlassTheme.textStyles.main.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(10.dp)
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
                contentDescription = stringResource(R.string.date_range),
                tint = GlassTheme.colors.text
            )
        }
        PopupMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(210.dp),
            offset = DpOffset((-210).dp, 0.dp)
        ) {
            PopupMenuItem(
                onClick = {
                    expanded = false
                    dateRangeBlock()
                },
                text = stringResource(R.string.date_range)
            )
            SortFilterMenuContent(onSortChanged = {
                expanded = false
                onSortChanged()
            })
            PopupMenuItem(
                onClick = {
                    expanded = false
                    onBatchDelete()
                },
                text = stringResource(R.string.batch_delete)
            )
        }
    }
}

@Composable
fun SortFilterMenuContent(onSortChanged: () -> Unit = {}) {
    val sortTime by SharedPreferencesUtils.sortTime.collectAsState(SortTime.UPDATE_TIME_DESC)
    val scope = rememberCoroutineScope()

    SortMenuItem(
        text = stringResource(R.string.update_time_desc),
        selected = sortTime == SortTime.UPDATE_TIME_DESC,
        onClick = {
            scope.launch {
                SharedPreferencesUtils.updateSortTime(SortTime.UPDATE_TIME_DESC)
                onSortChanged()
            }
        }
    )
    SortMenuItem(
        text = stringResource(R.string.update_time_asc),
        selected = sortTime == SortTime.UPDATE_TIME_ASC,
        onClick = {
            scope.launch {
                SharedPreferencesUtils.updateSortTime(SortTime.UPDATE_TIME_ASC)
                onSortChanged()
            }
        }
    )
    SortMenuItem(
        text = stringResource(R.string.create_time_desc),
        selected = sortTime == SortTime.CREATE_TIME_DESC,
        onClick = {
            scope.launch {
                SharedPreferencesUtils.updateSortTime(SortTime.CREATE_TIME_DESC)
                onSortChanged()
            }
        }
    )
    SortMenuItem(
        text = stringResource(R.string.create_time_asc),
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
    PopupMenuItem(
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
        containerColor = GlassTheme.colors.background,
        dragHandle = { SaltDragHandle() }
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
                    text = stringResource(R.string.date_range),
                    style = GlassTheme.textStyles.main.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(
                    onClick = {
                        val start = LocalDate.of(startYear, startMonth, startDay)
                            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val end = LocalDate.of(endYear, endMonth, endDay)
                            .atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        onConfirm(start, end)
                    },
                    text = stringResource(R.string.confirm),
                    textColor = GlassTheme.colors.highlight,
                    backgroundColor = Color.Transparent
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .glassSurface(RoundedCornerShape(14.dp), strength = 0.9f)
                    .padding(4.dp)
            ) {
                val tabModifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { selectingStartDate = !selectingStartDate }
                    .padding(vertical = 8.dp)

                Box(
                    modifier = tabModifier.then(
                        if (selectingStartDate) Modifier.background(GlassTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$startYear-$startMonth-$startDay",
                        style = GlassTheme.textStyles.main.copy(
                            fontSize = 14.sp,
                            fontWeight = if (selectingStartDate) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }

                Box(
                    modifier = tabModifier.then(
                        if (!selectingStartDate) Modifier.background(GlassTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$endYear-$endMonth-$endDay",
                        style = GlassTheme.textStyles.main.copy(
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
                .background(GlassTheme.colors.highlight.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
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
                    style = GlassTheme.textStyles.main.copy(
                        fontSize = 18.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) GlassTheme.colors.text else GlassTheme.colors.subText
                    )
                )
            }
        }
    }
}
