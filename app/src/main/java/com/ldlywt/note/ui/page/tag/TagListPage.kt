package com.ldlywt.note.ui.page.tag

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.component.DesignMono
import com.ldlywt.note.component.DesignRow
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.home.clickable
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.dialogEnterTransition
import com.ldlywt.note.ui.motion.dialogExitTransition
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.motion.rememberMotionHaptics
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.sortedByPreference
import com.ldlywt.note.utils.toDate
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 标签页（快速定位版）：
 * 1. 标题 + 总数小字；粘性搜索框（标签名 + 拼音首字母）+ 排序切换（篇数/拼音/最近）
 * 2. 常用区：置顶 + 篇数前列紧凑 chip 云，一屏直达，前三名带名次标记
 * 3. 全部标签：拼音首字母分组（A-Z + #），chip 流式排列，右侧字母索引点击跳组
 * 4. 三档视图：chip 云（默认）/ 紧凑网格 / 紧凑列表
 * 5. 年份入口收一行小 chip；空标签灰显 + 清理入口跳 AI 页
 * 点击进标签详情，长按重命名，与改版前一致（置顶/删除入口不在本页，未新造）。
 */
@OptIn(UnstableSaltApi::class, ExperimentalFoundationApi::class)
@Composable
fun TagListPage(
    navController: NavHostController,
    onOpenDrawer: (() -> Unit)? = null
) {
    val tokens = LocalDensityTokens.current
    val tagList = LocalTags.current.filter { it.tag.isNotBlank() }
    val noteViewModel: NoteViewModel = LocalMemosViewModel.current
    val allYears = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var renamingTag by remember { mutableStateOf<Tag?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(TagPageSort.COUNT) }
    var viewMode by remember { mutableStateOf(TagViewMode.CLOUD) }
    var highlightedLetter by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(highlightedLetter) {
        if (highlightedLetter != null) {
            kotlinx.coroutines.delay(900)
            highlightedLetter = null
        }
    }

    val isSearching = searchQuery.isNotBlank()
    val emptyTagCount = remember(tagList) { tagList.count { it.count <= 0 } }

    // 篇数前三名次（常用区标记用）
    val rankByTag = remember(tagList) {
        tagList.filter { it.count > 0 }
            .sortedWith(compareByDescending<Tag> { it.count }.thenBy { it.tag })
            .take(3)
            .mapIndexed { index, tag -> tag.tag to index + 1 }
            .toMap()
    }
    // 常用区：置顶在前（带图钉），篇数前列补足，一屏看完；标签太少时不显示，避免与全部区重复
    val commonTags = remember(tagList) {
        if (tagList.size <= COMMON_MIN_TOTAL) emptyList()
        else {
            val pinned = tagList.filter { it.isCollected }.sortedByDescending { it.count }
            val rest = tagList.filter { !it.isCollected && it.count > 0 }
                .sortedWith(compareByDescending<Tag> { it.count }.thenBy { it.tag })
            (pinned + rest).take(COMMON_TAG_COUNT)
        }
    }
    // 全部标签：拼音首字母分组 A-Z + #，组内顺序随排序方式
    val letterGroups = remember(tagList, sortMode) {
        tagList.groupBy { tagInitial(it.tag) }
            .toList()
            .sortedWith(compareBy { (letter, _) -> if (letter == "#") "{" else letter })
            .map { (letter, tags) -> letter to sortTags(tags, sortMode) }
    }
    // 搜索结果：标签名或拼音首字母匹配，顺序随排序方式
    val searchResults = remember(searchQuery, tagList, sortMode) {
        val query = searchQuery.trim()
        if (query.isEmpty()) emptyList()
        else sortTags(
            tagList.filter { tag ->
                val name = tag.tag.removePrefix("#")
                name.contains(query, ignoreCase = true) ||
                    tagInitials(name).contains(query.lowercase())
            },
            sortMode
        )
    }

    LaunchedEffect(key1 = Unit) {
        allYears.clear()
        allYears.addAll(noteViewModel.getAllDistinctYears())
    }

    // 计算各字母组头在 LazyColumn 中的 item 下标，供索引条滚动定位
    val groupHeaderIndex = remember(commonTags, allYears.size, emptyTagCount, letterGroups) {
        var index = 1 // AI 标签整理入口行
        if (commonTags.isNotEmpty()) index++
        if (allYears.isNotEmpty()) index++
        if (emptyTagCount > 0) index++
        index++ // 「全部标签」标题行
        letterGroups.mapIndexed { groupIndex, (letter, _) ->
            letter to (index + groupIndex * 2)
        }.toMap()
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
            actions = {
                Text(
                    text = stringResource(R.string.tag_page_total, tagList.size),
                    fontSize = 12.sp,
                    fontFamily = DesignMono,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    softWrap = false
                )
            }
        )

        // 粘性搜索框 + 排序按钮：常驻标题栏下方
        TagSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            sortMode = sortMode,
            onSortClick = { sortMode = sortMode.next() }
        )

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceM),
                contentPadding = PaddingValues(
                    top = tokens.spaceS,
                    start = tokens.spaceL,
                    end = if (isSearching) tokens.spaceL else 38.dp,
                    bottom = tokens.space2Xl
                )
            ) {
                if (isSearching) {
                    // 搜索模式：隐藏常用区与索引条，结果按当前视图展示
                    item {
                        if (searchResults.isEmpty()) {
                            TagSearchEmpty(query = searchQuery.trim())
                        } else {
                            TagCollection(
                                tags = searchResults,
                                viewMode = viewMode,
                                rankByTag = rankByTag,
                                onTagClick = { navController.navigate(Screen.TagDetail(it.tag)) },
                                onTagLongClick = { renamingTag = it }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(60.dp)) }
                    return@LazyColumn
                }

                // 0. AI 标签整理唯一入口（重新设计；薪火/Key 门控与 AI 页一致）
                item {
                    DesignRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = stringResource(R.string.ai_v3_quick_tag),
                        subtitle = stringResource(R.string.ai_v3_quick_tag_desc),
                        endText = stringResource(R.string.ai_hub_tag_badge, tagList.size),
                        highlighted = true,
                        onClick = {
                            scope.launch {
                                when {
                                    !SharedPreferencesUtils.proActivated.first() ->
                                        navController.navigate(Screen.DonatePage) { launchSingleTop = true }
                                    !SharedPreferencesUtils.aiChannelReadyNow() ->
                                        navController.navigate(Screen.AiSettings) { launchSingleTop = true }
                                    else -> navController.navigate(Screen.AiTagOrganize) { launchSingleTop = true }
                                }
                            }
                        },
                    )
                }
                // 1. 常用区 chip 云
                if (commonTags.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceM)) {
                            TagSectionTitle(
                                title = stringResource(R.string.tag_page_common),
                                count = commonTags.size
                            )
                            TagChipCloud(
                                tags = commonTags,
                                rankByTag = rankByTag,
                                onTagClick = { navController.navigate(Screen.TagDetail(it.tag)) },
                                onTagLongClick = { renamingTag = it }
                            )
                        }
                    }
                }
                // 2. 年份入口一行小 chip
                if (allYears.isNotEmpty()) {
                    item {
                        YearChipsRow(
                            years = allYears,
                            onYearClick = { year -> navController.navigate(Screen.YearDetail(year)) }
                        )
                    }
                }
                // 3. 空标签清理小字行（AI 标签整理在薪火计划内：未开启跳薪火计划页）
                if (emptyTagCount > 0) {
                    item {
                        EmptyTagCleanupRow(
                            emptyCount = emptyTagCount,
                            onClick = {
                                scope.launch {
                                    if (SharedPreferencesUtils.proActivated.first()) {
                                        navController.navigate(Screen.AiSummary)
                                    } else {
                                        navController.navigate(Screen.DonatePage) {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
                // 4. 全部标签标题 + 视图切换
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TagSectionTitle(
                            title = stringResource(R.string.tag_page_all),
                            count = tagList.size,
                            modifier = Modifier.weight(1f)
                        )
                        TagViewSwitcher(
                            viewMode = viewMode,
                            onViewChange = { viewMode = it }
                        )
                    }
                }
                // 5. 字母分组：粘性组头 + 当前视图内容
                letterGroups.forEach { (letter, tags) ->
                    stickyHeader(key = "header-$letter") {
                        LetterGroupHeader(
                            letter = letter,
                            count = tags.size,
                            highlighted = highlightedLetter == letter,
                        )
                    }
                    item(key = "group-$letter") {
                        // 三视图切换 / 排序变化时 chip 流重排（新组合错峰 pop，只动可见区）
                        key(viewMode, sortMode) {
                        TagCollection(
                            tags = tags,
                            viewMode = viewMode,
                            rankByTag = emptyMap(),
                            onTagClick = { navController.navigate(Screen.TagDetail(it.tag)) },
                            onTagLongClick = { renamingTag = it }
                        )
                        }
                    }
                }

                item { Spacer(Modifier.height(60.dp)) }
            }

            // 右侧字母索引条：只显示有标签的字母，点击跳组
            if (!isSearching && letterGroups.size > 1) {
                LetterIndexRail(
                    letters = letterGroups.map { it.first },
                    onLetterClick = { letter ->
                        highlightedLetter = letter
                        groupHeaderIndex[letter]?.let { index ->
                            // 列表弹簧滚动定位（约 400ms）
                            scope.launch { listState.animateScrollToItem(index) }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = tokens.spaceXs)
                )
            }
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

/** 常用区最多展示个数，及显示常用区所需的标签总数下限。 */
private const val COMMON_TAG_COUNT = 15
private const val COMMON_MIN_TOTAL = 12

/** 本页排序方式：默认按篇数，拼音/最近使用沿用既有标签排序语义，不改全局偏好。 */
private enum class TagPageSort {
    COUNT, PINYIN, RECENT;

    fun next(): TagPageSort = when (this) {
        COUNT -> PINYIN
        PINYIN -> RECENT
        RECENT -> COUNT
    }
}

/** 三档视图：chip 云（默认）/ 紧凑网格 / 紧凑列表，本页 remember 不落盘。 */
private enum class TagViewMode { CLOUD, GRID, LIST }

private fun sortTags(tags: List<Tag>, mode: TagPageSort): List<Tag> = when (mode) {
    TagPageSort.COUNT -> tags.sortedWith(
        compareByDescending<Tag> { it.count }.thenBy { it.tag }
    )
    TagPageSort.PINYIN -> tags.sortedByPreference(TagSortMode.PINYIN)
    TagPageSort.RECENT -> tags.sortedWith(
        compareByDescending<Tag> { it.updateTime }.thenByDescending { it.count }
    )
}

// ---------- 拼音首字母（无拼音库，用 GB2312 一级汉字区位码表提取） ----------

/** GB2312 一级汉字按拼音排序的区位码分界（A-Z，无 I/U/V）。 */
private val gb2312Boundary = intArrayOf(
    -20319, -20283, -19775, -19218, -18710, -18526, -18239, -17922,
    -17417, -16474, -16212, -15640, -15165, -14922, -14914, -14630,
    -14149, -14090, -13318, -12838, -12556, -11847, -11055, -10247
)
private const val GB2312_LETTERS = "ABCDEFGHJKLMNOPQRSTWXYZ"

/** 单字拼音首字母：英文取大写本身，汉字查 GB2312 表，其余返回 null。多音字取一级字表读音，可能不准。 */
private fun charInitial(char: Char): Char? {
    if (char in 'a'..'z' || char in 'A'..'Z') return char.uppercaseChar()
    // 二级汉字不在一级字表内，补几个地名常用字
    when (char) {
        '圳' -> return 'Z'
        '汕' -> return 'S'
        '漳' -> return 'Z'
        '衢' -> return 'Q'
    }
    if (char.code < 0x4E00) return null
    val bytes = try {
        char.toString().toByteArray(charset("GB2312"))
    } catch (e: Exception) {
        return null
    }
    if (bytes.size != 2) return null
    val code = ((bytes[0].toInt() and 0xFF) shl 8) + (bytes[1].toInt() and 0xFF) - 65536
    if (code < gb2312Boundary.first() || code > -10247) return null
    for (i in gb2312Boundary.indices) {
        val next = if (i + 1 < gb2312Boundary.size) gb2312Boundary[i + 1] else -10247
        if (code >= gb2312Boundary[i] && code < next) return GB2312_LETTERS[i]
    }
    return null
}

/** 标签分组字母：首个有效字符的首字母 A-Z，否则 #。 */
private fun tagInitial(tag: String): String {
    val name = tag.removePrefix("#")
    for (char in name) {
        if (char == '/' || char == ' ') continue
        return charInitial(char)?.toString() ?: "#"
    }
    return "#"
}

/** 标签名拼音首字母串（小写），供搜索匹配，如「碎碎记」-> "ssj"；非字母字符跳过。 */
private fun tagInitials(name: String): String = buildString {
    for (char in name) {
        charInitial(char)?.let { append(it.lowercaseChar()) }
    }
}

// ---------- 通用样式 ----------

@Composable
private fun tagCardColor(): Color = SaltTheme.colors.subBackground

/** 统一白卡：圆角 20 + 柔和阴影（深色走主题 subBackground）。 */
@Composable
private fun Modifier.tagCard(): Modifier {
    val tokens = LocalDensityTokens.current
    return this
        .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp), clip = false)
        .clip(RoundedCornerShape(16.dp))
        .background(tagCardColor())
        .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(16.dp))
}

/** 语义分色（明暗适配），强调色本身仍跟随主题 primary。 */

/** 标签圆点色：只用主题色，不给每个标签上彩。 */
@Composable
private fun tagDotColor(tag: String): Color = LocalAppPalette.current.primary

/** 区块标题：标题 + 个数小字。 */
@Composable
private fun TagSectionTitle(title: String, count: Int, modifier: Modifier = Modifier) {
    val tokens = LocalDensityTokens.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontFamily = DesignMono,
            letterSpacing = 1.6.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = count.toString(),
            fontSize = 11.sp,
            fontFamily = DesignMono,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ---------- 标签集合三视图 ----------

@Composable
private fun TagCollection(
    tags: List<Tag>,
    viewMode: TagViewMode,
    rankByTag: Map<String, Int>,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit
) {
    when (viewMode) {
        TagViewMode.CLOUD -> TagChipCloud(tags, rankByTag, onTagClick, onTagLongClick)
        TagViewMode.GRID -> TagGrid(tags, onTagClick, onTagLongClick)
        TagViewMode.LIST -> TagCompactList(tags, onTagClick, onTagLongClick)
    }
}

/** chip 云：流式排列，彩色圆点 + 名（可省略）+ 篇数（固定不压缩），置顶带图钉，前三带名次。 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TagChipCloud(
    tags: List<Tag>,
    rankByTag: Map<String, Int>,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val gold = palette.primary
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
        verticalArrangement = Arrangement.spacedBy(tokens.spaceS)
    ) {
        tags.forEachIndexed { chipIndex, tag ->
            val isEmpty = tag.count <= 0
            val rank = rankByTag[tag.tag]
            Row(
                modifier = Modifier
                    .motionEnter(
                        index = chipIndex,
                        kind = MotionEnterKind.Pop,
                        durationMs = Motion.AlphaIndex,
                        enabled = chipIndex < Motion.StaggerMax,
                    )
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(6.dp), clip = false)
                    .clip(RoundedCornerShape(6.dp))
                    .background(tagCardColor())
                    .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(6.dp))
                    .combinedClickable(
                        onClick = { onTagClick(tag) },
                        onLongClick = { onTagLongClick(tag) }
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rank != null) {
                    Text(
                        text = "#$rank",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(tokens.spaceS))
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isEmpty) SaltTheme.colors.subText.copy(alpha = 0.4f)
                            else tagDotColor(tag.tag)
                        )
                )
                Spacer(modifier = Modifier.width(tokens.spaceS))
                if (tag.isCollected) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(tokens.spaceXs))
                }
                Text(
                    text = tag.tag.removePrefix("#"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isEmpty) SaltTheme.colors.subText else SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 170.dp)
                )
                Spacer(modifier = Modifier.width(tokens.spaceS))
                Text(
                    text = tag.count.toString(),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** 紧凑网格：3 列小卡，圆点 + 篇数一行，标签名一行。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagGrid(
    tags: List<Tag>,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
        tags.chunked(3).forEachIndexed { rowIndex, rowTags ->
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                rowTags.forEachIndexed { colIndex, tag ->
                    val isEmpty = tag.count <= 0
                    Column(
                        modifier = Modifier
                            .motionEnter(
                                index = rowIndex * 3 + colIndex,
                                kind = MotionEnterKind.Pop,
                                durationMs = Motion.AlphaIndex,
                                enabled = rowIndex * 3 + colIndex < Motion.StaggerMax,
                            )
                            .weight(1f)
                            .shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp), clip = false)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tagCardColor())
                            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { onTagClick(tag) },
                                onLongClick = { onTagLongClick(tag) }
                            )
                            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceM)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isEmpty) SaltTheme.colors.subText.copy(alpha = 0.4f)
                                        else tagDotColor(tag.tag)
                                    )
                            )
                            if (tag.isCollected) {
                                Spacer(modifier = Modifier.width(tokens.spaceXs))
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = tag.count.toString(),
                                fontSize = 11.sp,
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(tokens.spaceS))
                        Text(
                            text = tag.tag.removePrefix("#"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isEmpty) SaltTheme.colors.subText else SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // 补齐不满 3 列的行，保持等宽
                repeat(3 - rowTags.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** 紧凑列表：一张白卡内压缩行高，圆点 + 名 + 最近日期 + 篇数徽章。 */
@Composable
private fun TagCompactList(
    tags: List<Tag>,
    onTagClick: (Tag) -> Unit,
    onTagLongClick: (Tag) -> Unit
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tagCard()
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceXs)
    ) {
        tags.forEachIndexed { index, tag ->
            Box(
                modifier = Modifier.motionEnter(
                    index = index,
                    kind = MotionEnterKind.Left,
                    durationMs = Motion.AlphaIndex,
                    enabled = index < Motion.StaggerMax,
                )
            ) {
            TagCompactRow(
                tag = tag,
                showDivider = index != tags.lastIndex,
                onClick = { onTagClick(tag) },
                onLongClick = { onTagLongClick(tag) }
            )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagCompactRow(
    tag: Tag,
    showDivider: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val isEmpty = tag.count <= 0
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Label,
                    contentDescription = null,
                    tint = if (isEmpty) SaltTheme.colors.subText.copy(alpha = 0.5f)
                    else SaltTheme.colors.subText,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(tokens.spaceM))
            Text(
                text = "#" + tag.tag.removePrefix("#"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (isEmpty) SaltTheme.colors.subText else SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (tag.isCollected) {
                Spacer(modifier = Modifier.width(tokens.spaceXs))
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (tag.updateTime > 0) {
                Spacer(modifier = Modifier.width(tokens.spaceS))
                Text(
                    text = tag.updateTime.toDate(),
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText.copy(alpha = 0.8f),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.width(tokens.spaceS))
            Text(
                text = tag.count.toString(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(SaltTheme.colors.background)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = SaltTheme.colors.subText,
                modifier = Modifier.size(16.dp),
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp)
                    .height(1.dp)
                    .background(SaltTheme.colors.stroke)
            )
        }
    }
}

/** 字母组头：字母徽章 + 个数，粘性停靠，底色与页面一致防穿透。 */
@Composable
private fun LetterGroupHeader(letter: String, count: Int, highlighted: Boolean = false) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    // 索引定位后组标题高亮一闪（300ms 颜色过渡）
    val headerBg by animateColorAsState(
        targetValue = if (highlighted) palette.soft else SaltTheme.colors.background,
        animationSpec = tween(Motion.Search, easing = Motion.StandardEasing),
        label = "letterHeaderBg",
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (highlighted) 1.25f else 1f,
        animationSpec = Motion.cardSpring(),
        label = "letterBadgeScale",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .padding(vertical = tokens.spaceXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { scaleX = badgeScale; scaleY = badgeScale }
                .size(tokens.iconGlyph + 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (highlighted) palette.primary else palette.soft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = letter,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) Color.White else palette.primary,
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = count.toString(),
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** 右侧字母索引条：滑动/点按定位，当前字母放大成气泡（180ms），逐字母轻震。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LetterIndexRail(
    letters: List<String>,
    onLetterClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val haptics = rememberMotionHaptics()
    var activeLetter by remember { mutableStateOf<String?>(null) }
    var railHeightPx by remember { mutableStateOf(0) }

    fun letterAt(y: Float): String? {
        if (railHeightPx <= 0 || letters.isEmpty()) return null
        val index = (y / railHeightPx * letters.size).toInt()
            .coerceIn(0, letters.lastIndex)
        return letters[index]
    }
    fun activate(letter: String?) {
        if (letter != null && letter != activeLetter) {
            activeLetter = letter
            haptics.light()
            onLetterClick(letter)
        }
    }

    Box(modifier = modifier) {
        // 放大气泡：当前字母在索引条左侧弹出
        AnimatedContent(
            targetState = activeLetter,
            transitionSpec = { dialogEnterTransition() togetherWith dialogExitTransition() },
            label = "letterBubble",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 34.dp),
        ) { letter ->
            if (letter != null) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp), clip = false)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.strong),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = letter,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onStrong,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            } else {
                Spacer(Modifier.size(44.dp))
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(RoundedCornerShape(12.dp))
                .background(tagCardColor().copy(alpha = 0.92f))
                .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(12.dp))
                .onSizeChanged { railHeightPx = it.height }
                .pointerInput(letters) {
                    detectTapGestures(
                        onPress = { offset ->
                            activate(letterAt(offset.y))
                            tryAwaitRelease()
                            activeLetter = null
                        }
                    )
                }
                .pointerInput(letters) {
                    detectVerticalDragGestures(
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            activate(letterAt(change.position.y))
                        },
                    )
                }
                .padding(vertical = tokens.spaceS),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            letters.forEach { letter ->
                val active = letter == activeLetter
                val scale by animateFloatAsState(
                    targetValue = if (active) 1.45f else 1f,
                    animationSpec = tween(180, easing = Motion.StandardEasing),
                    label = "letterScale",
                )
                Text(
                    text = letter,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = DesignMono,
                    color = if (active) palette.primary else SaltTheme.colors.subText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .width(22.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}

/** 视图切换三档小分段：云 / 网格 / 列表，选中主题浅底。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagViewSwitcher(
    viewMode: TagViewMode,
    onViewChange: (TagViewMode) -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val options = listOf(
        Triple(TagViewMode.CLOUD, Icons.Outlined.BubbleChart, R.string.tag_view_cloud),
        Triple(TagViewMode.GRID, Icons.Rounded.GridView, R.string.tag_view_grid),
        Triple(TagViewMode.LIST, Icons.Rounded.ViewList, R.string.tag_view_list)
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LocalAppPalette.current.soft)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (mode, icon, labelRes) ->
            val selected = mode == viewMode
            val switchBg by animateColorAsState(
                targetValue = if (selected) palette.strong else Color.Transparent,
                animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
                label = "tagViewSwitchBg",
            )
            Row(
                modifier = Modifier
                    .motionEnter(
                        kind = MotionEnterKind.Pop,
                        durationMs = Motion.Chip,
                        enabled = selected,
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(switchBg)
                    .combinedClickable { onViewChange(mode) }
                    .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(labelRes),
                    tint = if (selected) palette.onStrong else SaltTheme.colors.subText,
                    modifier = Modifier.size(15.dp)
                )
                if (selected) {
                    Spacer(modifier = Modifier.width(tokens.spaceXs))
                    Text(
                        text = stringResource(labelRes),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onStrong,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/** 年份入口：一行小 chip 横滑，带「时间」小字标签。 */
@Composable
private fun YearChipsRow(
    years: List<String>,
    onYearClick: (String) -> Unit
) {
    val tokens = LocalDensityTokens.current
    val accent = SaltTheme.colors.subText
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(tokens.iconGlyph - 4.dp)
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = stringResource(R.string.tag_page_years),
            fontSize = 11.sp,
            fontFamily = DesignMono,
            letterSpacing = 1.6.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(tokens.spaceM))
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)
        ) {
            years.forEach { year ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tagCardColor())
                        .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(6.dp))
                        .clickable(showRipple = false) { onYearClick(year) }
                        .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = year,
                        fontSize = 12.sp,
                        fontFamily = DesignMono,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/** 空标签清理小字行：点击跳 AI 页既有「标签清理」，本页不直接删除。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmptyTagCleanupRow(emptyCount: Int, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val accent = SaltTheme.colors.subText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteSweep,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(tokens.iconGlyph - 4.dp)
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = stringResource(R.string.tag_page_empty, emptyCount),
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = stringResource(R.string.ai_task_simplify),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
            modifier = Modifier.size(tokens.iconGlyph - 4.dp)
        )
    }
}

/** 搜索栏：白卡搜索框（输入即过滤，支持拼音首字母）+ 排序按钮（点击循环切换）。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    sortMode: TagPageSort,
    onSortClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp), clip = false)
                .clip(RoundedCornerShape(12.dp))
                .background(tagCardColor())
                .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(12.dp))
                .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(tokens.spaceS))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.tag_search_hint),
                        fontSize = 14.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                        .size(tokens.iconGlyph)
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable { onQueryChange("") }
                        .padding(2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Row(
            modifier = Modifier
                .shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp), clip = false)
                .clip(RoundedCornerShape(12.dp))
                .background(tagCardColor())
                .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(12.dp))
                .combinedClickable(onClick = onSortClick)
                .padding(horizontal = tokens.spaceM, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Sort,
                contentDescription = null,
                tint = SaltTheme.colors.subText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(tokens.spaceS))
            Text(
                text = stringResource(
                    when (sortMode) {
                        TagPageSort.COUNT -> R.string.tag_sort_count
                        TagPageSort.PINYIN -> R.string.tag_sort_pinyin
                        TagPageSort.RECENT -> R.string.tag_sort_recent
                    }
                ),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SaltTheme.colors.text,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** 搜索无结果空状态。 */
@Composable
private fun TagSearchEmpty(query: String) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.SearchOff,
                contentDescription = null,
                tint = SaltTheme.colors.subText,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(R.string.tag_search_empty, query),
            fontSize = 13.sp,
            color = SaltTheme.colors.subText,
            textAlign = TextAlign.Center
        )
    }
}
