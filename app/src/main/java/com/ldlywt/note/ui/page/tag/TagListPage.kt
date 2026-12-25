package com.ldlywt.note.ui.page.tag

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.home.clickable
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.component.TitleBar
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

/**
 * 标签页（重新设计）：
 * 1. 搜索框：输入即过滤，匹配标签平铺展示
 * 2. 概览头卡：标签总数 / 分类数 / 覆盖笔记数
 * 3. 置顶标签：横向胶囊，一键直达
 * 4. 时间维度：横向年份胶囊
 * 5. 分类分组卡：可折叠，默认每组显示前 5 个，可「展开全部」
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
    // 每个一级分组的展开状态（默认折叠，只显示前 5 个）
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    val pinnedTags = remember(tagList) {
        tagList.filter { it.isCollected }.sortedByDescending { it.count }
    }
    // 按一级目录分组，组间按覆盖笔记数从多到少，同数量按名称
    val groupedTags = remember(tagList) {
        tagList.groupBy { it.tag.substringBefore("/") }
            .toList()
            .sortedWith(
                compareByDescending<Pair<String, List<Tag>>> { (_, tags) -> tags.sumOf { it.count } }
                    .thenBy { it.first }
            )
    }
    // 搜索结果：全路径匹配，平铺展示
    val searchResults = remember(searchQuery, tagList) {
        if (searchQuery.isBlank()) emptyList()
        else tagList.filter {
            it.tag.removePrefix("#").contains(searchQuery.trim(), ignoreCase = true)
        }.sortedByDescending { it.count }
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

        // 搜索框：常驻标题栏下方，图标用首页右上角的圆底样式
        TagSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
            // 2. 置顶标签
            if (pinnedTags.isNotEmpty()) {
                item {
                    PinnedTagRow(
                        tags = pinnedTags,
                        onTagClick = { navController.navigate(Screen.TagDetail(it.tag)) }
                    )
                }
            }
            // 3. 年份入口
            if (allYears.isNotEmpty()) {
                item {
                    YearChipsRow(
                        years = allYears,
                        onYearClick = { year -> navController.navigate(Screen.YearDetail(year)) }
                    )
                }
            }
            // 4. 分类分组卡（可折叠）
            groupedTags.forEach { (parentTag, tags) ->
                item(key = parentTag) {
                    TagGroupCard(
                        parentTag = parentTag.removePrefix("#"),
                        tags = tags,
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

@Composable
private fun tagCardColor(): Color {
    val palette = LocalAppPalette.current
    return if (palette.isDark) SaltTheme.colors.subBackground else Color.White
}

/** 概览头卡：圆形图标 + 标签总数 + 分类数与覆盖笔记数副行。 */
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
            .clip(RoundedCornerShape(16.dp))
            .background(tagCardColor())
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.soft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Label,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp)
            )
        }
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

/** 置顶标签：横向滚动胶囊，主色描边强调。 */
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
                    .clip(RoundedCornerShape(50))
                    .background(palette.soft)
                    .combinedClickable(onClick = { onTagClick(tag) })
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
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
                    fontSize = 11.sp,
                    color = palette.primary.copy(alpha = 0.7f)
                )
            }
        }
    }
}

/** 年份入口：横向滚动小胶囊，带日历图标。 */
@Composable
private fun YearChipsRow(
    years: List<String>,
    onYearClick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        years.forEach { year ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tagCardColor())
                    .clickable(showRipple = false) { onYearClick(year) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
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
 * 一级分组卡：组标题（主色竖条 + 名称 + 组总数，标题可点击折叠）+ 行式标签列表。
 * 默认只显示前 [PREVIEW_TAG_COUNT] 个，更多时底部有「展开全部 / 收起」行。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagGroupCard(
    parentTag: String,
    tags: List<Tag>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit,
) {
    val palette = LocalAppPalette.current
    val sortedTags = remember(tags) { tags.sortedByDescending { it.count } }
    val groupTotal = remember(tags) { tags.sumOf { it.count } }
    val visibleTags = if (expanded || sortedTags.size <= PREVIEW_TAG_COUNT) sortedTags
    else sortedTags.take(PREVIEW_TAG_COUNT)
    val hasMore = sortedTags.size > PREVIEW_TAG_COUNT

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tagCardColor())
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // 组标题：整体可点击切换折叠
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onToggleExpand)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 15.dp)
                    .background(palette.primary, RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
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
            }
        }
    }
}

/** 组内默认显示的标签行数，超出折叠。 */
private const val PREVIEW_TAG_COUNT = 5

/** 组内标签行：名称 + 右侧数量徽章 + 箭头，点击进入标签详情，长按重命名。 */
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
    val displayName = displayNameOverride ?: tag.tag.removePrefix("#").substringAfter("/")

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(palette.primary.copy(alpha = 0.55f), CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = displayName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (tag.count > 0) {
                Text(
                    text = tag.count.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SaltTheme.colors.subText.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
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
                    .height(0.5.dp)
                    .background(SaltTheme.colors.subText.copy(alpha = 0.08f))
            )
        }
    }
}

/** 标签搜索框：常驻卡片造型，搜索图标与首页右上角一致的圆底样式，输入即过滤。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val palette = LocalAppPalette.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tagCardColor())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 搜索图标：圆底托 + 描边放大镜，与首页右上角按钮同款
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(SaltTheme.colors.subBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = SaltTheme.colors.text,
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
}

/** 搜索结果：匹配标签平铺成一张卡片，名称显示完整「父/子」路径。 */
@Composable
private fun TagSearchResults(
    results: List<Tag>,
    query: String,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit,
) {
    if (results.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.SearchOff,
                contentDescription = null,
                tint = SaltTheme.colors.subText.copy(alpha = 0.5f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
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
            .clip(RoundedCornerShape(16.dp))
            .background(tagCardColor())
            .padding(horizontal = 14.dp, vertical = 6.dp)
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
