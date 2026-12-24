package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiConnectionTest
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryUiState
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.AiTagAction
import com.ldlywt.note.ai.AiTagStats
import com.ldlywt.note.ai.AiTagUiState
import com.ldlywt.note.ai.AiTagViewModel
import com.ldlywt.note.ai.SummaryRange
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.page.share.AiShareHolder
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import dev.jeziellago.compose.markdowntext.MarkdownText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * AI 页：顶部双工作区——「笔记总结」与「标签优化」相互独立。
 * - 笔记总结：紧凑单行范围条 + 生成总结 + 大输入框自定义提问 + Markdown 结果；
 * - 标签优化：规则与实时概览 + 两个独立批量操作卡；
 * - API Key 配置收进右上角弹框，两个工作区共用。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun AiSummaryPage(navController: NavHostController) {
    val viewModel: AiSummaryViewModel = hiltViewModel()
    val keyViewModel: AiSettingsViewModel = hiltViewModel()
    val tagViewModel: AiTagViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    var showKeyDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Plus 守卫：DataStore 是异步的，不能用 collectAsState(false) 的初始值判断，
    // 否则从侧边栏正常进入（已激活）时首帧仍为 false，会被误弹回导致跳不过去。
    LaunchedEffect(Unit) {
        if (!SharedPreferencesUtils.proActivated.first()) {
            navController.debouncedPopBackStack()
        }
    }

    RYScaffold(
        title = stringResource(R.string.ai_summary),
        navController = navController,
        actions = {
            IconButton(onClick = { showKeyDialog = true }) {
                Icon(
                    imageVector = Icons.Outlined.VpnKey,
                    contentDescription = stringResource(R.string.ai_key_title),
                    tint = if (isConfigured) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                )
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AiWorkTabs(selectedTab = selectedTab, onSelect = { selectedTab = it })
            when (selectedTab) {
                0 -> SummaryWorkspace(
                    viewModel = viewModel,
                    uiState = uiState,
                    isConfigured = isConfigured,
                    onShare = { title, markdown ->
                        AiShareHolder.set(title, markdown)
                        navController.navigate(Screen.ShareAi)
                    },
                )
                1 -> TagOptimizeWorkspace(
                    viewModel = tagViewModel,
                    isConfigured = isConfigured,
                )
            }
        }
    }

    if (showKeyDialog) {
        ApiKeyDialog(
            viewModel = keyViewModel,
            configured = isConfigured,
            onDismiss = { showKeyDialog = false },
        )
    }
}

/** 顶部双工作区分段 Tab：与卡片风格一致，选中项浮起并用主题色强调。 */
@Composable
private fun AiWorkTabs(selectedTab: Int, onSelect: (Int) -> Unit) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SaltTheme.colors.background)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val tabs = listOf(
            Icons.Outlined.AutoAwesome to R.string.ai_tab_summary,
            Icons.Outlined.LocalOffer to R.string.ai_tab_tag,
        )
        tabs.forEachIndexed { index, (icon, labelRes) ->
            val selected = selectedTab == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) SaltTheme.colors.subBackground else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) palette.primary else SaltTheme.colors.subText,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(labelRes),
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) palette.primary else SaltTheme.colors.subText,
                    )
                }
            }
        }
    }
}

