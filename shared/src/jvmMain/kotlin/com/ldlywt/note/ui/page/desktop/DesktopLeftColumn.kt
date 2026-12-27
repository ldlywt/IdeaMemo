package com.ldlywt.note.ui.page.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.navigation.NavHostController
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.component.AppPopupMenu
import com.ldlywt.note.component.AppPopupMenuItem
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.LocalDesktopNoteInteractions
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.main.DrawerAccentBlue
import com.ldlywt.note.ui.page.main.DrawerAccentGold
import com.ldlywt.note.ui.page.main.DrawerAccentGrayRed
import com.ldlywt.note.ui.page.main.DrawerAccentLakeBlue
import com.ldlywt.note.ui.page.main.DrawerAccentPink
import com.ldlywt.note.ui.page.main.DrawerAccentPurple
import com.ldlywt.note.ui.page.main.DrawerAccentTeal
import com.ldlywt.note.ui.page.main.DrawerBrandColor
import com.ldlywt.note.ui.page.router.COLLECTED_KEY
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.tag.TagHierarchyDialog
import com.ldlywt.note.ui.page.tag.TagRenameDialog
import com.ldlywt.note.ui.theme.AppPalette
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * 桌面左栏 v2（改造阶段 1）。
 *
 * 位置：shared 的 jvmMain——只参与桌面 target 编译，Android 完全看不到本文件，
 * 手机端抽屉（MainScreen DrawerContent）路径不变。所有数字均为真实数据：
 * 笔记/收藏数来自 LocalMemosState，标签数与每行计数来自 LocalTags（Tag.count），
 * 回收站数来自 NoteViewModel.deletedNotes，无标签数来自 getNotesWithoutTagFlow，
 * 热力图与连续记录天数按笔记 createTime 现算（与手机抽屉 streak 同口径）。
 * 颜色全部跟随 LocalAppPalette（用户选橙色主题即橙色热力图/渐变选中态）。
 *
 * Memos 式改版阶段 1 结构：用户卡 → 快速查找（Ctrl+K）→ 视图（时间线/
 * 收藏/随机漫步/AI/回收站，带真实计数，选中态主题色渐变）→ 日历热力图卡
 * （近 17 周 + 连续记录天数，点天筛选中央时间线，再点取消）→ #标签分组树
 * （彩色点/计数/子标签展开，点击中栏过滤，拖拽打标落点登记，右键置顶/
 * 重命名/层级/删除）→ 发现与工具（标签页/日历/统计/相册/设置）→
 * 底部固定同步状态指示。
 */

/** 热力图周数：17 周在 220–380dp 栏宽内格子约 7–15dp，可读且不横滚。 */
private const val HEAT_WEEKS = 17

