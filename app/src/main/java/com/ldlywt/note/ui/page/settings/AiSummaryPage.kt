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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiConnectionTest
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryUiState
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.SummaryRange
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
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
 * AI 笔记总结页：选择时间范围后，把该范围内的笔记交给 DeepSeek 总结与思考。
 * 页面按「概览 → 范围 → 提问 → 结果 → Key 配置」分区，按钮分行排布避免拥挤。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun AiSummaryPage(navController: NavHostController) {
    val viewModel: AiSummaryViewModel = hiltViewModel()
    val keyViewModel: AiSettingsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()

    // Plus 守卫：DataStore 是异步的，不能用 collectAsState(false) 的初始值判断，
    // 否则从侧边栏正常进入（已激活）时首帧仍为 false，会被误弹回导致跳不过去。
    // 用 flow.first() 直接读持久化后的真实值，未激活时才返回上一页。
    LaunchedEffect(Unit) {
        if (!SharedPreferencesUtils.plusActivated.first()) {
            navController.debouncedPopBackStack()
        }
    }

    RYScaffold(
        title = stringResource(R.string.ai_summary),
        navController = navController,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SaltTheme.colors.background),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { HeroCard() }

            item {
                SectionCard {
                    SectionHeader(
                        icon = Icons.Outlined.DateRange,
                        title = stringResource(R.string.ai_range_title),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryRange.entries.chunked(2).forEach { rowRanges ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowRanges.forEach { range ->
                                    RangeChip(
                                        label = stringResource(range.labelRes),
                                        selected = uiState.range == range,
                                        onClick = { viewModel.setRange(range) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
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
                if (!isConfigured) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.ai_key_missing_hint),
                        style = SaltTheme.textStyles.sub,
                        color = SaltTheme.colors.subText,
                    )
                }
            }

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
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 3,
                        maxLines = 6,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                        ),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(
                        onClick = { viewModel.ask() },
                        enabled = isConfigured && uiState.userInput.isNotBlank() && !uiState.isGenerating,
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.ai_ask_send),
                    )
                    if (!isConfigured) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.ai_key_missing_hint),
                            style = SaltTheme.textStyles.sub,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
            }

            item { SummaryResult(state = uiState) }

            // API Key 配置与连通测试已从设置页迁到本页，配置好才能生成/提问
            item { ApiKeySection(viewModel = keyViewModel) }

            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }
}

@Composable
private fun HeroCard() {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SaltTheme.colors.highlight.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = SaltTheme.colors.highlight,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_summary),
                    style = SaltTheme.textStyles.main,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.ai_summary_desc),
                    style = SaltTheme.textStyles.sub,
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
    }
}

/**
 * 通用内容卡片：统一圆角、背景与内边距，让各区块视觉节奏一致。
 */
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
private fun SectionHeader(icon: ImageVector, title: String, subtitle: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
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
 * AI 摘要页内的 DeepSeek API Key 配置：保存/替换/移除 Key，并测试连通性。
 * 原先位于设置页，现在与摘要入口放在一起，配置后即可直接使用本页功能。
 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun ApiKeySection(viewModel: AiSettingsViewModel) {
    val scope = rememberCoroutineScope()
    val testState by viewModel.testState.collectAsState()
    val apiKey by SharedPreferencesUtils.deepSeekApiKey.collectAsState(initial = null)
    val configured = !apiKey.isNullOrBlank()
    var draft by remember { mutableStateOf("") }
    val isTesting = testState is AiConnectionTest.Testing

    SectionCard {
        SectionHeader(
            icon = Icons.Outlined.VpnKey,
            title = stringResource(R.string.ai_key_title),
            subtitle = stringResource(if (configured) R.string.ai_key_saved else R.string.ai_key_sub),
        )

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
            backgroundColor = Color(0xFF2E9E5B),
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

@Composable
private fun RangeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) {
                    SaltTheme.colors.highlight
                } else {
                    SaltTheme.colors.background
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) {
                SaltTheme.colors.background
            } else {
                SaltTheme.colors.text
            },
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SummaryResult(state: AiSummaryUiState) {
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        icon = Icons.Outlined.AutoAwesome,
                        title = if (state.isUserAsk) {
                            stringResource(R.string.ai_ask_result, state.noteCount)
                        } else {
                            stringResource(R.string.ai_summary_result, state.noteCount)
                        },
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    MarkdownText(
                        markdown = state.summary.orEmpty(),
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
