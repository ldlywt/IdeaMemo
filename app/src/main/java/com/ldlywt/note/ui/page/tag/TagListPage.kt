package com.ldlywt.note.ui.page.tag

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.home.clickable
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.sortedByPreference
import com.ldlywt.note.utils.toDate
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * 标签页（重新设计）：
 * 1. 搜索框 + 排序按钮：输入即过滤；排序在本页内循环「按篇数 / 拼音 / 最近使用」，
 *    拼音与最近使用沿用既有 [TagSortMode] 语义，不改全局添加标签的排序偏好
 * 2. 概览头卡：标签总数 / 分类数 / 覆盖笔记数；有空标签时附清理入口（跳 AI 页标签清理）
 * 3. 热门标签：按篇数取前 8 横滑大卡（可用标签不足 5 个时不显示）
 * 4. 置顶标签横向胶囊、年份入口胶囊
 * 5. 一级分类分组卡：可折叠，默认每组显示前 5 个，可「展开全部」
 * 点击进标签详情，长按重命名，与改版前一致。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun TagListPage(
    navController: NavHostController,
    onOpenDrawer: (() -> Unit)? = null
) {
    val tagList = LocalTags.current.filter { it.tag.isNotBlank() }
    val noteViewModel: NoteViewModel = LocalMemosViewModel.current
    val allYears = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()
    var renamingTag by remember { mutableStateOf<Tag?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(TagPageSort.COUNT) }
    // 每个一级分组的展开状态（默认折叠，只显示前 5 个）
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    val pinnedTags = remember(tagList) {
        tagList.filter { it.isCollected }.sortedByDescending { it.count }
    }
    // 热门标签：真实篇数前 8，空标签不参与
    val hotTags = remember(tagList) {
        tagList.filter { it.count > 0 }
            .sortedWith(compareByDescending<Tag> { it.count }.thenBy { it.tag })
            .take(HOT_TAG_COUNT)
    }
    val emptyTagCount = remember(tagList) { tagList.count { it.count <= 0 } }
    // 按一级目录分组，组间顺序随当前排序方式
    val groupedTags = remember(tagList, sortMode) {
        val groups = tagList.groupBy { it.tag.substringBefore("/") }.toList()
        when (sortMode) {
            TagPageSort.COUNT -> groups.sortedWith(
                compareByDescending<Pair<String, List<Tag>>> { (_, tags) -> tags.sumOf { it.count } }
                    .thenBy { it.first }
            )
            TagPageSort.PINYIN -> groups.sortedWith { a, b ->
                pinyinCollator.compare(
                    a.first.removePrefix("#"),
                    b.first.removePrefix("#")
                )
            }
            TagPageSort.RECENT -> groups.sortedByDescending { (_, tags) ->
                tags.maxOfOrNull { it.updateTime } ?: 0L
            }
        }
    }
    // 搜索结果：全路径匹配，平铺展示，顺序随当前排序方式
    val searchResults = remember(searchQuery, tagList, sortMode) {
        if (searchQuery.isBlank()) emptyList()
        else sortTags(
            tagList.filter {
                it.tag.removePrefix("#").contains(searchQuery.trim(), ignoreCase = true)
            },
            sortMode
        )
    }
    val isSearching = searchQuery.isNotBlank()

    LaunchedEffect(key1 = Unit) {
        allYears.clear()
        allYears.addAll(noteViewModel.getAllDistinctYears())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = { navController.debouncedPopBackStack() },
            text = stringResource(R.string.tag),
            menuOnClick = onOpenDrawer,
        )

        // 搜索框 + 排序按钮：常驻标题栏下方
        TagSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            sortMode = sortMode,
            onSortClick = { sortMode = sortMode.next() }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 6.dp, start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            if (isSearching) {
                // 搜索模式：匹配标签平铺展示
                item {
                    TagSearchResults(
                        results = searchResults,
                        query = searchQuery,
                        onTagClick = { tag -> navController.navigate(Screen.TagDetail(tag.tag)) },
                        onTagLongClick = { renamingTag = it }
                    )
                }
                item { Spacer(Modifier.height(60.dp)) }
                return@LazyColumn
            }
            // 1. 概览头卡
            item {
                TagOverviewHeader(tagList)
            }
            // 2. 空标签清理入口（接 AI 页既有标签清理，不在本页新造删除逻辑）
            if (emptyTagCount > 0) {
                item {
                    EmptyTagCleanupCard(
                        emptyCount = emptyTagCount,
                        onClick = { navController.navigate(Screen.AiSummary) }
                    )
                }
            }
            // 3. 热门标签横滑大卡（标签太少时不显示）
            if (hotTags.size >= HOT_TAG_MIN) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TagSectionHeader(
                            icon = Icons.Outlined.LocalFireDepartment,
                            title = stringResource(R.string.tag_page_hot),
                            accent = semanticColor(
                                light = Color(0xFFB97A0F),
                                dark = Color(0xFFF2C14E)
                            )
                        )
                        HotTagRow(
                            tags = hotTags,
                            onTagClick = { navController.navigate(Screen.TagDetail(it.tag)) },
                            onTagLongClick = { renamingTag = it }
                        )
                    }
                }
            }
            // 4. 置顶标签
            if (pinnedTags.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TagSectionHeader(
                            icon = Icons.Rounded.PushPin,
                            title = stringResource(R.string.tag_page_pinned),
                            accent = LocalAppPalette.current.primary
                        )
                        PinnedTagRow(
                            tags = pinnedTags,
                            onTagClick = { navController.navigate(Screen.TagDetail(it.tag)) }
                        )
                    }
                }
            }
            // 5. 年份入口
            if (allYears.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TagSectionHeader(
                            icon = Icons.Outlined.CalendarMonth,
                            title = stringResource(R.string.tag_page_years),
                            accent = semanticColor(
                                light = Color(0xFF1E7FB8),
                                dark = Color(0xFF5AB0E6)
                            )
                        )
                        YearChipsRow(
                            years = allYears,
                            onYearClick = { year -> navController.navigate(Screen.YearDetail(year)) }
                        )
                    }
                }
            }
            // 6. 分类分组卡（可折叠）
            groupedTags.forEach { (parentTag, tags) ->
                item(key = parentTag) {
                    TagGroupCard(
                        parentTag = parentTag.removePrefix("#"),
                        parentKey = parentTag,
                        tags = tags,
                        sortMode = sortMode,
                        expanded = expandedGroups[parentTag] ?: false,
                        onToggleExpand = { expandedGroups[parentTag] = !(expandedGroups[parentTag] ?: false) },
                        onTagClick = { tag ->
                            navController.navigate(Screen.TagDetail(tag.tag))
                        },
                        onTagLongClick = { tag ->
                            renamingTag = tag
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(60.dp)) }
        }
    }

    renamingTag?.let { tag ->
        TagRenameDialog(
            tagName = tag.tag,
            visible = true,
            onDismissRequest = { renamingTag = null },
            onConfirm = { newName ->
                renamingTag = null
                scope.launch { noteViewModel.renameTag(tag.tag, newName) }
            }
        )
    }
}