@Composable
internal fun DesktopLeftColumn(
    navController: NavHostController,
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
    filterTag: String?,
    onTagFilter: (String) -> Unit,
    onQuickFind: () -> Unit,
    filterDay: LocalDate?,
    onDayFilter: (LocalDate) -> Unit,
    syncState: SyncState,
    onSyncClick: () -> Unit,
) {
    val notes = LocalMemosState.current.notes
    val viewModel = LocalMemosViewModel.current
    val scope = rememberCoroutineScope()

    val noteCount = notes.size
    val collectedCount = remember(notes) { notes.count { it.note.isCollected } }
    val rawTags = LocalTags.current
    val allTags = remember(rawTags) {
        rawTags.filter { it.tag.isNotBlank() && !it.isCityTag }
    }
    val deletedNotes by viewModel.deletedNotes.collectAsState()
    val noTagNotes by viewModel.getNotesWithoutTagFlow()
        .collectAsState(initial = emptyList())
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    // 热力图 / streak 共用一份按天计数（createTime，与手机抽屉 streak 同口径）
    val zone = remember { ZoneId.systemDefault() }
    val dayCounts = remember(notes) {
        notes.groupingBy {
            Instant.ofEpochMilli(it.note.createTime).atZone(zone).toLocalDate()
        }.eachCount()
    }
    val streakDays = remember(dayCounts) {
        computeStreakDays(dayCounts.keys, LocalDate.now(zone))
    }

    val tagTree = remember(allTags) { buildTagTree(allTags) }
    var expandedTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    // 当前过滤的是子标签时自动展开祖先，保证选中行在左栏可见
    LaunchedEffect(filterTag) {
        val path = filterTag?.removePrefix("#") ?: return@LaunchedEffect
        if ('/' in path) {
            val ancestors = path.split('/').dropLast(1)
                .runningFold("") { acc, segment ->
                    if (acc.isEmpty()) segment else "$acc/$segment"
                }
                .filter { it.isNotEmpty() }
            if (ancestors.isNotEmpty()) expandedTags = expandedTags + ancestors
        }
    }
    val visibleTagRows = remember(tagTree, expandedTags) {
        flattenTagRows(tagTree, expandedTags)
    }
    val rootsWithChildren = remember(tagTree) {
        tagTree.filter { it.children.isNotEmpty() }.map { it.path }
    }
    val allExpanded = rootsWithChildren.isNotEmpty() &&
        rootsWithChildren.all { it in expandedTags }

    var renamingTag by remember { mutableStateOf<Tag?>(null) }
    var hierarchyTag by remember { mutableStateOf<Tag?>(null) }
    var deletingTag by remember { mutableStateOf<Tag?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        item {
            DesktopUserCard(
                noteCount = noteCount,
                proActivated = proActivated,
                onOpenSettings = { onSectionChange(DesktopSection.SETTINGS) },
                onOpenPro = { navController.navigate(Screen.DonatePage) },
            )
        }
        item {
            Spacer(Modifier.height(10.dp))
            DesktopQuickFindButton(onClick = onQuickFind)
        }
        item {
            Spacer(Modifier.height(14.dp))
            DesktopSectionTitle(title = stringResource(Res.string.desktop_views))
            Column {
                DesktopNavRow(
                    label = stringResource(Res.string.desktop_timeline),
                    icon = Icons.Outlined.Home,
                    accent = DrawerBrandColor,
                    count = noteCount,
                    // 标签/日期过滤中时「时间线」不亮渐变，选中态落在过滤行上
                    selected = section == DesktopSection.NOTES &&
                        filterTag == null && filterDay == null,
                    onClick = { onSectionChange(DesktopSection.NOTES) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.nav_favorite),
                    icon = Icons.Outlined.Star,
                    accent = DrawerAccentGold,
                    count = collectedCount,
                    selected = section == DesktopSection.NOTES &&
                        filterTag == COLLECTED_KEY,
                    onClick = { onTagFilter(COLLECTED_KEY) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.random_walk),
                    icon = Icons.Outlined.Shuffle,
                    accent = DrawerAccentPurple,
                    count = null,
                    selected = section == DesktopSection.REVIEW,
                    onClick = { onSectionChange(DesktopSection.REVIEW) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.home_tab_ai),
                    icon = Icons.Outlined.Bolt,
                    accent = DrawerAccentBlue,
                    count = null,
                    selected = section == DesktopSection.AI,
                    onClick = { onSectionChange(DesktopSection.AI) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.recycle_bin),
                    icon = Icons.Outlined.DeleteOutline,
                    accent = DrawerAccentGrayRed,
                    count = deletedNotes.size,
                    selected = section == DesktopSection.RECYCLE,
                    onClick = { onSectionChange(DesktopSection.RECYCLE) },
                )
            }
        }
        item {
            Spacer(Modifier.height(14.dp))
            DesktopHeatCard(
                dayCounts = dayCounts,
                streakDays = streakDays,
                selectedDay = filterDay,
                onDayClick = onDayFilter,
            )
        }
        item {
            Spacer(Modifier.height(14.dp))
            DesktopSectionTitle(
                title = stringResource(Res.string.tag),
                count = allTags.size,
                trailingIcon = when {
                    rootsWithChildren.isEmpty() -> null
                    allExpanded -> Icons.Rounded.ExpandLess
                    else -> Icons.Rounded.ExpandMore
                },
                onTrailingClick = {
                    expandedTags = if (allExpanded) {
                        expandedTags - rootsWithChildren.toSet()
                    } else {
                        expandedTags + rootsWithChildren
                    }
                },
            )
        }
        if (noTagNotes.isNotEmpty()) {
            item {
                DesktopNoTagRow(
                    count = noTagNotes.size,
                    selected = section == DesktopSection.NOTES && filterTag == NO_TAG_KEY,
                    onClick = { onTagFilter(NO_TAG_KEY) },
                )
            }
        }
        if (visibleTagRows.isEmpty() && noTagNotes.isEmpty()) {
            item {
                Text(
                    text = stringResource(Res.string.desktop_no_tags_hint),
                    fontSize = 12.5.sp,
                    color = AppTheme.colors.subText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
        items(visibleTagRows, key = { it.first.tag.tag }) { (node, depth) ->
            DesktopTagRow(
                node = node,
                depth = depth,
                expanded = node.path in expandedTags,
                selected = section == DesktopSection.NOTES && filterTag == node.tag.tag,
                onClick = { onTagFilter(node.tag.tag) },
                onToggleExpand = {
                    expandedTags = if (node.path in expandedTags) {
                        expandedTags - node.path
                    } else {
                        expandedTags + node.path
                    }
                },
                onPin = {
                    scope.launch {
                        viewModel.setTagPinned(node.tag.tag, !node.tag.isCollected)
                    }
                },
                onRename = { renamingTag = node.tag },
                onAdjustHierarchy = { hierarchyTag = node.tag },
                onDelete = { deletingTag = node.tag },
            )
        }
        item {
            Spacer(Modifier.height(14.dp))
            DesktopSectionTitle(title = stringResource(Res.string.drawer_discover))
            Column {
                DesktopNavRow(
                    label = stringResource(Res.string.nav_tag),
                    icon = Icons.AutoMirrored.Outlined.Label,
                    accent = DrawerAccentLakeBlue,
                    count = allTags.size,
                    selected = section == DesktopSection.TAGS,
                    onClick = { onSectionChange(DesktopSection.TAGS) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.nav_calendar),
                    icon = Icons.Outlined.Event,
                    accent = DrawerAccentTeal,
                    count = null,
                    selected = section == DesktopSection.CALENDAR,
                    onClick = { onSectionChange(DesktopSection.CALENDAR) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.home_tab_statistics),
                    icon = Icons.Outlined.BarChart,
                    accent = DrawerAccentBlue,
                    count = null,
                    selected = false,
                    onClick = { navController.navigate(Screen.Statistics) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.gallery),
                    icon = Icons.Outlined.Photo,
                    accent = DrawerAccentPink,
                    count = null,
                    selected = false,
                    onClick = { navController.navigate(Screen.Gallery) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.nav_settings),
                    icon = Icons.Outlined.Settings,
                    accent = DrawerAccentGrayRed,
                    count = null,
                    selected = section == DesktopSection.SETTINGS,
                    onClick = { onSectionChange(DesktopSection.SETTINGS) },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    // 同步状态指示固定在左栏底部（不随标签列表滚动）：
    // 已同步/同步中/冲突/失败重试/未配置，点击按状态进引导、冲突、重试或历史。
    HorizontalDivider(color = AppTheme.colors.stroke)
    DesktopSyncIndicator(
        state = syncState,
        onClick = onSyncClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
    )
    }

    renamingTag?.let { tag ->
        TagRenameDialog(
            tagName = tag.tag,
            visible = true,
            onDismissRequest = { renamingTag = null },
            onConfirm = { newName ->
                renamingTag = null
                scope.launch { viewModel.renameTag(tag.tag, newName) }
            },
        )
    }
    hierarchyTag?.let { tag ->
        TagHierarchyDialog(
            tagName = tag.tag,
            visible = true,
            onDismissRequest = { hierarchyTag = null },
            onConfirm = { newName ->
                hierarchyTag = null
                scope.launch { viewModel.renameTag(tag.tag, newName) }
            },
        )
    }
    deletingTag?.let { tag ->
        ConfirmDialog(
            visible = true,
            title = stringResource(Res.string.tag_delete),
            content = stringResource(
                Res.string.tag_delete_confirm,
                tag.tag.removePrefix("#"),
            ),
            onDismissRequest = { deletingTag = null },
            onConfirmRequest = {
                deletingTag = null
                scope.launch { viewModel.deleteTag(tag.tag) }
            },
        )
    }
}

/** 左栏收起版（860–1150dp 与窄窗）：头像占位 + 导航图标轨，选中态同款渐变。 */
@Composable
internal fun DesktopLeftRail(
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
    onQuickFind: () -> Unit,
    syncState: SyncState,
    onSyncClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val items = listOf(
        Triple(DesktopSection.NOTES, Icons.Outlined.Home, Res.string.desktop_timeline),
        Triple(DesktopSection.TAGS, Icons.AutoMirrored.Outlined.Label, Res.string.nav_tag),
        Triple(DesktopSection.CALENDAR, Icons.Outlined.Event, Res.string.nav_calendar),
        Triple(DesktopSection.REVIEW, Icons.Outlined.Shuffle, Res.string.random_walk),
        Triple(DesktopSection.AI, Icons.Outlined.Bolt, Res.string.home_tab_ai),
        Triple(DesktopSection.RECYCLE, Icons.Outlined.DeleteOutline, Res.string.recycle_bin),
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
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(avatarGradient(palette)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = stringResource(Res.string.app_name),
                tint = Color.White,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        // 快速查找（Ctrl+K）：图标轨版与完整左栏同入口
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.soft)
                .clickable(onClick = onQuickFind),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(Res.string.desktop_quick_find),
                tint = palette.primary,
                modifier = Modifier.size(21.dp),
            )
        }
        items.forEach { (target, icon, labelRes) ->
            val selected = section == target
            val interactionSource = remember { MutableInteractionSource() }
            val hovered by interactionSource.collectIsHoveredAsState()
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (selected) {
                            Modifier.background(selectedGradient(palette))
                        } else {
                            Modifier.background(
                                if (hovered) {
                                    AppTheme.colors.subText.copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                            )
                        }
                    )
                    .hoverable(interactionSource)
                    .clickable { onSectionChange(target) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(labelRes),
                    tint = if (selected) Color.White else AppTheme.colors.subText,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        DesktopSyncRailButton(state = syncState, onClick = onSyncClick)
    }
}

/** 选中态渐变：主题主色加深 → strong（橙色主题即橙色渐变）。 */
private fun selectedGradient(palette: AppPalette): Brush =
    Brush.horizontalGradient(
        colors = listOf(lerp(palette.primary, Color.Black, 0.16f), palette.strong)
    )

/** 头像占位渐变：与手机抽屉头部 Logo 同方向。 */
private fun avatarGradient(palette: AppPalette): Brush =
    Brush.linearGradient(
        colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.strong)
    )

/** 左栏卡片底：次级底 + 细描边 + 圆角 16。 */
@Composable
private fun Modifier.desktopCard(): Modifier = this
    .clip(RoundedCornerShape(16.dp))
    .background(AppTheme.colors.subBackground)
    .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(16.dp))

/** 快速查找入口（Memos 式侧边栏顶部）：搜索框样式 + Ctrl+K 键帽，点击开浮层。 */
@Composable
private fun DesktopQuickFindButton(onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppTheme.colors.subBackground)
            .border(
                0.5.dp,
                if (hovered) palette.primary.copy(alpha = 0.55f) else AppTheme.colors.stroke,
                RoundedCornerShape(12.dp),
            )
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(Res.string.desktop_quick_find),
            tint = palette.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.desktop_quick_find),
            fontSize = 13.5.sp,
            color = AppTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "Ctrl+K",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.subText,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AppTheme.colors.subText.copy(alpha = 0.10f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * 用户卡：头像占位（主题色渐变 + 人像图标，App 无账号/头像数据，不造假图）+
 * 名称 + 已记录笔记数（真实计数，0 篇如实提示）+ PRO 徽章（仅已激活）+
 * 设置齿轮。整卡点击进 Pro 页、齿轮进设置，与手机抽屉头部一致。
 */
@Composable
private fun DesktopUserCard(
    noteCount: Int,
    proActivated: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPro: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .desktopCard()
            .clickable(onClick = onOpenPro)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(avatarGradient(palette)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(27.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.app_name),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.colors.text,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (proActivated) {
                    Spacer(Modifier.width(7.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFFD98A),
                                        Color(0xFFF5B942),
                                        Color(0xFFD98E1B),
                                    )
                                )
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "PRO",
                            maxLines = 1,
                            softWrap = false,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (noteCount > 0) {
                    stringResource(Res.string.desktop_recorded_notes, noteCount)
                } else {
                    stringResource(Res.string.desktop_no_notes_yet)
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.5.sp,
                color = AppTheme.colors.subText,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.subText.copy(alpha = 0.10f))
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(Res.string.nav_settings),
                tint = AppTheme.colors.subText,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * 热力图卡：近 [HEAT_WEEKS] 周按天格子（周一为一周之首），色阶取 palette.heat
 * （橙色主题即橙色系），分级阈值与 NoteViewModel.convertToLevelMap 一致
 * （1–2 / 3–4 / 5–7 / 8+）。悬停格子显示该日日期与篇数；点击格子按该天
 * 筛选中央时间线（选中格主题色描边，说明行提示再点取消），移开恢复区间
 * 总篇数；底部一行连续记录天数（0 天如实提示，不显示假 streak）+ 少→多图例。
 */
@Composable
private fun DesktopHeatCard(
    dayCounts: Map<LocalDate, Int>,
    streakDays: Int,
    selectedDay: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
) {
    val palette = LocalAppPalette.current
    val today = remember { LocalDate.now() }
    val startDate = remember(today) { heatStartDate(today) }
    val rangeTotal = remember(dayCounts, startDate, today) {
        dayCounts.entries
            .filter { it.key in startDate..today }
            .sumOf { it.value }
    }
    var hoveredDate by remember { mutableStateOf<LocalDate?>(null) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .desktopCard()
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.drawer_heat_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.desktop_heat_range, HEAT_WEEKS),
                fontSize = 12.sp,
                color = AppTheme.colors.subText,
            )
        }
        Spacer(Modifier.height(10.dp))
        DesktopHeatGrid(
            dayCounts = dayCounts,
            today = today,
            startDate = startDate,
            selectedDay = selectedDay,
            onHoverDate = { hoveredDate = it },
            onDayClick = onDayClick,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                hoveredDate != null && hoveredDate == selectedDay -> stringResource(
                    Res.string.desktop_heat_day_selected,
                    hoveredDate!!.format(dateFormatter),
                    dayCounts[hoveredDate] ?: 0,
                )
                hoveredDate != null -> stringResource(
                    Res.string.desktop_heat_day,
                    hoveredDate!!.format(dateFormatter),
                    dayCounts[hoveredDate] ?: 0,
                )
                selectedDay != null -> stringResource(
                    Res.string.desktop_heat_day_selected,
                    selectedDay.format(dateFormatter),
                    dayCounts[selectedDay] ?: 0,
                )
                else -> stringResource(
                    Res.string.desktop_heat_total, rangeTotal, HEAT_WEEKS
                )
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 11.5.sp,
            color = AppTheme.colors.subText,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = if (streakDays > 0) palette.primary else AppTheme.colors.subText,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (streakDays > 0) {
                    stringResource(Res.string.desktop_streak_days, streakDays)
                } else {
                    stringResource(Res.string.desktop_streak_none)
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.5.sp,
                fontWeight = if (streakDays > 0) FontWeight.SemiBold else FontWeight.Normal,
                color = if (streakDays > 0) AppTheme.colors.text else AppTheme.colors.subText,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.drawer_heat_less),
                fontSize = 10.sp,
                color = AppTheme.colors.subText,
            )
            Spacer(Modifier.width(4.dp))
            listOf(0, 1, 3, 5, 8).forEach { sampleCount ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(heatColor(sampleCount, palette)),
                )
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = stringResource(Res.string.drawer_heat_more),
                fontSize = 10.sp,
                color = AppTheme.colors.subText,
            )
        }
    }
}

/** 热力图起始日：本周周一往前推 [HEAT_WEEKS]-1 周。 */
private fun heatStartDate(today: LocalDate): LocalDate =
    today.with(DayOfWeek.MONDAY).minusWeeks((HEAT_WEEKS - 1).toLong())

/** 热力格颜色：0 篇为中性底，其余按 palette.heat 四级（阈值同手机热力图）。 */
private fun heatColor(count: Int, palette: AppPalette): Color = when {
    count <= 0 -> if (palette.isDark) Color(0xFF2E3330) else Color(0xFFEBEDF0)
    count < 3 -> palette.heat[0]
    count < 5 -> palette.heat[1]
    count < 8 -> palette.heat[2]
    else -> palette.heat[3]
}

@Composable
private fun DesktopHeatGrid(
    dayCounts: Map<LocalDate, Int>,
    today: LocalDate,
    startDate: LocalDate,
    selectedDay: LocalDate?,
    onHoverDate: (LocalDate?) -> Unit,
    onDayClick: (LocalDate) -> Unit,
) {
    val palette = LocalAppPalette.current
    val containerSource = remember { MutableInteractionSource() }
    val containerHovered by containerSource.collectIsHoveredAsState()
    // 指针离开整张热力图后，说明文字恢复为区间总篇数
    LaunchedEffect(containerHovered) {
        if (!containerHovered) onHoverDate(null)
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(containerSource),
    ) {
        val gap = 3.dp
        val cell = ((maxWidth - gap * (HEAT_WEEKS - 1)) / HEAT_WEEKS)
            .coerceAtMost(15.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
        ) {
            repeat(HEAT_WEEKS) { week ->
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(7) { dayOfWeek ->
                        val date = startDate.plusDays((week * 7 + dayOfWeek).toLong())
                        if (date.isAfter(today)) {
                            // 本周尚未到来的日子留空，不画假格子
                            Box(modifier = Modifier.size(cell))
                        } else {
                            val cellSource = remember(date) { MutableInteractionSource() }
                            val cellHovered by cellSource.collectIsHoveredAsState()
                            LaunchedEffect(cellHovered) {
                                if (cellHovered) onHoverDate(date)
                            }
                            Box(
                                modifier = Modifier
                                    .size(cell)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(heatColor(dayCounts[date] ?: 0, palette))
                                    .then(
                                        when {
                                            // 选中日描边最重，今天次之
                                            date == selectedDay -> Modifier.border(
                                                2.dp,
                                                palette.primary,
                                                RoundedCornerShape(3.dp),
                                            )
                                            date == today -> Modifier.border(
                                                1.5.dp,
                                                palette.primary.copy(alpha = 0.65f),
                                                RoundedCornerShape(3.dp),
                                            )
                                            else -> Modifier
                                        }
                                    )
                                    .hoverable(cellSource)
                                    .clickable { onDayClick(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 分组标题行：标题 + 计数胶囊 + 可选展开/收起全部按钮。 */
@Composable
private fun DesktopSectionTitle(
    title: String,
    count: Int? = null,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            maxLines = 1,
            softWrap = false,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.subText,
        )
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AppTheme.colors.subText.copy(alpha = 0.10f))
                    .padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        if (trailingIcon != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.subText.copy(alpha = 0.10f))
                    .clickable(onClick = onTrailingClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = AppTheme.colors.subText,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

/**
 * 导航行：语义分色图标 + 计数胶囊（有真实计数才传，0 也如实显示）；
 * 选中态为主题色渐变整行 + 白字白图标，未选中悬停浅底。
 */
@Composable
private fun DesktopNavRow(
    label: String,
    icon: ImageVector,
    accent: Color,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (selected) {
                    Modifier.background(selectedGradient(palette))
                } else {
                    Modifier.background(
                        if (hovered) {
                            AppTheme.colors.subText.copy(alpha = 0.07f)
                        } else {
                            Color.Transparent
                        }
                    )
                }
            )
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else AppTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                text = count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else AppTheme.colors.subText,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            AppTheme.colors.subText.copy(alpha = 0.10f)
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

/** 标签树节点：[path] 为去 # 的完整路径，[name] 为本级显示名（孤儿根显示全路径）。 */
private data class DesktopTagNode(
    val tag: Tag,
    val path: String,
    val name: String,
    val children: List<DesktopTagNode>,
)

private val tagNodeComparator: Comparator<DesktopTagNode> =
    compareByDescending<DesktopTagNode> { it.tag.isCollected }
        .thenByDescending { it.tag.count }
        .thenBy { it.path }

/**
 * 由平铺标签行建树：数据层 #父 与 #父/子 都是独立行且父行计数天然含子标签，
 * 按路径前缀挂子节点；父行缺失的子标签（孤儿）升为根并显示完整路径，不丢标签。
 * 同级排序：置顶优先，其次计数多到少，最后路径名（与手机标签云一致）。
 */
private fun buildTagTree(tags: List<Tag>): List<DesktopTagNode> {
    fun pathOf(tag: Tag) = tag.tag.removePrefix("#")
    fun parentOf(path: String) = path.substringBeforeLast('/', "")
    val paths = tags.map { pathOf(it) }.toSet()
    val childrenByParent = tags.groupBy { parentOf(pathOf(it)) }

    fun node(tag: Tag, depth: Int): DesktopTagNode {
        val path = pathOf(tag)
        val children = (childrenByParent[path] ?: emptyList())
            .map { node(it, depth + 1) }
            .sortedWith(tagNodeComparator)
        val name = if (depth == 0) path else path.substringAfterLast('/')
        return DesktopTagNode(tag = tag, path = path, name = name, children = children)
    }

    return tags
        .filter { tag ->
            val parent = parentOf(pathOf(tag))
            parent.isEmpty() || parent !in paths
        }
        .map { node(it, depth = 0) }
        .sortedWith(tagNodeComparator)
}

/** 把可见标签树拍平为 (节点, 深度) 列表，供 LazyColumn 逐行渲染。 */
private fun flattenTagRows(
    nodes: List<DesktopTagNode>,
    expanded: Set<String>,
    depth: Int = 0,
    out: MutableList<Pair<DesktopTagNode, Int>> = mutableListOf(),
): List<Pair<DesktopTagNode, Int>> {
    for (node in nodes) {
        out.add(node to depth)
        if (node.path in expanded) {
            flattenTagRows(node.children, expanded, depth + 1, out)
        }
    }
    return out
}

/**
 * 标签行：展开箭头（有子标签时）+ 彩色点 + #名称 + 计数；
 * 点击在中栏内按此标签过滤（再点取消），箭头只展开/收起子标签；
 * 登记拖拽打标落点（悬停高亮 + 描边），右键菜单保留置顶/重命名/层级/删除。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DesktopTagRow(
    node: DesktopTagNode,
    depth: Int,
    expanded: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onToggleExpand: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onAdjustHierarchy: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val interactions = LocalDesktopNoteInteractions.current
    val isDropHover = interactions != null && interactions.hoverTag == node.tag.tag
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    if (interactions != null) {
        DisposableEffect(node.tag.tag) {
            onDispose { interactions.unregisterTagBounds(node.tag.tag) }
        }
    }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    when {
                        isDropHover -> palette.primary.copy(alpha = 0.20f)
                        selected -> palette.soft
                        hovered -> AppTheme.colors.subText.copy(alpha = 0.06f)
                        else -> Color.Transparent
                    }
                )
                .then(
                    if (isDropHover) {
                        Modifier.border(1.dp, palette.primary, RoundedCornerShape(9.dp))
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (interactions != null) {
                        Modifier.onGloballyPositioned { coords ->
                            interactions.registerTagBounds(
                                node.tag.tag,
                                Rect(coords.positionInRoot(), coords.size.toSize()),
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .hoverable(interactionSource)
                .pointerInput(node.tag.tag) {
                    // 右键菜单：Initial pass 拦截次按钮按下，避免触发行点击
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press &&
                                event.button == PointerButton.Secondary
                            ) {
                                event.changes.forEach { it.consume() }
                                menuExpanded = true
                            }
                        }
                    }
                }
                .clickable(onClick = onClick)
                .padding(
                    start = (6 + depth * 16).dp,
                    end = 10.dp,
                    top = 7.dp,
                    bottom = 7.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (node.children.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Outlined.KeyboardArrowDown
                        } else {
                            Icons.Outlined.KeyboardArrowRight
                        },
                        contentDescription = null,
                        tint = AppTheme.colors.subText,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(20.dp))
            }
            Spacer(Modifier.width(2.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tagDotColor(node.tag.tag, palette.isDark)),
            )
            Spacer(Modifier.width(8.dp))
            if (node.tag.isCollected) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = "#${node.name}",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.primary else AppTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = node.tag.count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.5.sp,
                color = AppTheme.colors.subText,
            )
        }
        AppPopupMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            AppPopupMenuItem(
                onClick = { menuExpanded = false; onClick() },
                text = stringResource(Res.string.desktop_filter_by_tag),
                iconPainter = rememberVectorPainter(Icons.Outlined.FilterList),
            )
            AppPopupMenuItem(
                onClick = { menuExpanded = false; onPin() },
                text = stringResource(
                    if (node.tag.isCollected) Res.string.tag_unpin else Res.string.tag_pin
                ),
                iconPainter = rememberVectorPainter(Icons.Rounded.PushPin),
            )
            AppPopupMenuItem(
                onClick = { menuExpanded = false; onRename() },
                text = stringResource(Res.string.tag_rename),
                iconPainter = rememberVectorPainter(Icons.Outlined.Edit),
            )
            AppPopupMenuItem(
                onClick = { menuExpanded = false; onAdjustHierarchy() },
                text = stringResource(Res.string.tag_hierarchy),
                iconPainter = rememberVectorPainter(Icons.Rounded.AccountTree),
            )
            AppPopupMenuItem(
                onClick = { menuExpanded = false; onDelete() },
                text = stringResource(Res.string.tag_delete),
                iconPainter = rememberVectorPainter(Icons.Outlined.DeleteOutline),
                iconColor = Color(0xFFD34242),
            )
        }
    }
}

/** 无标签行：灰点 + 计数，点击中栏过滤无标签笔记；不是拖拽打标落点。 */
@Composable
private fun DesktopNoTagRow(count: Int, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    selected -> palette.soft
                    hovered -> AppTheme.colors.subText.copy(alpha = 0.06f)
                    else -> Color.Transparent
                }
            )
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(start = 28.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.subText.copy(alpha = 0.5f)),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.no_tag),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.primary else AppTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = count.toString(),
            maxLines = 1,
            softWrap = false,
            fontSize = 11.5.sp,
            color = AppTheme.colors.subText,
        )
    }
}

/** 标签圆点色：与手机标签云同一组语义色、同一哈希输入，同一标签两端同色。 */
private fun tagDotColor(tag: String, isDark: Boolean): Color {
    val colors = if (isDark) {
        listOf(
            Color(0xFF5AB0E6), Color(0xFF3CC9D1), Color(0xFFA986FF), Color(0xFFF29BC0),
            Color(0xFFF2C14E), Color(0xFF6FA8FF), Color(0xFFE08A8A), Color(0xFF4CCB93),
        )
    } else {
        listOf(
            Color(0xFF1E7FB8), Color(0xFF0E8E96), Color(0xFF7B4FD6), Color(0xFFD64B7D),
            Color(0xFFB97A0F), Color(0xFF2F6FDE), Color(0xFFA85D5D), Color(0xFF0B8A5B),
        )
    }
    return colors[(tag.hashCode() and Int.MAX_VALUE) % colors.size]
}

/**
 * 连续记录天数：从今天（今天未记则从昨天）往前数连续有笔记的天数，
 * 与手机抽屉 computeStreakDays 同逻辑；无数据返回 0，由 UI 如实提示。
 */
private fun computeStreakDays(recordedDays: Set<LocalDate>, today: LocalDate): Int {
    if (recordedDays.isEmpty()) return 0
    var cursor = if (today in recordedDays) today else today.minusDays(1)
    var streak = 0
    while (cursor in recordedDays) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}
