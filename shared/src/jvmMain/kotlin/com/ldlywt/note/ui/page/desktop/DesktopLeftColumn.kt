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
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.graphics.Color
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
 * 桌面左栏 v3（参考图版气质：克制冷灰、窄而安静；中/右栏仍为 v2）。
 *
 * 位置：shared 的 jvmMain——只参与桌面 target 编译，Android 完全看不到本文件，
 * 手机端抽屉（MainScreen DrawerContent）路径不变。所有数字均为真实数据：
 * 笔记/收藏数来自 LocalMemosState，标签数与每行计数来自 LocalTags（Tag.count），
 * 回收站数来自 NoteViewModel.deletedNotes，无标签数来自 getNotesWithoutTagFlow，
 * 热力图与连续记录天数按笔记 createTime 现算（与手机抽屉 streak 同口径）。
 *
 * v3 视觉：冷灰底（浅 #F0F2F4 / 深 #15171B）、无渐变无卡片描边、导航图标
 * 统一灰色、计数为右侧纯文字（无胶囊）；选中态为更深一阶冷灰底 + 主题色
 * 图标/计数点缀（LocalAppPalette.primary），标签小圆点保留语义色。
 * 结构：品牌行（小方标 + 名称 + 已记录篇数）→ 搜索行（Ctrl+F）→
 * 主导航（带计数）→ 发现与工具 → 热力图（无卡收敛版，近 17 周 +
 * 连续记录天数）→ #标签分组树（彩色点/计数/子标签展开，点击中栏过滤，
 * 拖拽打标落点登记，右键置顶/重命名/层级/删除）→ 底部固定同步状态指示。
 */

/** 热力图周数：17 周在 216–340dp 栏宽内格子约 8–15dp，可读且不横滚。 */
private const val HEAT_WEEKS = 17