/** 本页排序方式：默认按篇数（改版前行为），拼音/最近使用沿用既有标签排序语义。 */
private enum class TagPageSort {
    COUNT, PINYIN, RECENT;

    fun next(): TagPageSort = when (this) {
        COUNT -> PINYIN
        PINYIN -> RECENT
        RECENT -> COUNT
    }
}

/** 中文拼音比较器，与 [TagSortMode.PINYIN] 的实现保持一致。 */
private val pinyinCollator: Collator = Collator.getInstance(Locale.CHINA).apply {
    strength = Collator.SECONDARY
}

private fun sortTags(tags: List<Tag>, mode: TagPageSort): List<Tag> = when (mode) {
    TagPageSort.COUNT -> tags.sortedWith(
        compareByDescending<Tag> { it.count }.thenBy { it.tag }
    )
    TagPageSort.PINYIN -> tags.sortedByPreference(TagSortMode.PINYIN)
    TagPageSort.RECENT -> tags.sortedWith(
        compareByDescending<Tag> { it.updateTime }.thenByDescending { it.count }
    )
}

@Composable
private fun tagCardColor(): Color {
    val palette = LocalAppPalette.current
    return if (palette.isDark) SaltTheme.colors.subBackground else Color.White
}

/** 统一白卡：圆角 20 + 柔和阴影（深色走主题 subBackground）。 */
@Composable
private fun Modifier.tagCard(): Modifier = this
    .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), clip = false)
    .clip(RoundedCornerShape(20.dp))
    .background(tagCardColor())

/** 语义分色（明暗适配），强调色本身仍跟随主题 primary。 */
@Composable
private fun semanticColor(light: Color, dark: Color): Color =
    if (LocalAppPalette.current.isDark) dark else light

/**
 * 标签圆点色：一组固定语义色（明暗适配），按标签名哈希稳定取色，
 * 与抽屉 chip 的 tagDotColor 同一色组，同一标签两处同色。
 */
