package com.ldlywt.note.ui.page.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AvTimer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Menu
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
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.SortTime
import com.ldlywt.note.ui.page.input.ChatInputDialog
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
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
    val tags = LocalTags.current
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
    var lastScrolledSortTime by rememberSaveable { mutableStateOf<SortTime?>(null) }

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

    Box(modifier = Modifier.fillMaxSize()) {
        RYScaffold(
            navController = null,
            navigationIcon = {
                IconButton(onClick = onOpenDrawer) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Menu",
                        tint = SaltTheme.colors.text
                    )
                }
            },
            titleContent = {
                if (selectionMode) {
                    Text(
                        text = stringResource(R.string.selected_count, selectedIds.size),
                        style = SaltTheme.textStyles.main.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HomeTabTitle(
                            selected = !isGalleryMode,
                            text = stringResource(R.string.home_title_one),
                            onClick = {
                                isGalleryMode = false
                                exitSelectionMode()
                            }
                        )
                        HomeTabTitle(
                            selected = isGalleryMode,
                            text = stringResource(R.string.home_title_two),
                            onClick = {
                                isGalleryMode = true
                                exitSelectionMode()
                            }
                        )
                    }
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
                } else {
                    Toolbar(
                        navController = navController,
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
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        HomeSearchBar(
                            onClick = {
                                navController.navigate(Screen.Search) {
                                    launchSingleTop = true
                                }
                            }
                        )
                        if (tags.isNotEmpty() && !isGalleryMode) {
                            HomeTagRow(
                                tags = tags,
                                onClick = { navController.navigate(Screen.TagDetail(it)) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (isGalleryMode) {
                                val galleryNotes = remember(noteState.notes) {
                                    noteState.notes.filter { note ->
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
                                        count = noteState.notes.size,
                                        key = { index -> noteState.notes[index].note.noteId }
                                    ) { index ->
                                        val noteBean = noteState.notes[index]
                                        NoteCard(
                                            noteShowBean = noteBean,
                                            navHostController = navController,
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
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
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

@Composable
private fun HomeSearchBar(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(50))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(R.string.search_hint),
            tint = SaltTheme.colors.subText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.search_hint),
            color = SaltTheme.colors.subText,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun HomeTagRow(tags: List<com.ldlywt.note.bean.Tag>, onClick: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(count = tags.size) { index ->
            val tag = tags[index]
            Text(
                text = "#${tag.tag.removePrefix("#")}",
                color = SaltTheme.colors.highlight,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SaltTheme.colors.subBackground)
                    .clickable { onClick(tag.tag) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun HomeTabTitle(
    selected: Boolean,
    text: String,
    onClick: () -> Unit
) {
    val color by animateColorAsState(
        targetValue = if (selected) SaltTheme.colors.text else SaltTheme.colors.subText,
        animationSpec = tween(durationMillis = 300), label = "colorAnim"
    )
    val fontSize by animateFloatAsState(
        targetValue = if (selected) 24f else 18f,
        animationSpec = tween(durationMillis = 300), label = "fontSizeAnim"
    )

    Box(
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            text = text,
            style = SaltTheme.textStyles.main.copy(
                fontSize = fontSize.sp,
                color = color,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
fun GalleryItem(noteBean: NoteShowBean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(6.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SaltTheme.colors.subBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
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
                style = SaltTheme.textStyles.main.copy(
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

@OptIn(UnstableSaltApi::class)
@Composable
private fun Toolbar(
    navController: NavHostController,
    dateRangeBlock: () -> Unit,
    onSortChanged: () -> Unit,
    onBatchDelete: () -> Unit
) {
    // 与侧边栏 AI 入口一致：Plus 激活后才显示，点击跳转到 AI 摘要
    val plusActivated by SharedPreferencesUtils.plusActivated.collectAsState(false)
    if (plusActivated) {
        IconButton(
            onClick = {
                navController.navigate(Screen.AiSummary) {
                    launchSingleTop = true
                }
            },
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = stringResource(R.string.ai_summary),
                tint = SaltTheme.colors.text
            )
        }
    }

    IconButton(
        onClick = {
            dateRangeBlock()
        },
    ) {
        Icon(
            imageVector = Icons.Outlined.AvTimer,
            contentDescription = R.string.date_range.str,
            tint = SaltTheme.colors.text
        )
    }
    IconButton(
        onClick = {
            navController.navigate(route = Screen.DataManager) {
                launchSingleTop = true
            }
        },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_database),
            contentDescription = R.string.local_data_manager.str,
            tint = SaltTheme.colors.text
        )
    }

    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = "more",
                tint = SaltTheme.colors.text
            )
        }
        PopupMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(200.dp),
            offset = DpOffset((-200).dp, 0.dp)
        ) {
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

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SaltTheme.colors.subBackground)
                    .padding(4.dp)
            ) {
                val tabModifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { selectingStartDate = !selectingStartDate }
                    .padding(vertical = 8.dp)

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
