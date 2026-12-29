package com.ldlywt.note.ui.page.home

import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ui.page.data.SyncViewModel
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.NoteListSkeleton
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.MotionFeedbackCenter
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.TextButton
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
    // 视图模式与菜单请求由首页层持有：统一顶栏 ⋮ 菜单在任意 tab 都能操作列表
    isGalleryMode: Boolean = false,
    dateRangeRequest: Int = 0,
    onDateRangeConsumed: () -> Unit = {},
    batchDeleteRequest: Int = 0,
    onBatchDeleteConsumed: () -> Unit = {},
    onSelectionModeChange: (Boolean) -> Unit = {},
    onCommentClick: (NoteShowBean) -> Unit = {},
) {
    val tokens = LocalDensityTokens.current
    val palette = com.ldlywt.note.ui.theme.LocalAppPalette.current
    val noteState: NoteState = LocalMemosState.current
    val memosViewModel = LocalMemosViewModel.current
    // 下拉刷新真拉取用同步状态（顶栏同步图标已移入菜单/抽屉）
    val syncViewModel: SyncViewModel = hiltViewModel()
    val syncState by syncViewModel.syncState.collectAsState()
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
    // 列表标签筛选（重新设计 chip 横排）：全部 + 高频标签，真实数据现算
    var filterTag by rememberSaveable { mutableStateOf<String?>(null) }
    val filterTags = remember(displayNotes) {
        displayNotes.flatMap { bean ->
            bean.tagList.filter { it.tag.isNotBlank() && !it.isCityTag }
                .map { it.tag.trim().removePrefix("#") }
        }.groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.take(8).map { it.key }
    }
    val filteredNotes = remember(displayNotes, filterTag) {
        val tag = filterTag ?: return@remember displayNotes
        displayNotes.filter { bean ->
            bean.tagList.any { it.tag.trim().removePrefix("#") == tag }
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

    // ⋮ 菜单请求：时间区间 / 批量删除（任意 tab 打开菜单都会先落到列表）
    LaunchedEffect(dateRangeRequest) {
        if (dateRangeRequest > 0) {
            showDateRangePicker = true
            onDateRangeConsumed()
        }
    }
    LaunchedEffect(batchDeleteRequest) {
        if (batchDeleteRequest > 0) {
            selectionMode = true
            selectedIds.clear()
            onBatchDeleteConsumed()
        }
    }
    // 切到瀑布视图退出批量选择（瀑布卡不可选）
    LaunchedEffect(isGalleryMode) {
        if (isGalleryMode && selectionMode) exitSelectionMode()
    }
    // 批量选择时通知首页收起统一输入坞
    LaunchedEffect(selectionMode) { onSelectionModeChange(selectionMode) }


    // 只渲染中间内容：顶栏与输入坞由首页层统一提供，三 tab 共用
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        // 批量选择工具栏：贴在统一顶栏下方，顶栏本身不跳动
        if (selectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.selected_count, selectedIds.size),
                    style = SaltTheme.textStyles.main.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f),
                )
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
            }
        }
        // 列表页灰色搜索胶囊（Muse 原版 searchpill，全 APP 唯一搜索入口之一，与顶栏搜索同去向）
        if (!selectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.soft)
                    .clickable {
                        navController.navigate(Screen.Search) { launchSingleTop = true }
                    }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.search_hint),
                    color = SaltTheme.colors.subText,
                    fontSize = 16.sp,
                    maxLines = 1,
                )
            }
        }
        if (filterTags.isNotEmpty() && !selectionMode) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    com.ldlywt.note.component.DesignTagChip(
                        text = stringResource(R.string.search_filter_all),
                        selected = filterTag == null,
                        onClick = { filterTag = null },
                    )
                }
                items(filterTags, key = { it }) { tag ->
                    com.ldlywt.note.component.DesignTagChip(
                        text = "#$tag",
                        selected = filterTag == tag,
                        onClick = { filterTag = if (filterTag == tag) null else tag },
                    )
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (isGalleryMode) {
                                val galleryNotes = remember(noteState.notes, showCommentCard) {
                                    filteredNotes.filter { note ->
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
                                            .padding(horizontal = 10.dp)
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
                                            Spacer(modifier = Modifier.height(112.dp))
                                        }
                                    }
                                }
                            } else if (filteredNotes.isEmpty() && showInitialSkeleton) {
                                NoteListSkeleton(
                                    modifier = Modifier.fillMaxSize(),
                                    baseColor = palette.track.copy(alpha = 0.65f),
                                    highlightColor = palette.soft,
                                    cardColor = SaltTheme.colors.subBackground,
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
                                        count = filteredNotes.size,
                                        key = { index -> filteredNotes[index].note.noteId }
                                    ) { index ->
                                        val noteBean = filteredNotes[index]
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
                                            onCommentClick = { onCommentClick(it) },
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
                                        Spacer(modifier = Modifier.height(112.dp))
                                    }
                                }
                                }
                            }
                        }
                    }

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
 * 自定义菜单项（⋮ 分组菜单行）：36dp 描边图标位（不上彩底）+ 标题（+ 可选副标题），
 * 行高下限 48dp、圆角 12dp；danger 为红色（批量删除）。
 * 公开供首页分组菜单 / AI 页等复用。
 */
@Composable
fun MoreMenuItem(
    text: String,
    icon: ImageVector,
    selected: Boolean = false,
    subtitle: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val dangerColor = Color(0xFFC0392B)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (danger) dangerColor else SaltTheme.colors.text,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                color = if (danger) dangerColor else SaltTheme.colors.text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = SaltTheme.colors.subText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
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

@Composable
fun GalleryItem(noteBean: NoteShowBean, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    Card(
        modifier = Modifier
            .padding(4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(tokens.noteCardCorner),
        colors = CardDefaults.cardColors(containerColor = SaltTheme.colors.subBackground),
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
                        .clip(RoundedCornerShape(topStart = tokens.noteCardCorner, topEnd = tokens.noteCardCorner))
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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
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
        containerColor = SaltTheme.colors.subBackground,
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
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.soft)
                    .padding(tokens.spaceXs)
            ) {
                val tabModifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { selectingStartDate = !selectingStartDate }
                    .padding(vertical = tokens.spaceS)

                Box(
                    modifier = tabModifier.then(
                        if (selectingStartDate) Modifier.background(SaltTheme.colors.subBackground) else Modifier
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
                        if (!selectingStartDate) Modifier.background(SaltTheme.colors.subBackground) else Modifier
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
