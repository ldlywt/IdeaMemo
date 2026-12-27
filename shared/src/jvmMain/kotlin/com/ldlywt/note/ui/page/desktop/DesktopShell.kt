package com.ldlywt.note.ui.page.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.backup.SyncEngine
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.component.AppItemEdit
import com.ldlywt.note.component.AppText
import com.ldlywt.note.component.AppTextButton
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.DesktopNoteInteractions
import com.ldlywt.note.component.LocalDesktopNoteInteractions
import com.ldlywt.note.component.RYDialog
import com.ldlywt.note.component.LocalNoteDetailHandler
import com.ldlywt.note.platform.DesktopShortcut
import com.ldlywt.note.platform.DesktopShortcutBus
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.home.CalenderPage
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.ExplorePage
import com.ldlywt.note.ui.page.settings.RecycleBinPage
import com.ldlywt.note.ui.page.settings.SettingsPage
import com.ldlywt.note.ui.page.tag.TagListPage
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.GlobalContext
import java.awt.Cursor
import java.time.LocalDate

/**
 * 桌面独立骨架（深度优化阶段 1，用户已确认设计稿）。
 *
 * 位置：shared 的 jvmMain——只参与桌面 target 编译，Android 完全看不到本文件，
 * 手机端 MainScreen 路径不变。页面 / ViewModel / 状态全部复用 shared 既有实现：
 * 左栏为 v2 独立实现（DesktopLeftColumn.kt：用户卡 / 热力图 / 渐变导航 /
 * 标签分组树），中栏笔记分区为 v2 独立实现（DesktopMiddleColumn.kt：
 * 顶部速记框 + 封面图卡/语音波形卡/文本卡混排），其余分区复用各页面
 * （TagListPage / CalenderPage / ExplorePage / AiSummaryPage /
 * SettingsPage），右栏为 v2 文档式编辑（DesktopRightColumn.kt：
 * 预览/编辑切换、标签元信息行、待办勾选回写）。
 *
 * Memos 式改版阶段 1+2：左栏为快速查找（Ctrl+K 浮层）+ 视图（时间线/
 * 收藏/随机漫步/AI/回收站）+ 日历热力图（点天筛选时间线）+ #标签计数树；
 * 中央为时间线（顶部编辑器 Ctrl+Enter 存卡、句首 #标签 归类，按天分组的
 * 紧凑卡片流，见 DesktopMiddleColumn.kt）。回收站/随机漫步/AI 复用既有
 * 页面内嵌中栏，不再跳全屏。
 *
 * 布局：顶部工具栏常驻；左导航 + 中央时间线常驻，栏宽可拖；
 * 窗口断点：≥1150dp 左栏完整，<1150dp 左栏收成图标轨。
 *
 * Memos 式改版阶段 3 详情抽屉：右栏不再常驻占位（无选中时时间线
 * 占满剩余宽度），点卡后详情/编辑从右侧滑出覆盖在时间线之上
 * （带阴影与左分隔线、左边缘可拖宽，窄窗 <860dp 全宽），关闭/Esc
 * 滑回；无遮罩，抽屉打开时仍可点另一张卡切换（未保存守卫不变）。
 *
 * 阶段 2 交互：悬停操作/右键菜单/Ctrl+Shift 多选批量条/拖卡到左栏标签打标/
 * 中栏选中高亮/标签云栏内过滤/切换笔记未保存确认，经 DesktopNoteInteractions
 * 注入共享组件（手机端 holder 为 null 不受影响）。
 *
 * 快捷键经 DesktopShortcutBus 消费（窗口层捕获见 desktopApp Main.kt）：
 * Ctrl+K 快速查找、Ctrl+N 新建进右栏、Ctrl+F 全屏搜索页、
 * Ctrl+S 保存（编辑页消费）、↑/↓ 切换笔记、Delete 移入回收站（先确认）、
 * Esc 先关快速查找、再关右栏。
 */
// NOTES=时间线、REVIEW=随机漫步（复用 ExplorePage）；RECYCLE 追加在末尾保持既有 ordinal 稳定
internal enum class DesktopSection { NOTES, TAGS, CALENDAR, REVIEW, AI, SETTINGS, RECYCLE }

