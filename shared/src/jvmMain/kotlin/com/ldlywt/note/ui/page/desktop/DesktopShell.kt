package com.ldlywt.note.ui.page.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.LocalNoteDetailHandler
import com.ldlywt.note.platform.DesktopShortcut
import com.ldlywt.note.platform.DesktopShortcutBus
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.home.AllNotePage
import com.ldlywt.note.ui.page.home.CalenderPage
import com.ldlywt.note.ui.page.input.MemoInputPage
import com.ldlywt.note.ui.page.main.DrawerAccentBlue
import com.ldlywt.note.ui.page.main.DrawerAccentGold
import com.ldlywt.note.ui.page.main.DrawerAccentGrayRed
import com.ldlywt.note.ui.page.main.DrawerAccentLakeBlue
import com.ldlywt.note.ui.page.main.DrawerAccentPink
import com.ldlywt.note.ui.page.main.DrawerAccentPurple
import com.ldlywt.note.ui.page.main.DrawerAccentTeal
import com.ldlywt.note.ui.page.main.DrawerBackupCard
import com.ldlywt.note.ui.page.main.DrawerBrandColor
import com.ldlywt.note.ui.page.main.DrawerCard
import com.ldlywt.note.ui.page.main.DrawerGroupTitle
import com.ldlywt.note.ui.page.main.DrawerNavGroup
import com.ldlywt.note.ui.page.main.DrawerNavItem
import com.ldlywt.note.ui.page.main.DrawerTagSection
import com.ldlywt.note.ui.page.router.COLLECTED_KEY
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.settings.AiSummaryPage
import com.ldlywt.note.ui.page.settings.ExplorePage
import com.ldlywt.note.ui.page.settings.HeatContent
import com.ldlywt.note.ui.page.settings.SettingsPage
import com.ldlywt.note.ui.page.tag.TagListPage
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.awt.Cursor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 桌面独立骨架（深度优化阶段 1，用户已确认设计稿）。
 *
 * 位置：shared 的 jvmMain——只参与桌面 target 编译，Android 完全看不到本文件，
 * 手机端 MainScreen 路径不变。页面 / ViewModel / 状态全部复用 shared 既有实现：
 * 左栏复用抽屉卡片组件（导航 / 热力图 / 标签云 / 备份卡），中栏复用各页面
 * （AllNotePage / TagListPage / CalenderPage / ExplorePage / AiSummaryPage /
 * SettingsPage），右栏复用 MemoInputPage 的 embedded 原地编辑。
 *
 * 布局：顶部工具栏常驻；三栏常驻（左导航、中列表、右编辑），栏宽可拖；
 * 窗口断点：≥1150dp 左栏完整，860–1150dp 左栏收成图标轨，
 * <860dp 右栏不再常驻、选中笔记时以全宽覆盖层打开编辑。
 *
 * 快捷键经 DesktopShortcutBus 消费（窗口层捕获见 desktopApp Main.kt）：
 * Ctrl+N 新建进右栏、Ctrl+F 搜索页、Ctrl+S 保存（编辑页消费）、
 * ↑/↓ 切换笔记、Delete 移入回收站（先确认）、Esc 关闭右栏。
 */
private enum class DesktopSection { NOTES, TAGS, CALENDAR, REVIEW, AI, SETTINGS }