@Composable
internal fun DesktopLeftColumn(
    navController: NavHostController,
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
    filterTag: String?,
    onTagFilter: (String) -> Unit,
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
        // 按规范名去重：历史数据可能同时存在「深圳」和「#深圳」两行，
        // 不去重会拼出两棵同 path 的子树，让 LazyColumn 的 key 重复直接崩溃。
        rawTags.filter { it.tag.isNotBlank() && !it.isCityTag }
            .distinctBy { com.ldlywt.note.utils.TopicUtils.canonicalTag(it.tag) }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(sidebarBackground(AppTheme.isDarkTheme))
    ) {
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
    ) {
        item {
            DesktopBrandRow(
                noteCount = noteCount,
                proActivated = proActivated,
                onOpenPro = { navController.navigate(Screen.DonatePage) },
            )
            Spacer(Modifier.height(12.dp))
            DesktopSearchRow(onClick = { navController.navigate(Screen.Search) })
        }
        item {
            Spacer(Modifier.height(16.dp))
            Column {
                DesktopNavRow(
                    label = stringResource(Res.string.nav_home),
                    icon = Icons.Outlined.Home,
                    count = noteCount,
                    // 标签过滤中时「笔记」不亮选中底，选中态只落在标签行/收藏上
                    selected = section == DesktopSection.NOTES && filterTag == null,
                    onClick = { onSectionChange(DesktopSection.NOTES) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.nav_tag),
                    icon = Icons.AutoMirrored.Outlined.Label,
                    count = allTags.size,
                    selected = section == DesktopSection.TAGS,
                    onClick = { onSectionChange(DesktopSection.TAGS) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.nav_calendar),
                    icon = Icons.Outlined.Event,
                    count = null,
                    selected = section == DesktopSection.CALENDAR,
                    onClick = { onSectionChange(DesktopSection.CALENDAR) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.tab_review),
                    icon = Icons.Outlined.Explore,
                    count = null,
                    selected = section == DesktopSection.REVIEW,
                    onClick = { onSectionChange(DesktopSection.REVIEW) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.home_tab_ai),
                    icon = Icons.Outlined.Bolt,
                    count = null,
                    selected = section == DesktopSection.AI,
                    onClick = { onSectionChange(DesktopSection.AI) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.nav_settings),
                    icon = Icons.Outlined.Settings,
                    count = null,
                    selected = section == DesktopSection.SETTINGS,
                    onClick = { onSectionChange(DesktopSection.SETTINGS) },
                )
            }
        }
        item {
            Spacer(Modifier.height(18.dp))
            DesktopSectionTitle(title = stringResource(Res.string.drawer_discover))
            Column {
                DesktopNavRow(
                    label = stringResource(Res.string.nav_favorite),
                    icon = Icons.Outlined.Star,
                    count = collectedCount,
                    selected = filterTag == COLLECTED_KEY,
                    onClick = { onTagFilter(COLLECTED_KEY) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.home_tab_statistics),
                    icon = Icons.Outlined.BarChart,
                    count = null,
                    selected = false,
                    onClick = { navController.navigate(Screen.Statistics) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.recycle_bin),
                    icon = Icons.Outlined.DeleteOutline,
                    count = deletedNotes.size,
                    selected = false,
                    onClick = { navController.navigate(Screen.RecycleBin) },
                )
                DesktopNavRow(
                    label = stringResource(Res.string.gallery),
                    icon = Icons.Outlined.Photo,
                    count = null,
                    selected = false,
                    onClick = { navController.navigate(Screen.Gallery) },
                )
            }
        }
        item {
            Spacer(Modifier.height(18.dp))
            DesktopHeatSection(dayCounts = dayCounts, streakDays = streakDays)
        }
        item {
            Spacer(Modifier.height(18.dp))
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
                    selected = filterTag == NO_TAG_KEY,
                    onClick = { onTagFilter(NO_TAG_KEY) },
                )
            }
        }
        if (visibleTagRows.isEmpty() && noTagNotes.isEmpty()) {
            item {
                Text(
                    text = stringResource(Res.string.desktop_no_tags_hint),
                    fontSize = 12.sp,
                    color = AppTheme.colors.subText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
        items(visibleTagRows, key = { (node, depth) -> "${node.tag.tag}@$depth" }) { (node, depth) ->
            DesktopTagRow(
                node = node,
                depth = depth,
                expanded = node.path in expandedTags,
                selected = filterTag == node.tag.tag,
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
            Spacer(Modifier.height(16.dp))
        }
    }
    // 同步状态指示固定在左栏底部（不随标签列表滚动）：
    // 已同步/同步中/冲突/失败重试/未配置，点击按状态进引导、冲突、重试或历史。
    HorizontalDivider(color = AppTheme.colors.stroke)
    DesktopSyncIndicator(
        state = syncState,
        onClick = onSyncClick,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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

/** 左栏收起版（860–1150dp 与窄窗）：小方标 + 导航图标轨，选中态同款冷灰底。 */
@Composable
internal fun DesktopLeftRail(
    section: DesktopSection,
    onSectionChange: (DesktopSection) -> Unit,
    syncState: SyncState,
    onSyncClick: () -> Unit,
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
            .background(sidebarBackground(AppTheme.isDarkTheme))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = stringResource(Res.string.app_name),
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        items.forEach { (target, icon, labelRes) ->
            val selected = section == target
            val interactionSource = remember { MutableInteractionSource() }
            val hovered by interactionSource.collectIsHoveredAsState()
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        when {
                            selected -> sidebarSelected(AppTheme.isDarkTheme)
                            hovered -> AppTheme.colors.subText.copy(alpha = 0.08f)
                            else -> Color.Transparent
                        }
                    )
                    .hoverable(interactionSource)
                    .clickable { onSectionChange(target) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(labelRes),
                    tint = if (selected) palette.primary else AppTheme.colors.subText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        DesktopSyncRailButton(state = syncState, onClick = onSyncClick)
    }
}

/** v3 冷灰底：浅色 #F0F2F4 / 深色 #15171B，比中栏背景深一阶、偏冷。 */
private fun sidebarBackground(isDark: Boolean): Color =
    if (isDark) Color(0xFF15171B) else Color(0xFFF0F2F4)

/** v3 选中底：比侧边栏底再深一阶的冷灰，不用主题色整行铺满。 */
private fun sidebarSelected(isDark: Boolean): Color =
    if (isDark) Color(0xFF262A31) else Color(0xFFE1E7ED)

/**
 * 品牌行：28dp 主题色小方标（App 无账号/头像数据，不造假图）+ 名称 +
 * 已记录笔记数（真实计数，0 篇如实提示）+ PRO 徽章（仅已激活）。
 * 整行点击进 Pro 页，与手机抽屉头部一致；设置在主导航里，不再重复齿轮。
 */
@Composable
private fun DesktopBrandRow(
    noteCount: Int,
    proActivated: Boolean,
    onOpenPro: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenPro)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.app_name),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.text,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (proActivated) {
                    Spacer(Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFF5B942))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(9.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "PRO",
                            maxLines = 1,
                            softWrap = false,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                }
            }
            Text(
                text = if (noteCount > 0) {
                    stringResource(Res.string.desktop_recorded_notes, noteCount)
                } else {
                    stringResource(Res.string.desktop_no_notes_yet)
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 11.sp,
                color = AppTheme.colors.subText,
            )
        }
    }
}