private val WIDE_BREAKPOINT = 1150.dp
private val NARROW_BREAKPOINT = 860.dp
private val LEFT_WIDTH_RANGE = 220.dp..380.dp
private val EDITOR_WIDTH_RANGE = 380.dp..820.dp

@Composable
fun DesktopShell(navController: NavHostController) {
    val viewModel = LocalMemosViewModel.current
    val notes = LocalMemosState.current.notes
    val scope = rememberCoroutineScope()

    var sectionIndex by rememberSaveable { mutableIntStateOf(DesktopSection.NOTES.ordinal) }
    val section = DesktopSection.entries[sectionIndex]
    var selectedNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingNewNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showQuickInput by rememberSaveable { mutableStateOf(false) }
    // Memos 式阶段 1：Ctrl+K 快速查找浮层 + 热力图点天筛选（epochDay 存 saveable）
    var showQuickFind by rememberSaveable { mutableStateOf(false) }
    var filterDayEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val filterDay = filterDayEpochDay?.let { LocalDate.ofEpochDay(it) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    // 栏宽（dp 数值）：阶段 1 先 rememberSaveable，跨启动持久化留后续阶段
    var leftWidthDp by rememberSaveable { mutableFloatStateOf(300f) }
    var editorWidthDp by rememberSaveable { mutableFloatStateOf(480f) }
    // 阶段 3 详情抽屉：保留最近打开的笔记 id，关闭滑出动画期间内容不闪空
    var drawerNoteId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(selectedNoteId) {
        if (selectedNoteId != null) drawerNoteId = selectedNoteId
    }

    // 阶段 2：桌面交互状态（注入三栏共享组件）+ 编辑 dirty 上提守卫
    val interactions = remember { DesktopNoteInteractions() }
    var dirtyNoteId by remember { mutableStateOf<Long?>(null) }
    var pendingSwitch by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showBatchTagDialog by remember { mutableStateOf(false) }

    // 双端同步（阶段 1）：引擎状态驱动左栏底部指示/工具栏状态片/冲突弹窗
    val syncEngine = remember { GlobalContext.get().get<SyncEngine>() }
    val syncState by syncEngine.state.collectAsState()
    var showSyncSetup by remember { mutableStateOf(false) }
    var showSyncHistory by remember { mutableStateOf(false) }
    // 冲突弹窗被用户暂关时记下远端版本，避免同一冲突反复弹；左栏指示可再打开
    var conflictDismissedVersion by remember { mutableStateOf<Long?>(null) }

    /** 同步指示点击：未配置→引导，冲突→冲突弹窗，失败→重试，其余→历史。 */
    fun onSyncClick() {
        when (syncState) {
            SyncState.NotConfigured -> showSyncSetup = true
            is SyncState.Conflict -> conflictDismissedVersion = null
            is SyncState.Failed -> scope.launch { syncEngine.syncNow() }
            else -> showSyncHistory = true
        }
    }

    // 快捷键 collector 只启动一次，列表/选中态经 rememberUpdatedState 取最新值
    val latestNotes by rememberUpdatedState(notes)
    val latestSelectedId by rememberUpdatedState(selectedNoteId)
    val latestShowQuickFind by rememberUpdatedState(showQuickFind)

    /** 切换守卫：右栏有未保存修改时先弹放弃确认，确认后才执行 [action]。 */
    fun guardedSwitch(action: () -> Unit) {
        val dirty = dirtyNoteId != null && dirtyNoteId == selectedNoteId
        if (dirty) pendingSwitch = action else action()
    }

    fun requestSelectNote(noteId: Long) {
        if (noteId == selectedNoteId) return
        guardedSwitch { selectedNoteId = noteId }
    }

    /** 给一批笔记打标（拖拽落点/批量加标签共用）；正在脏编辑的那条跳过，避免保存时覆盖。 */
    fun applyTag(noteIds: List<Long>, tag: String) {
        val targets = noteIds.filterNot { it == dirtyNoteId && it == selectedNoteId }
        if (targets.isEmpty()) return
        scope.launch {
            val applied = viewModel.addTagToNotes(targets, tag)
            if (applied > 0) {
                toast(Res.string.desktop_tag_applied.str(applied, tag.removePrefix("#")))
            }
        }
    }

    fun selectSection(target: DesktopSection) {
        // 回到「时间线」视为看全部，清除标签与日期过滤
        if (target == DesktopSection.NOTES) {
            interactions.filterTag = null
            filterDayEpochDay = null
        }
        sectionIndex = target.ordinal
    }

    /** 热力图点天：切到时间线并按该天（createTime 口径）筛选，再点同一天取消。 */
    fun toggleDayFilter(day: LocalDate) {
        filterDayEpochDay = if (filterDayEpochDay == day.toEpochDay()) {
            null
        } else {
            day.toEpochDay()
        }
        sectionIndex = DesktopSection.NOTES.ordinal
    }

    /** 快速查找选中：清过滤保证该卡在时间线可见，打开进右栏编辑。 */
    fun openFromQuickFind(noteId: Long) {
        showQuickFind = false
        interactions.filterTag = null
        filterDayEpochDay = null
        sectionIndex = DesktopSection.NOTES.ordinal
        requestSelectNote(noteId)
    }

    /** 左栏标签云/收藏/无标签：中栏内过滤（再点一次取消），不跳全屏。 */
    fun toggleTagFilter(key: String) {
        interactions.filterTag = if (interactions.filterTag == key) null else key
        sectionIndex = DesktopSection.NOTES.ordinal
    }

    fun createNoteInEditor() {
        guardedSwitch {
            sectionIndex = DesktopSection.NOTES.ordinal
            scope.launch { pendingNewNoteId = viewModel.createEmptyNote() }
        }
    }

    fun closeEditor() {
        // 放弃新建的空笔记不留空卡片：正文/标题/附件全空则移入回收站
        val id = selectedNoteId
        val bean = latestNotes.firstOrNull { it.note.noteId == id }
        if (bean != null && bean.note.content.isBlank() &&
            bean.note.noteTitle.isNullOrBlank() && bean.note.attachments.isEmpty()
        ) {
            scope.launch { viewModel.moveNoteToTrash(bean.note) }
        }
        selectedNoteId = null
    }

    SideEffect {
        interactions.selectedNoteId = selectedNoteId
        interactions.onOpenNote = { noteId -> requestSelectNote(noteId) }
        interactions.onDropOnTag = { ids, tag -> applyTag(ids, tag) }
    }

    // 新建空笔记落库后等列表流刷出该条，再打开右栏编辑
    // （右栏按 id 在 LocalMemosState 里找笔记，提前打开会找不到）
    LaunchedEffect(notes, pendingNewNoteId) {
        val pending = pendingNewNoteId ?: return@LaunchedEffect
        if (notes.any { it.note.noteId == pending }) {
            selectedNoteId = pending
            pendingNewNoteId = null
        }
    }

    // 启动自动同步：已配置且自动同步开启时拉取一轮（冲突则弹冲突窗）；
    // 未配置且没处理过引导时弹首次同步引导；已配置的老用户直接标记引导完成。
    LaunchedEffect(Unit) {
        syncEngine.refresh()
        val provider = syncEngine.configuredProvider()
        val onboardingDone = SharedPreferencesUtils.syncOnboardingDone.first()
        when {
            provider == null && !onboardingDone -> showSyncSetup = true
            provider != null -> {
                if (!onboardingDone) {
                    SharedPreferencesUtils.updateSyncOnboardingDone(true)
                }
                if (syncEngine.isAutoSyncEnabled()) {
                    syncEngine.syncNow()
                }
            }
        }
    }

    // 快捷键消费
    LaunchedEffect(Unit) {
        DesktopShortcutBus.events.collect { shortcut ->
            when (shortcut) {
                DesktopShortcut.NEW_NOTE -> createNoteInEditor()
                DesktopShortcut.SEARCH -> navController.navigate(Screen.Search)
                DesktopShortcut.QUICK_FIND -> showQuickFind = true
                DesktopShortcut.ESCAPE -> when {
                    latestShowQuickFind -> showQuickFind = false
                    interactions.multiSelectedIds.isNotEmpty() ->
                        interactions.clearMultiSelection()
                    latestSelectedId != null -> guardedSwitch { closeEditor() }
                }
                DesktopShortcut.NEXT_NOTE, DesktopShortcut.PREV_NOTE -> {
                    // v2 中栏同步了过滤后的展示顺序，优先按它切换；
                    // 不在笔记分区（visibleNoteIds 为空）时回退全量列表
                    val visibleIds = interactions.visibleNoteIds
                    val ids = visibleIds.ifEmpty { latestNotes.map { it.note.noteId } }
                    if (ids.isNotEmpty()) {
                        val current = ids.indexOf(latestSelectedId)
                        val next = when {
                            current < 0 -> 0
                            shortcut == DesktopShortcut.NEXT_NOTE ->
                                (current + 1).coerceAtMost(ids.lastIndex)
                            else -> (current - 1).coerceAtLeast(0)
                        }
                        requestSelectNote(ids[next])
                    }
                }
                DesktopShortcut.DELETE_NOTE -> when {
                    interactions.multiSelectedIds.isNotEmpty() ->
                        showBatchDeleteConfirm = true
                    latestSelectedId != null -> showDeleteConfirm = true
                }
                // SAVE 由右栏嵌入编辑页自己消费
                DesktopShortcut.SAVE -> Unit
            }
        }
    }

    ConfirmDialog(
        visible = showDeleteConfirm,
        title = stringResource(Res.string.delete_to_trash_title),
        content = stringResource(Res.string.delete_to_trash_message),
        onDismissRequest = { showDeleteConfirm = false },
        onConfirmRequest = {
            showDeleteConfirm = false
            val id = selectedNoteId
            val bean = notes.firstOrNull { it.note.noteId == id }
            if (bean != null) {
                dirtyNoteId = null
                // 删除后选中相邻一条（优先下一条），列表为空则关闭右栏
                val index = notes.indexOf(bean)
                selectedNoteId = notes.getOrNull(index + 1)?.note?.noteId
                    ?: notes.getOrNull(index - 1)?.note?.noteId
                scope.launch { viewModel.moveNoteToTrash(bean.note) }
            }
        },
    )

    // 未保存切换确认（与编辑页内放弃弹框同一文案）
    if (pendingSwitch != null) {
        AlertDialog(
            onDismissRequest = { pendingSwitch = null },
            title = { Text(stringResource(Res.string.edit_discard_title)) },
            text = { Text(stringResource(Res.string.edit_discard_message)) },
            confirmButton = {
                TextButton(onClick = {
                    val action = pendingSwitch
                    pendingSwitch = null
                    dirtyNoteId = null
                    action?.invoke()
                }) { Text(stringResource(Res.string.edit_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitch = null }) {
                    Text(stringResource(Res.string.edit_keep))
                }
            },
        )
    }

    // 多选批量删除确认
    ConfirmDialog(
        visible = showBatchDeleteConfirm,
        title = stringResource(Res.string.delete_selected_title),
        content = stringResource(
            Res.string.delete_selected_message,
            interactions.multiSelectedIds.size
        ),
        onDismissRequest = { showBatchDeleteConfirm = false },
        onConfirmRequest = {
            showBatchDeleteConfirm = false
            val ids = interactions.multiSelectedIds
            val beans = notes.filter { it.note.noteId in ids }
            val currentSelected = selectedNoteId
            if (currentSelected != null && currentSelected in ids) {
                selectedNoteId = null
                dirtyNoteId = null
            }
            interactions.clearMultiSelection()
            scope.launch { viewModel.moveNotesToTrash(beans) }
        },
    )

    // 多选批量加标签
    if (showBatchTagDialog) {
        DesktopBatchTagDialog(
            onDismiss = { showBatchTagDialog = false },
            onPickTag = { tag ->
                showBatchTagDialog = false
                applyTag(interactions.multiSelectedIds.toList(), tag)
            },
        )
    }

    // 同步引导 / 历史 / 冲突弹窗
    if (showSyncSetup) {
        DesktopSyncSetupDialog(
            engine = syncEngine,
            onDismiss = {
                showSyncSetup = false
                // 选择稍后设置也标记引导完成，不再每次启动打扰；
                // 左栏底部「未配置同步」指示可随时重新打开。
                scope.launch {
                    SharedPreferencesUtils.updateSyncOnboardingDone(true)
                    syncEngine.refresh()
                }
            },
            onConfigured = {
                showSyncSetup = false
                scope.launch { syncEngine.refresh() }
            },
        )
    }
    if (showSyncHistory) {
        DesktopSyncHistoryDialog(
            engine = syncEngine,
            onDismiss = { showSyncHistory = false },
            onReconfigure = {
                showSyncHistory = false
                showSyncSetup = true
            },
        )
    }
    (syncState as? SyncState.Conflict)?.let { conflict ->
        if (conflictDismissedVersion != conflict.info.remoteVersionAt) {
            DesktopSyncConflictDialog(
                engine = syncEngine,
                info = conflict.info,
                onDismiss = {
                    conflictDismissedVersion = conflict.info.remoteVersionAt
                },
            )
        }
    }

    CompositionLocalProvider(
        LocalDesktopNoteInteractions provides interactions,
        LocalNoteDetailHandler provides { noteId ->
            requestSelectNote(noteId)
            true
        },
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
    ) {
        DesktopToolbar(
            onNewNote = { createNoteInEditor() },
            onQuickRecord = {
                sectionIndex = DesktopSection.NOTES.ordinal
                showQuickInput = true
            },
            onSearch = { showQuickFind = true },
            syncState = syncState,
            onSyncClick = { onSyncClick() },
        )
        HorizontalDivider(color = AppTheme.colors.stroke)

        var boxRootPosition by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { boxRootPosition = it.positionInRoot() }
        ) {
            val showFullLeft = maxWidth >= WIDE_BREAKPOINT
            val drawerFullWidth = maxWidth < NARROW_BREAKPOINT

            Row(modifier = Modifier.fillMaxSize()) {
                if (showFullLeft) {
                    Box(
                        modifier = Modifier
                            .width(leftWidthDp.dp)
                            .fillMaxHeight()
                    ) {
                        DesktopLeftColumn(
                            navController = navController,
                            section = section,
                            onSectionChange = { selectSection(it) },
                            filterTag = interactions.filterTag,
                            onTagFilter = { key -> toggleTagFilter(key) },
                            onQuickFind = { showQuickFind = true },
                            filterDay = filterDay,
                            onDayFilter = { day -> toggleDayFilter(day) },
                            syncState = syncState,
                            onSyncClick = { onSyncClick() },
                        )
                    }
                    ColumnDivider { dragDp ->
                        leftWidthDp = (leftWidthDp.dp + dragDp)
                            .coerceIn(LEFT_WIDTH_RANGE).value
                    }
                } else {
                    DesktopLeftRail(
                        section = section,
                        onSectionChange = { selectSection(it) },
                        onQuickFind = { showQuickFind = true },
                        syncState = syncState,
                        onSyncClick = { onSyncClick() },
                    )
                    ColumnDivider(draggable = false) {}
                }

                // 中栏：笔记列表（或标签/日历/回顾/AI/设置页），笔记点击拦截进右栏
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    DesktopMiddleColumn(
                        navController = navController,
                        section = section,
                        onSectionChange = { selectSection(it) },
                        showQuickInput = showQuickInput,
                        onShowQuickInputChange = { showQuickInput = it },
                        filterDay = filterDay,
                        onClearDayFilter = { filterDayEpochDay = null },
                    )
                    // 多选批量条：悬浮在中栏底部（v2 速记框在顶部，底部只留边距）
                    if (interactions.multiSelectedIds.isNotEmpty()) {
                        val multiIds = interactions.multiSelectedIds
                        val multiBeans = notes.filter { it.note.noteId in multiIds }
                        val allCollected = multiBeans.isNotEmpty() &&
                            multiBeans.all { it.note.isCollected }
                        DesktopBatchBar(
                            count = multiIds.size,
                            allCollected = allCollected,
                            onCollect = {
                                scope.launch {
                                    viewModel.setNotesCollected(multiIds, !allCollected)
                                }
                            },
                            onAddTag = { showBatchTagDialog = true },
                            onDelete = { showBatchDeleteConfirm = true },
                            onClear = { interactions.clearMultiSelection() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 28.dp),
                        )
                    }
                }

            }

            // 阶段 3 详情抽屉：点卡右侧滑出覆盖时间线，关闭/Esc 滑回；
            // 无选中时不占位，时间线占满。窄窗全宽，宽窗左边缘可拖宽。
            val effectiveEditorWidth = if (drawerFullWidth) {
                maxWidth
            } else {
                editorWidthDp.dp.coerceAtMost(
                    (maxWidth - 360.dp).coerceAtLeast(EDITOR_WIDTH_RANGE.start)
                )
            }
            AnimatedVisibility(
                visible = selectedNoteId != null,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(),
                enter = slideInHorizontally(
                    animationSpec = tween(240),
                    initialOffsetX = { it },
                ) + fadeIn(animationSpec = tween(240)),
                exit = slideOutHorizontally(
                    animationSpec = tween(200),
                    targetOffsetX = { it },
                ) + fadeOut(animationSpec = tween(200)),
            ) {
                Row(modifier = Modifier.fillMaxHeight()) {
                    if (!drawerFullWidth) {
                        ColumnDivider { dragDp ->
                            // 分隔线左移 = 抽屉变宽
                            editorWidthDp = (editorWidthDp.dp - dragDp)
                                .coerceIn(EDITOR_WIDTH_RANGE).value
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(effectiveEditorWidth)
                            .fillMaxHeight()
                            .shadow(elevation = 16.dp)
                            .background(AppTheme.colors.background)
                    ) {
                        DesktopEditorPane(
                            navController = navController,
                            // 打开/切换立即用选中 id（不等 LaunchedEffect，
                            // 避免滑入首帧闪占位）；关闭动画期回退保留 id
                            selectedNoteId = selectedNoteId ?: drawerNoteId,
                            onClose = { closeEditor() },
                            onDeleteRequest = { showDeleteConfirm = true },
                            onNewNote = { createNoteInEditor() },
                            onDirtyChange = { id, dirty ->
                                dirtyNoteId = when {
                                    dirty -> id
                                    dirtyNoteId == id -> null
                                    else -> dirtyNoteId
                                }
                            },
                        )
                    }
                }
            }

            // 拖拽打标浮标：跟随指针，悬停标签时显示将打上的标签
            if (interactions.isDragging) {
                val dragIds = interactions.dragNoteIds
                val firstBean = notes.firstOrNull { it.note.noteId == dragIds.firstOrNull() }
                val ghostText = when {
                    interactions.hoverTag != null ->
                        "#${interactions.hoverTag!!.removePrefix("#")}"
                    dragIds.size > 1 ->
                        stringResource(Res.string.selected_count, dragIds.size)
                    else -> firstBean?.note?.noteTitle?.takeIf { it.isNotBlank() }
                        ?: firstBean?.note?.content?.lineSequence()?.firstOrNull()
                            ?.take(18).orEmpty()
                }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (interactions.dragPosition.x - boxRootPosition.x + 14f)
                                    .roundToInt(),
                                (interactions.dragPosition.y - boxRootPosition.y + 18f)
                                    .roundToInt(),
                            )
                        }
                        .clip(RoundedCornerShape(50))
                        .background(LocalAppPalette.current.primary)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = ghostText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
    // Ctrl+K 快速查找浮层：覆盖整个三栏（含工具栏），选中打开进右栏
    if (showQuickFind) {
        DesktopQuickFind(
            notes = notes,
            onDismiss = { showQuickFind = false },
            onOpenNote = { noteId -> openFromQuickFind(noteId) },
        )
    }
    }
    }
}