private val WIDE_BREAKPOINT = 1150.dp
private val NARROW_BREAKPOINT = 860.dp
private val LEFT_WIDTH_RANGE = 220.dp..380.dp
private val EDITOR_WIDTH_RANGE = 320.dp..760.dp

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
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    // 栏宽（dp 数值）：阶段 1 先 rememberSaveable，跨启动持久化留后续阶段
    var leftWidthDp by rememberSaveable { mutableFloatStateOf(300f) }
    var editorWidthDp by rememberSaveable { mutableFloatStateOf(440f) }

    // 快捷键 collector 只启动一次，列表/选中态经 rememberUpdatedState 取最新值
    val latestNotes by rememberUpdatedState(notes)
    val latestSelectedId by rememberUpdatedState(selectedNoteId)

    fun createNoteInEditor() {
        sectionIndex = DesktopSection.NOTES.ordinal
        scope.launch { pendingNewNoteId = viewModel.createEmptyNote() }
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

    // 新建空笔记落库后等列表流刷出该条，再打开右栏编辑
    // （MemoInputPage 按 id 在 LocalMemosState 里找笔记，提前打开会找不到）
    LaunchedEffect(notes, pendingNewNoteId) {
        val pending = pendingNewNoteId ?: return@LaunchedEffect
        if (notes.any { it.note.noteId == pending }) {
            selectedNoteId = pending
            pendingNewNoteId = null
        }
    }

    // 快捷键消费
    LaunchedEffect(Unit) {
        DesktopShortcutBus.events.collect { shortcut ->
            when (shortcut) {
                DesktopShortcut.NEW_NOTE -> createNoteInEditor()
                DesktopShortcut.SEARCH -> navController.navigate(Screen.Search)
                DesktopShortcut.ESCAPE -> if (latestSelectedId != null) closeEditor()
                DesktopShortcut.NEXT_NOTE, DesktopShortcut.PREV_NOTE -> {
                    val list = latestNotes
                    if (list.isNotEmpty()) {
                        val current = list.indexOfFirst { it.note.noteId == latestSelectedId }
                        val next = when {
                            current < 0 -> 0
                            shortcut == DesktopShortcut.NEXT_NOTE ->
                                (current + 1).coerceAtMost(list.lastIndex)
                            else -> (current - 1).coerceAtLeast(0)
                        }
                        selectedNoteId = list[next].note.noteId
                    }
                }
                DesktopShortcut.DELETE_NOTE ->
                    if (latestSelectedId != null) showDeleteConfirm = true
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
                // 删除后选中相邻一条（优先下一条），列表为空则关闭右栏
                val index = notes.indexOf(bean)
                selectedNoteId = notes.getOrNull(index + 1)?.note?.noteId
                    ?: notes.getOrNull(index - 1)?.note?.noteId
                scope.launch { viewModel.moveNoteToTrash(bean.note) }
            }
        },
    )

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
            onSearch = { navController.navigate(Screen.Search) },
            onSyncClick = { navController.navigate(Screen.DataManager) },
        )
        HorizontalDivider(color = AppTheme.colors.stroke)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val showFullLeft = maxWidth >= WIDE_BREAKPOINT
            val showResidentEditor = maxWidth >= NARROW_BREAKPOINT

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
                            onSectionChange = { sectionIndex = it.ordinal },
                        )
                    }
                    ColumnDivider { dragDp ->
                        leftWidthDp = (leftWidthDp.dp + dragDp)
                            .coerceIn(LEFT_WIDTH_RANGE).value
                    }
                } else {
                    DesktopLeftRail(
                        section = section,
                        onSectionChange = { sectionIndex = it.ordinal },
                    )
                    ColumnDivider(draggable = false) {}
                }

                // 中栏：笔记列表（或标签/日历/回顾/AI/设置页），笔记点击拦截进右栏
                CompositionLocalProvider(
                    LocalNoteDetailHandler provides { noteId ->
                        selectedNoteId = noteId
                        true
                    }
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        DesktopMiddleColumn(
                            navController = navController,
                            section = section,
                            onSectionChange = { sectionIndex = it.ordinal },
                            showQuickInput = showQuickInput,
                            onShowQuickInputChange = { showQuickInput = it },
                        )
                    }
                }

                if (showResidentEditor) {
                    ColumnDivider { dragDp ->
                        // 分隔线左移 = 编辑区变宽
                        editorWidthDp = (editorWidthDp.dp - dragDp)
                            .coerceIn(EDITOR_WIDTH_RANGE).value
                    }
                    val leftOccupied = if (showFullLeft) leftWidthDp.dp + 6.dp else 66.dp
                    val effectiveEditorWidth = editorWidthDp.dp.coerceAtMost(
                        (maxWidth - leftOccupied - 366.dp)
                            .coerceAtLeast(EDITOR_WIDTH_RANGE.start)
                    )
                    Box(
                        modifier = Modifier
                            .width(effectiveEditorWidth)
                            .fillMaxHeight()
                    ) {
                        DesktopEditorPane(
                            selectedNoteId = selectedNoteId,
                            onClose = { closeEditor() },
                            onNewNote = { createNoteInEditor() },
                        )
                    }
                }
            }

            // 窄窗：右栏收起，选中笔记时全宽覆盖编辑（返回/Esc 关闭）
            if (!showResidentEditor && selectedNoteId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppTheme.colors.background)
                ) {
                    DesktopEditorPane(
                        selectedNoteId = selectedNoteId,
                        onClose = { closeEditor() },
                        onNewNote = { createNoteInEditor() },
                    )
                }
            }
        }
    }
}