/** 工作区一：笔记总结（时间范围压缩 + 大输入框 + 结果）。 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun SummaryWorkspace(
    viewModel: AiSummaryViewModel,
    uiState: AiSummaryUiState,
    isConfigured: Boolean,
    onShare: (String, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 时间范围：单行横向胶囊 + 生成按钮，压缩纵向占用
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.DateRange,
                    title = stringResource(R.string.ai_range_title),
                )
                if (uiState.rangeNoteCount > 0) {
                    Text(
                        text = stringResource(R.string.ai_range_note_count, uiState.rangeNoteCount),
                        style = SaltTheme.textStyles.sub,
                        fontSize = 11.5.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 1.dp),
                ) {
                    items(SummaryRange.entries.size) { index ->
                        val range = SummaryRange.entries[index]
                        RangeChip(
                            label = stringResource(range.labelRes),
                            selected = uiState.range == range,
                            onClick = { viewModel.setRange(range) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { viewModel.generate() },
                    enabled = isConfigured && !uiState.isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                    text = if (uiState.isGenerating) {
                        stringResource(R.string.ai_generating)
                    } else {
                        stringResource(R.string.ai_generate)
                    },
                )
            }
        }

        // 自定义提问：放大输入框，发送按钮右对齐避免多余整行占用
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.Edit,
                    title = stringResource(R.string.ai_ask_title),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = uiState.userInput,
                    onValueChange = viewModel::setUserInput,
                    label = { Text(stringResource(R.string.ai_ask_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 168.dp),
                    shape = RoundedCornerShape(14.dp),
                    minLines = 5,
                    maxLines = 10,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                    ),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.ai_range_title) + " · " +
                            stringResource(uiState.range.labelRes),
                        style = SaltTheme.textStyles.sub,
                        fontSize = 11.5.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { viewModel.ask() },
                        enabled = isConfigured && uiState.userInput.isNotBlank() && !uiState.isGenerating,
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LocalAppPalette.current.primary),
                    ) {
                        Text(
                            text = stringResource(R.string.ai_ask_send),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        item {
            SummaryResult(state = uiState, onShare = onShare)
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/** 工作区二：标签优化（规则与统计 + 两个独立操作卡），与总结流程完全分离。 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun TagOptimizeWorkspace(
    viewModel: AiTagViewModel,
    isConfigured: Boolean,
) {
    val state by viewModel.uiState.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val enabled = isConfigured && !state.isRunning

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 概览与规则
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.AutoAwesome,
                    title = stringResource(R.string.ai_tag_title),
                    subtitle = stringResource(R.string.ai_tag_overview_sub),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.ai_tag_rule_short, R.string.ai_tag_rule_reuse, R.string.ai_tag_rule_relevant)
                        .forEach { res ->
                            RulePill(label = stringResource(res))
                        }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TagStatsRow(stats = stats)
            }
        }

        // 独立操作一：为无标签笔记生成
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.LocalOffer,
                    title = stringResource(R.string.ai_tag_generate_missing),
                    subtitle = stringResource(R.string.ai_tag_generate_desc),
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { viewModel.generateMissingTags() },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    text = when {
                        state.isRunning && state.lastAction == AiTagAction.GENERATE_MISSING ->
                            stringResource(R.string.ai_generating)
                        state.lastAction == AiTagAction.GENERATE_MISSING && state.message != null ->
                            stringResource(R.string.ai_tag_generate_again)
                        else -> stringResource(R.string.ai_tag_generate_start)
                    },
                )
                if (state.lastAction == AiTagAction.GENERATE_MISSING) {
                    TagActionFeedback(state = state, showMapping = false)
                }
            }
        }

        // 独立操作二：优化所有现有标签
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Outlined.AutoAwesome,
                    title = stringResource(R.string.ai_tag_optimize_all),
                    subtitle = stringResource(R.string.ai_tag_optimize_desc),
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { viewModel.optimizeExistingTags() },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    text = when {
                        state.isRunning && state.lastAction == AiTagAction.OPTIMIZE_ALL ->
                            stringResource(R.string.ai_generating)
                        state.lastAction == AiTagAction.OPTIMIZE_ALL && state.message != null ->
                            stringResource(R.string.ai_tag_optimize_again)
                        else -> stringResource(R.string.ai_tag_optimize_start)
                    },
                )
                if (state.lastAction == AiTagAction.OPTIMIZE_ALL) {
                    TagActionFeedback(state = state, showMapping = true)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun RulePill(label: String) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(palette.soft)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.primary,
        )
    }
}

@Composable
private fun TagStatsRow(stats: AiTagStats) {
    val palette = LocalAppPalette.current
    val items = listOf(
        stats.untaggedNotes to R.string.ai_tag_stat_untagged,
        stats.totalTags to R.string.ai_tag_stat_total,
        stats.longTags to R.string.ai_tag_stat_long,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (count, labelRes) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SaltTheme.colors.background)
                    .padding(vertical = 11.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(labelRes),
                    fontSize = 10.5.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
    }
}

@Composable
private fun TagActionFeedback(state: AiTagUiState, showMapping: Boolean) {
    if (state.isRunning) {
        Spacer(modifier = Modifier.height(12.dp))
        if (state.total > 0) {
            LinearProgressIndicator(
                progress = { state.done.toFloat() / state.total.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(),
                color = SaltTheme.colors.highlight,
                trackColor = SaltTheme.colors.background,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.ai_tag_progress, state.done, state.total),
                style = SaltTheme.textStyles.sub,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
        } else {
            Text(
                text = stringResource(R.string.ai_generating_hint),
                style = SaltTheme.textStyles.sub,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }

    state.message?.let { msg ->
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = msg,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.sp,
            color = SaltTheme.colors.highlight,
        )
    }
    state.error?.let { err ->
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = err,
            style = SaltTheme.textStyles.sub,
            fontSize = 12.sp,
            color = Color(0xFFD34242),
        )
    }
    if (showMapping && state.mapping.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.ai_tag_mapping_preview, state.mapping.size),
            style = SaltTheme.textStyles.sub,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
        )
        Spacer(modifier = Modifier.height(6.dp))
        state.mapping.entries.take(12).forEach { (oldTag, newTag) ->
            Text(
                text = "#$oldTag  →  #$newTag",
                style = SaltTheme.textStyles.sub,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
        if (state.mapping.size > 12) {
            Text(
                text = "…",
                style = SaltTheme.textStyles.sub,
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
            )
        }
    }
}

/** 通用内容卡片：统一圆角、背景与内边距，让各区块视觉节奏一致。 */
@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SaltTheme.colors.highlight,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = SaltTheme.textStyles.main,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = SaltTheme.textStyles.sub,
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
    }
}