/** 顶部工具栏：新建 / 快速记录 / 快速查找（Ctrl+K）+ 右侧同步状态。 */
@Composable
private fun DesktopToolbar(
    onNewNote: () -> Unit,
    onQuickRecord: () -> Unit,
    onSearch: () -> Unit,
    syncState: SyncState,
    onSyncClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolbarButton(
            icon = Icons.Outlined.Add,
            label = stringResource(Res.string.edit_new_note),
            shortcutHint = "Ctrl+N",
            emphasized = true,
            onClick = onNewNote,
        )
        ToolbarButton(
            icon = Icons.Outlined.Bolt,
            label = stringResource(Res.string.desktop_quick_record),
            shortcutHint = null,
            emphasized = false,
            onClick = onQuickRecord,
        )
        ToolbarButton(
            icon = Icons.Outlined.Search,
            label = stringResource(Res.string.desktop_quick_find),
            shortcutHint = "Ctrl+K",
            emphasized = false,
            onClick = onSearch,
        )
        Spacer(modifier = Modifier.weight(1f))
        // 同步状态片：与左栏底部指示同源（SyncEngine 状态），点击行为一致
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AppTheme.colors.subText.copy(alpha = 0.08f))
                .clickable(onClick = onSyncClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudUpload,
                contentDescription = null,
                tint = when (syncState) {
                    is SyncState.Failed -> AppTheme.colors.error
                    is SyncState.Conflict -> Color(0xFFE08A00)
                    SyncState.NotConfigured -> AppTheme.colors.subText
                    else -> palette.primary
                },
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when (val current = syncState) {
                    SyncState.NotConfigured ->
                        stringResource(Res.string.desktop_sync_not_configured)
                    is SyncState.Idle -> if (current.lastSyncAt > 0L) {
                        stringResource(
                            Res.string.desktop_sync_synced_at,
                            formatSyncTime(current.lastSyncAt),
                        )
                    } else {
                        stringResource(Res.string.desktop_sync_never)
                    }
                    is SyncState.Syncing -> syncStageLabel(current.stage)
                    is SyncState.Conflict ->
                        stringResource(Res.string.desktop_sync_conflict_short)
                    is SyncState.Failed ->
                        stringResource(Res.string.desktop_sync_failed_retry)
                },
                fontSize = 12.sp,
                color = AppTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ToolbarButton(
    icon: ImageVector,
    label: String,
    shortcutHint: String?,
    emphasized: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (emphasized) palette.primary
                else AppTheme.colors.subText.copy(alpha = 0.08f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (emphasized) Color.White else AppTheme.colors.text,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (emphasized) Color.White else AppTheme.colors.text,
            maxLines = 1,
            softWrap = false,
        )
        if (shortcutHint != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = shortcutHint,
                fontSize = 11.sp,
                color = if (emphasized) Color.White.copy(alpha = 0.75f)
                else AppTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** 中栏：时间线走独立中栏（顶部编辑器+紧凑卡片流），其余视图复用既有页面内嵌。 */
@Composable
private fun DesktopMiddleColumn(
    navController: NavHostController,
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
    showQuickInput: Boolean,
    onShowQuickInputChange: (Boolean) -> Unit,
    filterDay: LocalDate?,
    onClearDayFilter: () -> Unit,
) {
    when (section) {
        DesktopSection.NOTES -> DesktopNotesColumn(
            // 工具栏「快速记录」把焦点拉到顶部编辑器，聚焦后即清信号
            focusQuickInput = showQuickInput,
            onQuickInputFocused = { onShowQuickInputChange(false) },
            filterDay = filterDay,
            onClearDayFilter = onClearDayFilter,
            onShareNote = { noteId ->
                navController.navigate(Screen.Share(noteId))
            },
        )
        DesktopSection.TAGS -> TagListPage(navController = navController, onOpenDrawer = {})
        DesktopSection.CALENDAR -> CalenderPage(navController = navController, onOpenDrawer = {})
        DesktopSection.REVIEW -> ExplorePage(
            navHostController = navController,
            onBack = { onSectionChange(DesktopSection.NOTES) },
        )
        DesktopSection.AI -> AiSummaryPage(
            navController = navController,
            onOpenDrawer = {},
            onSwitchToNotes = { onSectionChange(DesktopSection.NOTES) },
            isEmbedded = true,
        )
        DesktopSection.SETTINGS -> SettingsPage(navController = navController, onOpenDrawer = {})
        DesktopSection.RECYCLE -> RecycleBinPage(
            navController = navController,
            onBack = { onSectionChange(DesktopSection.NOTES) },
        )
    }
}

/** 详情抽屉内容（文档式编辑）：选中笔记进 DesktopDocumentPane；抽屉关闭时整块滑出不占位。 */
@Composable
private fun DesktopEditorPane(
    navController: NavHostController,
    selectedNoteId: Long?,
    onClose: () -> Unit,
    onDeleteRequest: () -> Unit,
    onNewNote: () -> Unit,
    onDirtyChange: (Long, Boolean) -> Unit = { _, _ -> },
) {
    if (selectedNoteId != null) {
        key(selectedNoteId) {
            DesktopDocumentPane(
                noteId = selectedNoteId,
                navController = navController,
                onClose = onClose,
                onDeleteRequest = onDeleteRequest,
                onDirtyChange = { dirty -> onDirtyChange(selectedNoteId, dirty) },
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.subText.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bolt,
                    contentDescription = null,
                    tint = AppTheme.colors.subText,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.desktop_select_note_hint),
                fontSize = 14.sp,
                color = AppTheme.colors.subText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.desktop_shortcut_hint),
                fontSize = 12.sp,
                color = AppTheme.colors.subText.copy(alpha = 0.75f),
            )
            Spacer(modifier = Modifier.height(18.dp))
            ToolbarButton(
                icon = Icons.Outlined.Add,
                label = stringResource(Res.string.edit_new_note),
                shortcutHint = "Ctrl+N",
                emphasized = true,
                onClick = onNewNote,
            )
        }
    }
}

/**
 * 可拖栏宽分隔线：6dp 热区 + 1dp 线，悬停高亮并显示左右拖动光标。
 * [onDragDp] 收到水平拖动量（dp，向右为正）。
 */
@Composable
private fun ColumnDivider(
    draggable: Boolean = true,
    onDragDp: (Dp) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .width(6.dp)
            .fillMaxHeight()
            .then(
                if (draggable) {
                    Modifier
                        .hoverable(interactionSource)
                        .pointerHoverIcon(
                            PointerIcon(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR))
                        )
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDragDp(dragAmount.x.toDp())
                            }
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(if (hovered && draggable) 2.dp else 1.dp)
                .fillMaxHeight()
                .background(
                    if (hovered && draggable) palette.primary.copy(alpha = 0.6f)
                    else AppTheme.colors.stroke
                )
        )
    }
}