@Composable
private fun tagDotColor(tag: String): Color {
    val isDark = LocalAppPalette.current.isDark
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

/** 40dp 圆角方形浅底 + 同色线性图标（统一设计语言）。 */
@Composable
private fun TagIconChip(icon: ImageVector, accent: Color) {
    val isDark = LocalAppPalette.current.isDark
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** 区块标题：40dp 图标块 + 标题。 */
@Composable
private fun TagSectionHeader(icon: ImageVector, title: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TagIconChip(icon = icon, accent = accent)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text
        )
    }
}

/** 概览头卡：40dp 图标块 + 标签总数 + 分类数与覆盖笔记数副行。 */
@Composable
private fun TagOverviewHeader(tagList: List<Tag>) {
    val palette = LocalAppPalette.current
    val categories = remember(tagList) {
        tagList.map { it.tag.substringBefore("/") }.distinct().size
    }
    val covered = remember(tagList) { tagList.sumOf { it.count } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tagCard()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TagIconChip(icon = Icons.Outlined.Label, accent = palette.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = stringResource(R.string.tag_page_total, tagList.size),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.tag_page_sub, categories, covered),
                fontSize = 11.5.sp,
                color = SaltTheme.colors.subText
            )
        }
    }
}

/** 空标签清理入口卡：点击跳 AI 页既有「标签清理」，本页不直接删除。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmptyTagCleanupCard(emptyCount: Int, onClick: () -> Unit) {
    val accent = semanticColor(light = Color(0xFFA85D5D), dark = Color(0xFFD98E8E))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tagCard()
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TagIconChip(icon = Icons.Outlined.DeleteSweep, accent = accent)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.tag_page_empty, emptyCount),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.ai_task_simplify),
                fontSize = 11.5.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

/** 热门标签横滑大卡：标签色浅底渐变 + 图标块 + 标签名 + 篇数，点击/长按与列表一致。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HotTagRow(
    tags: List<Tag>,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit
) {
    val isDark = LocalAppPalette.current.isDark
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tags.forEachIndexed { index, tag ->
            val accent = tagDotColor(tag.tag)
            Column(
                modifier = Modifier
                    .width(136.dp)
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), clip = false)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = if (isDark) 0.30f else 0.20f),
                                accent.copy(alpha = if (isDark) 0.12f else 0.06f)
                            )
                        )
                    )
                    .border(
                        width = 0.5.dp,
                        color = accent.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .combinedClickable(
                        onClick = { onTagClick(tag) },
                        onLongClick = { onTagLongClick(tag) }
                    )
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tagCardColor().copy(alpha = 0.75f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Label,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "#${index + 1}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent.copy(alpha = 0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = tag.tag.removePrefix("#"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.calendar_note_count, tag.count),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 11.5.sp,
                    color = SaltTheme.colors.subText
                )
            }
        }
    }
}

/** 置顶标签：横向滚动胶囊，彩色圆点 + 主色强调。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedTagRow(
    tags: List<Tag>,
    onTagClick: (Tag) -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tags.forEach { tag ->
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.soft)
                    .border(
                        width = 0.5.dp,
                        color = palette.primary.copy(alpha = 0.18f),
                        shape = CircleShape
                    )
                    .combinedClickable(onClick = { onTagClick(tag) })
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tagDotColor(tag.tag))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = tag.tag.removePrefix("#"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = tag.count.toString(),
                    maxLines = 1,
                    softWrap = false,
                    fontSize = 11.sp,
                    color = palette.primary.copy(alpha = 0.7f)
                )
            }
        }
    }
}

/** 年份入口：横向滚动白卡小胶囊，带日历图标。 */
@Composable
private fun YearChipsRow(
    years: List<String>,
    onYearClick: (String) -> Unit
) {
    val accent = semanticColor(light = Color(0xFF1E7FB8), dark = Color(0xFF5AB0E6))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        years.forEach { year ->
            Row(
                modifier = Modifier
                    .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(tagCardColor())
                    .clickable(showRipple = false) { onYearClick(year) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = year,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SaltTheme.colors.text
                )
            }
        }
    }
}

