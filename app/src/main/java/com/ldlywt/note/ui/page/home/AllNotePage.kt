package com.ldlywt.note.ui.page.home

import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.ldlywt.note.component.DrawerMenuButton
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ui.page.input.ChatInputDialog
import com.ldlywt.note.ui.page.data.SyncViewModel
import com.ldlywt.note.ui.page.main.WorkBuddyTopBar
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.NoteListSkeleton
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.MotionFeedbackCenter
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllNotePage(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    onSelectTab: (Int) -> Unit = {},
    externalShowInputDialog: Boolean = false,
    onExternalShowInputDialogChange: (Boolean) -> Unit = {},
    externalShareDraft: String? = null,
    onExternalShareDraftConsumed: () -> Unit = {}
) {
    val tokens = LocalDensityTokens.current
    val palette = com.ldlywt.note.ui.theme.LocalAppPalette.current
    val noteState: NoteState = LocalMemosState.current
    val memosViewModel = LocalMemosViewModel.current
    // 云朵同步角标状态（引擎单例，启动自动拉取/冲突都会实时反映到顶栏）
    val syncViewModel: SyncViewModel = hiltViewModel()
    val syncState by syncViewModel.syncState.collectAsState()
    var parentNoteForComment by rememberSaveable { mutableStateOf<NoteShowBean?>(null) }
    var showDateRangePicker by rememberSaveable { mutableStateOf(false) }
    // 滚动位置必须 saveable：进详情页 / 切 AI 分段后本页 composition 会被销毁，
    // 普通 remember 会丢位置，返回时跳回顶部。LazyListState.Saver 随导航返回栈恢复。
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val galleryState = rememberSaveable(saver = LazyStaggeredGridState.Saver) { LazyStaggeredGridState() }
    val coroutineScope = rememberCoroutineScope()
    val motionHaptics = rememberMotionHaptics()
    // 首屏骨架：笔记流未到前显示卡片骨架微光，700ms 后仍空则落空状态
    var showInitialSkeleton by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(700)
        showInitialSkeleton = false
    }
    var isPullRefreshing by remember { mutableStateOf(false) }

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
            navController = null,
            // 常规状态：参考图风格顶栏（菜单 + 笔记/AI 分段胶囊 + 更多）；
            // 批量选择状态：保留紧凑顶栏展示已选数量与操作按钮。
            customTopBar = if (selectionMode) null else ({
                WorkBuddyTopBar(
                    selectedTab = 1,
                    onOpenDrawer = onOpenDrawer,
                    onSelectTab = onSelectTab,
                    onSearch = {
                        navController.navigate(Screen.Search) {
                            launchSingleTop = true
                        }
                    },
                    syncState = syncState,
                    onSyncClick = {
                        // 桌面端数据同步是薪火计划权益：未开启时改跳薪火计划页
                        coroutineScope.launch {
                            if (SharedPreferencesUtils.proActivated.first()) {
                                navController.navigate(Screen.SyncSettings) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.DonatePage) {
                                    launchSingleTop = true
                                }
                            }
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
            navigationIcon = if (selectionMode) ({ DrawerMenuButton(onClick = onOpenDrawer) }) else null,
            titleContent = if (selectionMode) ({
                Text(
                    text = stringResource(R.string.selected_count, selectedIds.size),
                    style = SaltTheme.textStyles.main.copy(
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
                        contentDescription = stringResource(R.string.select_all),
                        tint = SaltTheme.colors.text
                    )
                }
                IconButton(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { showBatchDeleteConfirm = true }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = if (selectedIds.isNotEmpty()) SaltTheme.colors.text else SaltTheme.colors.subText
                    )
                }
                IconButton(onClick = { exitSelectionMode() }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cancel),
                        tint = SaltTheme.colors.text
                    )
                }
            }) else null,
            content = {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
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
                                        state = galleryState,
                                        columns = StaggeredGridCells.Fixed(2),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = tokens.spaceS)
                                    ) {
                                        items(galleryNotes, key = { it.note.noteId }) { noteBean ->
                                            // 瀑布流只淡入不位移，防错位跳动
                                            Box(
                                                modifier = Modifier
                                                    .motionEnter(kind = MotionEnterKind.Fade, durationMs = Motion.Card)
                                            ) {
                                            GalleryItem(noteBean) {
                                                navController.navigate(Screen.MemoPreview(noteBean.note.noteId))
                                            }
                                            }
                                        }
                                        item {
                                            Spacer(modifier = Modifier.height(84.dp))
                                        }
                                    }
                                }
                            } else if (displayNotes.isEmpty() && showInitialSkeleton) {
                                NoteListSkeleton(
                                    modifier = Modifier.fillMaxSize(),
                                    baseColor = palette.track.copy(alpha = 0.65f),
                                    highlightColor = palette.soft,
                                    cardColor = if (palette.isDark) Color(0xFF202020) else Color(0xFFF5F5F5),
                                )
                            } else {
                                // 下拉刷新：指示器跟手旋转、松手回弹；已配同步则真拉取
                                PullToRefreshBox(
                                    isRefreshing = isPullRefreshing,
                                    onRefresh = {
                                        motionHaptics.light()
                                        coroutineScope.launch {
                                            isPullRefreshing = true
                                            if (SharedPreferencesUtils.proActivated.first() &&
                                                syncState !is com.ldlywt.note.backup.SyncState.NotConfigured
                                            ) {
                                                syncViewModel.pullNow()
                                                while (syncViewModel.syncState.value is
                                                    com.ldlywt.note.backup.SyncState.Syncing
                                                ) {
                                                    kotlinx.coroutines.delay(120)
                                                }
                                            } else {
                                                kotlinx.coroutines.delay(600)
                                            }
                                            isPullRefreshing = false
                                            motionHaptics.light()
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(
                                        count = displayNotes.size,
                                        key = { index -> displayNotes[index].note.noteId }
                                    ) { index ->
                                        val noteBean = displayNotes[index]
                                        // 删除滑出塌陷 + 下方弹簧补位 350ms；筛选重排位移同规格
                                        Box(
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = tween(Motion.Card, easing = Motion.StandardEasing),
                                                placementSpec = Motion.cardSpring(),
                                                fadeOutSpec = tween(Motion.Delete, easing = Motion.ExitEasing),
                                            )
                                        ) {
                                        NoteCard(
                                            enterIndex = if (index < Motion.StaggerMax) index else -1,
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
                                        Spacer(modifier = Modifier.height(84.dp))
                                    }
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

    if (showBatchDeleteConfirm) {
        val selectedNotes = noteState.notes.filter { selectedIds.contains(it.note.noteId) }
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.delete_selected_title),
            content = stringResource(R.string.delete_selected_message, selectedNotes.size),
            onDismissRequest = { showBatchDeleteConfirm = false },
            onConfirmRequest = {
                showBatchDeleteConfirm = false
                motionHaptics.medium()
                coroutineScope.launch {
                    memosViewModel.moveNotesToTrash(selectedNotes)
                    MotionFeedbackCenter.showUndo(selectedNotes.map { it.note })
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
@OptIn(UnstableSaltApi::class)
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
    PopupMenu(
        expanded = expanded,
        onDismissRequest = { onDismissRequest(); showSort = false },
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
                onDismissRequest()
                showSort = false
                onSortChanged()
            })
        } else {
            MoreMenuItem(
                text = stringResource(R.string.home_view_list),
                icon = Icons.Rounded.ViewList,
                selected = !isGalleryMode,
                onClick = { onDismissRequest(); onSelectNotes() }
            )
            MoreMenuItem(
                text = stringResource(R.string.home_view_gallery),
                icon = Icons.Rounded.GridView,
                selected = isGalleryMode,
                onClick = { onDismissRequest(); onSelectGallery() }
            )
            MoreMenuItem(
                text = stringResource(R.string.home_sort),
                icon = Icons.Rounded.Sort,
                onClick = { showSort = true }
            )
            MoreMenuItem(
                text = stringResource(R.string.date_range),
                icon = Icons.Rounded.CalendarMonth,
                onClick = { onDismissRequest(); dateRangeBlock() }
            )
            MoreMenuItem(
                text = stringResource(R.string.home_data_sync),
                icon = Icons.Outlined.Storage,
                onClick = { onDismissRequest(); onDataManager() }
            )
            MoreMenuItem(
                text = stringResource(R.string.batch_delete),
                icon = Icons.Rounded.Delete,
                onClick = { onDismissRequest(); onBatchDelete() }
            )
        }
    }
}

/**
 * 自定义菜单项：图标在文字左侧（区别于 Salt PopupMenuItem 的右侧图标），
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
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceM, vertical = tokens.sectionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(tokens.pickerDot)
                .clip(RoundedCornerShape(8.dp))
                .background(SaltTheme.colors.subText.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(tokens.iconGlyph - 3.dp)
            )
        }
        Spacer(modifier = Modifier.width(tokens.spaceM))
        Text(
            text = text,
            color = SaltTheme.colors.text,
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
                    .background(SaltTheme.colors.highlight)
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

@Composable
fun GalleryItem(noteBean: NoteShowBean, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    Card(
        modifier = Modifier
            .padding(tokens.spaceS - 2.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(tokens.groupCardCorner - 4.dp),
        colors = CardDefaults.cardColors(containerColor = SaltTheme.colors.subBackground),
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
                        .clip(RoundedCornerShape(topStart = tokens.groupCardCorner - 4.dp, topEnd = tokens.groupCardCorner - 4.dp))
                )
            }
            Text(
                text = noteBean.note.content,
                style = SaltTheme.textStyles.main.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(tokens.spaceM)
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

@OptIn(UnstableSaltApi::class)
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
                tint = SaltTheme.colors.text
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

@OptIn(UnstableSaltApi::class)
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
    val tokens = LocalDensityTokens.current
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
        containerColor = SaltTheme.colors.background,
        dragHandle = { SaltDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = tokens.space3Xl)
        ) {
            // 顶部只保留标题与「确定」，不再放「取消」文字按钮；
            // 关闭统一由点击遮罩或下滑弹框完成。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.spaceL),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.date_range),
                    style = SaltTheme.textStyles.main.copy(fontWeight = FontWeight.Bold)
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
                    textColor = SaltTheme.colors.highlight,
                    backgroundColor = Color.Transparent
                )
            }

            Spacer(modifier = Modifier.height(tokens.spaceL))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = tokens.spaceL)
                    .clip(RoundedCornerShape(tokens.iconBoxCorner))
                    .background(SaltTheme.colors.subBackground)
                    .padding(tokens.spaceXs)
            ) {
                val tabModifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { selectingStartDate = !selectingStartDate }
                    .padding(vertical = tokens.spaceS)

                Box(
                    modifier = tabModifier.then(
                        if (selectingStartDate) Modifier.background(SaltTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$startYear-$startMonth-$startDay",
                        style = SaltTheme.textStyles.main.copy(
                            fontSize = 14.sp,
                            fontWeight = if (selectingStartDate) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }

                Box(
                    modifier = tabModifier.then(
                        if (!selectingStartDate) Modifier.background(SaltTheme.colors.background) else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$endYear-$endMonth-$endDay",
                        style = SaltTheme.textStyles.main.copy(
                            fontSize = 14.sp,
                            fontWeight = if (!selectingStartDate) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(tokens.space2Xl))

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
    val tokens = LocalDensityTokens.current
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
            .padding(horizontal = tokens.spaceL),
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
                .background(SaltTheme.colors.highlight.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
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
                    style = SaltTheme.textStyles.main.copy(
                        fontSize = 18.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) SaltTheme.colors.text else SaltTheme.colors.subText
                    )
                )
            }
        }
    }
}