/** 多选批量条：已选数量 + 收藏/取消收藏、加标签、删除、清除选择。 */
@Composable
private fun DesktopBatchBar(
    count: Int,
    allCollected: Boolean,
    onCollect: () -> Unit,
    onAddTag: () -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(AppTheme.colors.popup)
            .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(Res.string.selected_count, count),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.text,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        BatchBarButton(
            icon = if (allCollected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
            label = stringResource(
                if (allCollected) Res.string.note_uncollect else Res.string.note_collect
            ),
            onClick = onCollect,
        )
        BatchBarButton(
            icon = Icons.AutoMirrored.Outlined.Label,
            label = stringResource(Res.string.desktop_add_tag),
            onClick = onAddTag,
        )
        BatchBarButton(
            icon = Icons.Outlined.DeleteOutline,
            label = stringResource(Res.string.delete),
            tint = Color(0xFFD34242),
            onClick = onDelete,
        )
        BatchBarButton(
            icon = Icons.Outlined.Close,
            label = stringResource(Res.string.clear),
            onClick = onClear,
        )
    }
}

@Composable
private fun BatchBarButton(
    icon: ImageVector,
    label: String,
    tint: Color = AppTheme.colors.text,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 批量加标签弹框：点选已有标签立即应用，或输入新标签名确认。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopBatchTagDialog(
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