/**
 * 搜索行：细描边浅底的安静入口，点击进全屏搜索（与 Ctrl+F / 工具栏同路），
 * 右侧纯文字快捷键提示，不做浮层快速查找，避免与中栏 v2 布局叠床架屋。
 */
@Composable
private fun DesktopSearchRow(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (hovered) {
                    AppTheme.colors.subText.copy(alpha = 0.10f)
                } else {
                    AppTheme.colors.subBackground.copy(alpha = 0.65f)
                }
            )
            .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(8.dp))
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(Res.string.search_hint),
            tint = AppTheme.colors.subText,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = stringResource(Res.string.search_hint),
            maxLines = 1,
            softWrap = false,
            fontSize = 12.5.sp,
            color = AppTheme.colors.subText,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "Ctrl+F",
            maxLines = 1,
            softWrap = false,
            fontSize = 10.5.sp,
            color = AppTheme.colors.subText.copy(alpha = 0.75f),
        )
    }
}

/**
 * 热力图（v3 无卡收敛版）：小字标题行 + 近 [HEAT_WEEKS] 周格子（周一为
 * 一周之首），色阶取 palette.heat（主题色点缀），分级阈值与
 * NoteViewModel.convertToLevelMap 一致（1–2 / 3–4 / 5–7 / 8+）。
 * 悬停格子时标题行右侧显示该日日期与篇数，移开恢复区间说明；
 * 底部一行连续记录天数（0 天如实提示，不显示假 streak）+ 少→多图例。
 */