/**
 * DeepSeek API Key 配置弹框：从右上角 Key 按钮触发，保存/替换/移除 Key 并测试连通性。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun ApiKeyDialog(
    viewModel: AiSettingsViewModel,
    configured: Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val testState by viewModel.testState.collectAsState()
    var draft by remember { mutableStateOf("") }
    val isTesting = testState is AiConnectionTest.Testing

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    icon = Icons.Outlined.VpnKey,
                    title = stringResource(R.string.ai_key_title),
                    subtitle = stringResource(if (configured) R.string.ai_key_saved else R.string.ai_key_sub),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                        tint = SaltTheme.colors.subText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            ItemEditPassword(
                text = draft,
                onChange = {
                    draft = it
                    viewModel.clearTestResult()
                },
                hint = if (configured) stringResource(R.string.ai_key_replace_hint) else stringResource(R.string.ai_key_placeholder),
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = {
                        scope.launch {
                            SharedPreferencesUtils.updateDeepSeekApiKey(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    text = if (configured) stringResource(R.string.ai_key_update) else stringResource(R.string.ai_key_save),
                )
                if (configured) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                SharedPreferencesUtils.updateDeepSeekApiKey(null)
                                draft = ""
                            }
                        },
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.ai_key_remove),
                        textColor = SaltTheme.colors.subText,
                        backgroundColor = SaltTheme.colors.background,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = { viewModel.testConnection(draft) },
                enabled = !isTesting && (draft.isNotBlank() || configured),
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(if (isTesting) R.string.ai_key_testing else R.string.ai_key_test),
                textColor = Color.White,
                backgroundColor = LocalAppPalette.current.primary,
            )

            when (val result = testState) {
                is AiConnectionTest.Success -> Text(
                    text = stringResource(R.string.ai_key_test_success),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = SaltTheme.colors.highlight,
                    modifier = Modifier.padding(top = 10.dp),
                )
                is AiConnectionTest.Failure -> Text(
                    text = stringResource(R.string.ai_key_test_failure, result.message),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = Color(0xFFD34242),
                    modifier = Modifier.padding(top = 10.dp),
                )
                else -> Unit
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.ai_key_privacy),
                style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
                color = SaltTheme.colors.subText,
            )
        }
    }
}

@Composable
private fun RangeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) palette.primary else SaltTheme.colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else SaltTheme.colors.text,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SummaryResult(
    state: AiSummaryUiState,
    onShare: (title: String, markdown: String) -> Unit,
) {
    SectionCard {
        when {
            state.isGenerating -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = SaltTheme.colors.highlight,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.ai_generating_hint),
                            style = SaltTheme.textStyles.sub,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
            }

            state.error != null -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        icon = Icons.Outlined.AutoAwesome,
                        title = stringResource(R.string.ai_summary_failed),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.error.orEmpty(),
                        style = SaltTheme.textStyles.paragraph,
                        color = SaltTheme.colors.subText,
                    )
                }
            }

            state.summary != null -> {
                val resultTitle = if (state.isUserAsk) {
                    stringResource(R.string.ai_ask_result, state.noteCount)
                } else {
                    stringResource(R.string.ai_summary_result, state.noteCount)
                }
                val summaryText = state.summary.orEmpty()
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionHeader(
                            icon = Icons.Outlined.AutoAwesome,
                            title = resultTitle,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onShare(resultTitle, summaryText) }) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.share),
                                tint = SaltTheme.colors.highlight,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    MarkdownText(
                        markdown = summaryText,
                        style = SaltTheme.textStyles.paragraph.copy(fontSize = 14.sp, lineHeight = 22.sp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.ai_summary_placeholder),
                            style = SaltTheme.textStyles.sub,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
            }
        }
    }
}
