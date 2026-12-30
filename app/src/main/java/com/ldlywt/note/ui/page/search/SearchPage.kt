package com.ldlywt.note.ui.page.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.NoteCardFrom
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 搜索历史最多展示的行数。 */
private const val HISTORY_MAX_ROWS = 4

/**
 * 搜索页：与全 App 一致的 Muse 风格顶栏——浅灰底、白色圆形返回键、
 * 灰色胶囊搜索框。不用 M3 SearchBar 展开态（展开后整块主题软色铺满
 * 顶部、与其它页面不一致）。
 */
@Composable
fun SearchPage(
    navController: NavHostController,
    searchViewModel: SearchViewModel = hiltViewModel()
) {
    val tokens = LocalDensityTokens.current
    val themeTokens = LocalThemeTokens.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchQuery by searchViewModel.query.collectAsState()
    val searchHistory by searchViewModel.searchHistory.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val filterList by searchViewModel.dataFlow.collectAsState(initial = emptyList())
    // 筛选片（设计稿）：全部 / 标签 / 图片 / 语音，在搜索结果上本地过滤
    var searchFilter by rememberSaveable { mutableStateOf(0) }
    val visibleList = remember(filterList, searchFilter, searchQuery) {
        when (searchFilter) {
            1 -> filterList.filter { bean ->
                bean.tagList.any { it.tag.contains(searchQuery.trim().removePrefix("#"), true) }
            }
            2 -> filterList.filter { bean ->
                bean.note.attachments.any { it.type == Attachment.Type.IMAGE }
            }
            3 -> filterList.filter { bean ->
                bean.note.attachments.any { it.type == Attachment.Type.AUDIO }
            }
            else -> filterList
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        // 顶栏：白色圆形返回键 + 灰胶囊搜索框（同首页顶栏高度与间距）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(2.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(SaltTheme.colors.subBackground)
                    .clickable { navController.debouncedPopBackStack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(id = R.string.back),
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(themeTokens.inputBackground)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchViewModel.onQuery(it) },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = SaltTheme.colors.text,
                        fontSize = 16.sp,
                    ),
                    cursorBrush = SolidColor(themeTokens.palette.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            searchViewModel.onSearch(searchQuery)
                            keyboardController?.hide()
                        }
                    ),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.search_notes_hint),
                                fontSize = 16.sp,
                                color = SaltTheme.colors.subText,
                            )
                        }
                        inner()
                    },
                )
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = stringResource(id = R.string.clear),
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { searchViewModel.clearSearchQuery() },
                    )
                }
            }
        }

        LazyColumn(
            Modifier
                .background(SaltTheme.colors.background)
                .fillMaxSize()
        ) {
            item {
                // 04 语义找一找入口：与关键词搜索并存；薪火内，无 Key 本地召回明示
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SaltTheme.colors.subBackground)
                        .clickable {
                            scope.launch {
                                if (SharedPreferencesUtils.proActivated.first()) {
                                    navController.navigate(Screen.AiSemanticSearch) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(Screen.DonatePage) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }
                        .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.ai_skill_search_ask_entry),
                        color = SaltTheme.colors.text,
                        fontSize = 14.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    )
                }
            }
            item {
                SearchFilterChips(
                    selected = searchFilter,
                    onSelect = { searchFilter = it },
                )
            }
            if (searchQuery.isBlank()) {
                item {
                    SearchHistorySection(
                        history = searchHistory,
                        onSearch = { keyword ->
                            searchViewModel.onQuery(keyword)
                            searchViewModel.onSearch(keyword)
                            keyboardController?.hide()
                        },
                        onRemove = searchViewModel::removeSearchHistory,
                        onClear = searchViewModel::clearSearchHistory
                    )
                }
            } else {
                item {
                    Text(
                        text = stringResource(id = R.string.search_result_count, visibleList.size),
                        fontSize = 13.5.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
                if (visibleList.isEmpty()) {
                    item {
                        EmptyComponent(
                            modifier = Modifier.fillMaxWidth().height(260.dp),
                        )
                    }
                }
                items(count = visibleList.size, key = { index -> visibleList[index].note.noteId }) { index ->
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = null,
                            placementSpec = Motion.cardSpring(),
                            fadeOutSpec = null,
                        )
                    ) {
                        NoteCard(
                            noteShowBean = visibleList[index],
                            navHostController = navController,
                            from = NoteCardFrom.SEARCH,
                            highlightText = searchQuery.trim() // 传入搜索关键词以实现高亮
                        )
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(300)
        focusRequester.requestFocus()
        keyboardController?.show()
    }
}

@Composable
private fun SearchHistorySection(
    history: List<String>,
    onSearch: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    if (history.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceXs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(id = R.string.search_history),
                color = SaltTheme.colors.subText,
                fontSize = 11.sp,
                fontFamily = com.ldlywt.note.component.DesignMono,
                letterSpacing = 1.6.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(id = R.string.clear),
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onClear() }
                    .padding(tokens.spaceXs)
            )
        }
        Spacer(modifier = Modifier.height(tokens.spaceS))
        SearchHistoryChips(
            history = history,
            onSearch = onSearch,
            onRemove = onRemove
        )
    }
}