@Composable
private fun DesktopHeatSection(dayCounts: Map<LocalDate, Int>, streakDays: Int) {
    val palette = LocalAppPalette.current
    val today = remember { LocalDate.now() }
    val startDate = remember(today) { heatStartDate(today) }
    var hoveredDate by remember { mutableStateOf<LocalDate?>(null) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.drawer_heat_title),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = AppTheme.colors.subText,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = hoveredDate?.let { date ->
                    stringResource(
                        Res.string.desktop_heat_day,
                        date.format(dateFormatter),
                        dayCounts[date] ?: 0,
                    )
                } ?: stringResource(Res.string.desktop_heat_range, HEAT_WEEKS),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 10.5.sp,
                color = AppTheme.colors.subText,
            )
        }
        Spacer(Modifier.height(8.dp))
        DesktopHeatGrid(
            dayCounts = dayCounts,
            today = today,
            startDate = startDate,
            onHoverDate = { hoveredDate = it },
        )
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = if (streakDays > 0) palette.primary else AppTheme.colors.subText,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = if (streakDays > 0) {
                    stringResource(Res.string.desktop_streak_days, streakDays)
                } else {
                    stringResource(Res.string.desktop_streak_none)
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 11.5.sp,
                fontWeight = if (streakDays > 0) FontWeight.SemiBold else FontWeight.Normal,
                color = if (streakDays > 0) AppTheme.colors.text else AppTheme.colors.subText,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.drawer_heat_less),
                fontSize = 9.5.sp,
                color = AppTheme.colors.subText,
            )
            Spacer(Modifier.width(3.dp))
            listOf(0, 1, 3, 5, 8).forEach { sampleCount ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(heatColor(sampleCount, palette)),
                )
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = stringResource(Res.string.drawer_heat_more),
                fontSize = 9.5.sp,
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
    count <= 0 -> if (palette.isDark) Color(0xFF23272E) else Color(0xFFDFE5EB)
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
    onHoverDate: (LocalDate?) -> Unit,
) {
    val palette = LocalAppPalette.current
    val containerSource = remember { MutableInteractionSource() }
    val containerHovered by containerSource.collectIsHoveredAsState()
    // 指针离开热力图后，标题行右侧恢复为区间说明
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
                                        if (date == today) {
                                            Modifier.border(
                                                1.5.dp,
                                                palette.primary,
                                                RoundedCornerShape(3.dp),
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .hoverable(cellSource),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 分组标题行：11sp 灰色小字 + 纯文字计数 + 可选展开/收起全部（幽灵图标）。 */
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
            .padding(start = 8.dp, end = 4.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            maxLines = 1,
            softWrap = false,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = AppTheme.colors.subText,
        )
        if (count != null) {
            Spacer(Modifier.width(5.dp))
            Text(
                text = count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                color = AppTheme.colors.subText.copy(alpha = 0.75f),
            )
        }
        Spacer(Modifier.weight(1f))
        if (trailingIcon != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onTrailingClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = AppTheme.colors.subText,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * 导航行（v3）：统一灰色图标 + 13.5sp 标签 + 右侧纯文字计数（有真实计数
 * 才传，0 也如实显示）；选中态为深一阶冷灰底 + 主题色图标/计数，
 * 未选中悬停浅灰底。不再用语义分色图标与计数胶囊。
 */
@Composable
private fun DesktopNavRow(
    label: String,
    icon: ImageVector,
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
            .clip(RoundedCornerShape(7.dp))
            .background(
                when {
                    selected -> sidebarSelected(AppTheme.isDarkTheme)
                    hovered -> AppTheme.colors.subText.copy(alpha = 0.07f)
                    else -> Color.Transparent
                }
            )
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.primary else AppTheme.colors.subText,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = AppTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    palette.primary
                } else {
                    AppTheme.colors.subText.copy(alpha = 0.85f)
                },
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
                .clip(RoundedCornerShape(7.dp))
                .background(
                    when {
                        isDropHover -> palette.primary.copy(alpha = 0.20f)
                        selected -> sidebarSelected(AppTheme.isDarkTheme)
                        hovered -> AppTheme.colors.subText.copy(alpha = 0.06f)
                        else -> Color.Transparent
                    }
                )
                .then(
                    if (isDropHover) {
                        Modifier.border(1.dp, palette.primary, RoundedCornerShape(7.dp))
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
                    start = (4 + depth * 14).dp,
                    end = 8.dp,
                    top = 6.dp,
                    bottom = 6.dp,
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
                    .size(7.dp)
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
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = AppTheme.colors.text,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = node.tag.count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    palette.primary
                } else {
                    AppTheme.colors.subText.copy(alpha = 0.85f)
                },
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
            .clip(RoundedCornerShape(7.dp))
            .background(
                when {
                    selected -> sidebarSelected(AppTheme.isDarkTheme)
                    hovered -> AppTheme.colors.subText.copy(alpha = 0.06f)
                    else -> Color.Transparent
                }
            )
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(start = 26.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.subText.copy(alpha = 0.5f)),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.no_tag),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = AppTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = count.toString(),
            maxLines = 1,
            softWrap = false,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                palette.primary
            } else {
                AppTheme.colors.subText.copy(alpha = 0.85f)
            },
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