/**
 * 一级分组卡：组标题（40dp 标签色图标块 + 名称 + 组总数徽章，标题可点击折叠）+ 行式标签列表。
 * 默认只显示前 [PREVIEW_TAG_COUNT] 个，更多时底部有「展开全部 / 收起」行。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagGroupCard(
    parentTag: String,
    parentKey: String,
    tags: List<Tag>,
    sortMode: TagPageSort,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit,
) {
    val palette = LocalAppPalette.current
    val sortedTags = remember(tags, sortMode) { sortTags(tags, sortMode) }
    val groupTotal = remember(tags) { tags.sumOf { it.count } }
    val visibleTags = if (expanded || sortedTags.size <= PREVIEW_TAG_COUNT) sortedTags
    else sortedTags.take(PREVIEW_TAG_COUNT)
    val hasMore = sortedTags.size > PREVIEW_TAG_COUNT

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tagCard()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // 组标题：整体可点击切换折叠
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onToggleExpand)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TagIconChip(icon = Icons.Outlined.Label, accent = tagDotColor(parentKey))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = parentTag,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = groupTotal.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.soft)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            // 折叠/展开箭头（组内无更多内容时不显示）
            if (hasMore || expanded) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp
                    else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        // 行式标签列表（折叠时只显示前几个）
        visibleTags.forEachIndexed { index, tag ->
            TagListRow(
                tag = tag,
                showDivider = index != visibleTags.lastIndex,
                onClick = { onTagClick(tag) },
                onLongClick = { onTagLongClick(tag) }
            )
        }
        // 展开全部 / 收起
        if (hasMore) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = onToggleExpand)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expanded) stringResource(R.string.tag_group_collapse)
                    else stringResource(R.string.tag_group_expand, sortedTags.size),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.primary
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp
                    else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/** 组内默认显示的标签行数，超出折叠。 */
private const val PREVIEW_TAG_COUNT = 5

/** 热门标签最多展示个数，及显示该区所需的最少可用标签数。 */
private const val HOT_TAG_COUNT = 8
private const val HOT_TAG_MIN = 5

/**
 * 组内标签行：彩色圆点（与抽屉 chip 同色组）+ 名称/最近使用日期 + 篇数徽章 + 箭头。
 * 点击进入标签详情，长按重命名；0 篇空标签整体灰显。
 * 最近使用日期取 Tag.updateTime（笔记保存触及该标签时刷新，与「最近使用」排序同源）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagListRow(
    tag: Tag,
    showDivider: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    displayNameOverride: String? = null,
) {
    val palette = LocalAppPalette.current
    val isEmpty = tag.count <= 0
    val displayName = displayNameOverride ?: tag.tag.removePrefix("#").substringAfter("/")

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (isEmpty) SaltTheme.colors.subText.copy(alpha = 0.4f)
                        else tagDotColor(tag.tag)
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = displayName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isEmpty) SaltTheme.colors.subText else SaltTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tag.isCollected) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                if (tag.updateTime > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tag.updateTime.toDate(),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 11.sp,
                        color = SaltTheme.colors.subText.copy(alpha = 0.8f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = tag.count.toString(),
                maxLines = 1,
                softWrap = false,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isEmpty) {
                    SaltTheme.colors.subText.copy(alpha = 0.7f)
                } else {
                    SaltTheme.colors.subText
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SaltTheme.colors.subText.copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp)
                    .height(0.5.dp)
                    .background(SaltTheme.colors.subText.copy(alpha = 0.08f))
            )
        }
    }
}

/** 搜索栏：白卡搜索框（输入即过滤）+ 排序按钮（点击循环切换排序方式）。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    sortMode: TagPageSort,
    onSortClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp), clip = false)
                .clip(RoundedCornerShape(16.dp))
                .background(tagCardColor())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 搜索图标：圆底托 + 描边放大镜
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.soft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.tag_search_hint),
                        fontSize = 14.sp,
                        color = SaltTheme.colors.subText
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = SaltTheme.colors.text
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                    cursorBrush = SolidColor(palette.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .combinedClickable { onQueryChange("") }
                        .padding(2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        // 排序按钮：图标 + 当前方式，点击循环切换
        Row(
            modifier = Modifier
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp), clip = false)
                .clip(RoundedCornerShape(16.dp))
                .background(tagCardColor())
                .combinedClickable(onClick = onSortClick)
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Sort,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(
                    when (sortMode) {
                        TagPageSort.COUNT -> R.string.tag_sort_count
                        TagPageSort.PINYIN -> R.string.tag_sort_pinyin
                        TagPageSort.RECENT -> R.string.tag_sort_recent
                    }
                ),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = SaltTheme.colors.text,
                maxLines = 1
            )
        }
    }
}

/** 搜索结果：匹配标签平铺成一张白卡，名称显示完整「父/子」路径。 */
@Composable
private fun TagSearchResults(
    results: List<Tag>,
    query: String,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit,
) {
    val palette = LocalAppPalette.current
    if (results.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(palette.soft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SearchOff,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.tag_search_empty, query),
                fontSize = 13.sp,
                color = SaltTheme.colors.subText
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tagCard()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        results.forEachIndexed { index, tag ->
            TagListRow(
                tag = tag,
                showDivider = index != results.lastIndex,
                displayNameOverride = tag.tag.removePrefix("#"),
                onClick = { onTagClick(tag) },
                onLongClick = { onTagLongClick(tag) }
            )
        }
    }
}