/**
 * 搜索历史胶囊，流式布局，最多展示 [HISTORY_MAX_ROWS] 行。
 */
@Composable
private fun SearchHistoryChips(
    history: List<String>,
    onSearch: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val tokens = LocalDensityTokens.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        // 测量用的文字样式需要和胶囊里的 Text 保持一致，保证行数计算准确
        val chipTextStyle = SaltTheme.textStyles.main.copy(fontSize = 13.sp)
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val rows = remember(history, maxWidthPx, chipTextStyle, tokens) {
            // 与 SearchHistoryChip 的实际内边距/间距保持一致（随密度档位变化）
            val chipHorizontalPadding = with(density) { (12.dp + 8.dp + 2.dp).roundToPx() }
            val chipIconSpace = with(density) { (14.dp + 4.dp).roundToPx() }
            val spacing = with(density) { tokens.spaceS.roundToPx() }
            val indices = mutableListOf<MutableList<Int>>()
            var currentRow: MutableList<Int>? = null
            var currentWidth = 0
            history.forEachIndexed { index, keyword ->
                val textWidth =
                    textMeasurer.measure(keyword, chipTextStyle, maxLines = 1).size.width
                val chipWidth = textWidth + chipHorizontalPadding + chipIconSpace
                if (currentRow == null) {
                    currentRow = mutableListOf(index)
                    currentWidth = chipWidth
                } else if (currentWidth + spacing + chipWidth <= maxWidthPx) {
                    currentRow!!.add(index)
                    currentWidth += spacing + chipWidth
                } else {
                    indices.add(currentRow!!)
                    currentRow = mutableListOf(index)
                    currentWidth = chipWidth
                }
            }
            currentRow?.let { indices.add(it) }
            indices.take(HISTORY_MAX_ROWS)
        }

        Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                    row.forEach { index ->
                        SearchHistoryChip(
                            keyword = history[index],
                            onSearch = onSearch,
                            onRemove = onRemove
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHistoryChip(
    keyword: String,
    onSearch: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SaltTheme.colors.subBackground)
            .motionClickable { onSearch(keyword) }
            .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = keyword,
            color = SaltTheme.colors.text,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
            modifier = Modifier
                .size(14.dp)
                .clickable { onRemove(keyword) }
        )
    }
}

/** 搜索筛选 chip：全部 / 标签 / 图片 / 语音，白片，选中变黑（黑色是状态）。 */
@Composable
private fun SearchFilterChips(selected: Int, onSelect: (Int) -> Unit) {
    val palette = LocalAppPalette.current
    val labels = listOf(
        R.string.search_filter_all,
        R.string.search_filter_tag,
        R.string.search_filter_image,
        R.string.search_filter_voice,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, labelRes ->
            val isSelected = selected == index
            Text(
                text = stringResource(id = labelRes),
                fontSize = 14.sp,
                fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.SemiBold
                else androidx.compose.ui.text.font.FontWeight.Normal,
                color = if (isSelected) palette.onStrong else SaltTheme.colors.text,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSelected) palette.strong else SaltTheme.colors.subBackground
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