/** 顶部工具栏：新建 / 快速记录 / 搜索 + 右侧同步状态（点击进数据管理）。 */
@Composable
private fun DesktopToolbar(
    onNewNote: () -> Unit,
    onQuickRecord: () -> Unit,
    onSearch: () -> Unit,
    onSyncClick: () -> Unit,
) {
    val lastBackupTime by SharedPreferencesUtils.lastBackupTime.collectAsState(0L)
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
            label = stringResource(Res.string.search_hint),
            shortcutHint = "Ctrl+F",
            emphasized = false,
            onClick = onSearch,
        )
        Spacer(modifier = Modifier.weight(1f))
        // 同步状态：与左栏备份卡同源（lastBackupTime），无记录显示尚未备份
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
                tint = if (lastBackupTime > 0L) palette.primary else AppTheme.colors.subText,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (lastBackupTime > 0L) {
                    val timeText = Instant.ofEpochMilli(lastBackupTime)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
                    stringResource(Res.string.data_overview_last_backup, timeText)
                } else {
                    stringResource(Res.string.data_overview_never_backup)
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

/** 左栏完整版：导航 / 热力图 / 标签云 / 发现工具 / 备份状态（复用抽屉卡片）。 */
@Composable
private fun DesktopLeftColumn(
    navController: NavHostController,
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
) {
    val noteCount = LocalMemosState.current.notes.size
    val collectedCount = LocalMemosState.current.notes.count { it.note.isCollected }
    val tagCount = LocalTags.current.count { it.tag.isNotBlank() && !it.isCityTag }
    val lastBackupTime by SharedPreferencesUtils.lastBackupTime.collectAsState(0L)
    val lastBackupService by SharedPreferencesUtils.lastBackupService.collectAsState("")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            DrawerCard {
                DrawerNavGroup(
                    items = listOf(
                        DrawerNavItem(
                            label = stringResource(Res.string.nav_home),
                            icon = Icons.Outlined.Home,
                            accent = DrawerBrandColor,
                            count = noteCount,
                            selected = section == DesktopSection.NOTES,
                            onClick = { onSectionChange(DesktopSection.NOTES) },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.nav_tag),
                            icon = Icons.AutoMirrored.Outlined.Label,
                            accent = DrawerAccentLakeBlue,
                            count = tagCount,
                            selected = section == DesktopSection.TAGS,
                            onClick = { onSectionChange(DesktopSection.TAGS) },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.nav_calendar),
                            icon = Icons.Outlined.Event,
                            accent = DrawerAccentTeal,
                            selected = section == DesktopSection.CALENDAR,
                            onClick = { onSectionChange(DesktopSection.CALENDAR) },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.tab_review),
                            icon = Icons.Outlined.Explore,
                            accent = DrawerAccentPurple,
                            selected = section == DesktopSection.REVIEW,
                            onClick = { onSectionChange(DesktopSection.REVIEW) },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.home_tab_ai),
                            icon = Icons.Outlined.Bolt,
                            accent = DrawerAccentBlue,
                            selected = section == DesktopSection.AI,
                            onClick = { onSectionChange(DesktopSection.AI) },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.nav_settings),
                            icon = Icons.Outlined.Settings,
                            accent = DrawerAccentGrayRed,
                            selected = section == DesktopSection.SETTINGS,
                            onClick = { onSectionChange(DesktopSection.SETTINGS) },
                        ),
                    )
                )
            }
        }
        item {
            DrawerCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.drawer_heat_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(Res.string.drawer_heat_range),
                        fontSize = 12.sp,
                        color = AppTheme.colors.subText,
                    )
                }
                HeatContent()
            }
        }
        item {
            DrawerTagSection(
                onTagClick = { tag -> navController.navigate(Screen.TagDetail(tag.tag)) },
                onNoTagClick = { navController.navigate(Screen.TagDetail(NO_TAG_KEY)) },
            )
        }
        item {
            DrawerCard {
                DrawerGroupTitle(title = stringResource(Res.string.drawer_discover))
                DrawerNavGroup(
                    items = listOf(
                        DrawerNavItem(
                            label = stringResource(Res.string.nav_favorite),
                            icon = Icons.Outlined.Star,
                            accent = DrawerAccentGold,
                            count = collectedCount,
                            onClick = {
                                navController.navigate(Screen.TagDetail(COLLECTED_KEY))
                            },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.home_tab_statistics),
                            icon = Icons.Outlined.BarChart,
                            accent = DrawerAccentBlue,
                            onClick = { navController.navigate(Screen.Statistics) },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.recycle_bin),
                            icon = Icons.Outlined.DeleteOutline,
                            accent = DrawerAccentGrayRed,
                            onClick = { navController.navigate(Screen.RecycleBin) },
                        ),
                        DrawerNavItem(
                            label = stringResource(Res.string.gallery),
                            icon = Icons.Outlined.Photo,
                            accent = DrawerAccentPink,
                            onClick = { navController.navigate(Screen.Gallery) },
                        ),
                    )
                )
            }
        }
        item {
            DrawerBackupCard(
                lastBackupTime = lastBackupTime,
                lastBackupService = lastBackupService,
                onClick = { navController.navigate(Screen.DataManager) },
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

/** 左栏收起版（860–1150dp 与窄窗）：只留导航图标轨。 */
@Composable
private fun DesktopLeftRail(
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
) {
    val palette = LocalAppPalette.current
    val items = listOf(
        Triple(DesktopSection.NOTES, Icons.Outlined.Home, Res.string.nav_home),
        Triple(DesktopSection.TAGS, Icons.AutoMirrored.Outlined.Label, Res.string.nav_tag),
        Triple(DesktopSection.CALENDAR, Icons.Outlined.Event, Res.string.nav_calendar),
        Triple(DesktopSection.REVIEW, Icons.Outlined.Explore, Res.string.tab_review),
        Triple(DesktopSection.AI, Icons.Outlined.Bolt, Res.string.home_tab_ai),
        Triple(DesktopSection.SETTINGS, Icons.Outlined.Settings, Res.string.nav_settings),
    )
    Column(
        modifier = Modifier
            .width(60.dp)
            .fillMaxHeight()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { (target, icon, labelRes) ->
            val selected = section == target
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) palette.primary.copy(alpha = 0.14f)
                        else Color.Transparent
                    )
                    .clickable { onSectionChange(target) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(labelRes),
                    tint = if (selected) palette.primary else AppTheme.colors.subText,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

/** 中栏：按左栏分区复用既有页面；抽屉按钮在桌面无抽屉，回调为空。 */
@Composable
private fun DesktopMiddleColumn(
    navController: NavHostController,
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
    showQuickInput: Boolean,
    onShowQuickInputChange: (Boolean) -> Unit,
) {
    when (section) {
        DesktopSection.NOTES -> AllNotePage(
            navController = navController,
            onOpenDrawer = {},
            onSwitchToAi = { onSectionChange(DesktopSection.AI) },
            externalShowInputDialog = showQuickInput,
            onExternalShowInputDialogChange = onShowQuickInputChange,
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
    }
}

/** 右栏原地编辑区：选中笔记直接进 MemoInputPage embedded，未选中显示提示。 */
@Composable
private fun DesktopEditorPane(
    selectedNoteId: Long?,
    onClose: () -> Unit,
    onNewNote: () -> Unit,
) {
    if (selectedNoteId != null) {
        key(selectedNoteId) {
            MemoInputPage(
                memoId = selectedNoteId,
                embedded = true,
                onClose = onClose,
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
