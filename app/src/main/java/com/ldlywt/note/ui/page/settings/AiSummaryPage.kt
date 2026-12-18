package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.first
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiSummaryUiState
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.SummaryRange
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.moriafly.salt.ui.ItemTitle
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import dev.jeziellago.compose.markdowntext.MarkdownText

/**
 * AI 笔记总结页：选择时间范围后，把该范围内的笔记交给 DeepSeek 总结与思考。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun AiSummaryPage(navController: NavHostController) {
    val viewModel: AiSummaryViewModel = hiltViewModel()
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
                .background(com.moriafly.salt.ui.SaltTheme.colors.background),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.ai_summary_desc),
                    style = com.moriafly.salt.ui.SaltTheme.textStyles.paragraph,
                    color = com.moriafly.salt.ui.SaltTheme.colors.subText,
                )
            }

            item {
                ItemTitle(text = stringResource(R.string.ai_range_title))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryRange.entries.forEach { range ->
                        RangeChip(
                            label = stringResource(range.labelRes),
                            selected = uiState.range == range,
                            onClick = { viewModel.setRange(range) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                TextButton(
                    onClick = { viewModel.generate() },
                    enabled = isConfigured && !uiState.isGenerating,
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
                        style = com.moriafly.salt.ui.SaltTheme.textStyles.sub,
                        color = com.moriafly.salt.ui.SaltTheme.colors.subText,
                    )
                }
            }

            item {
                ItemTitle(text = stringResource(R.string.ai_ask_title))
                OutlinedTextField(
                    value = uiState.userInput,
                    onValueChange = viewModel::setUserInput,
                    label = { Text(stringResource(R.string.ai_ask_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                    ),
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = { viewModel.ask() },
                    enabled = isConfigured && uiState.userInput.isNotBlank() && !uiState.isGenerating,
                    text = stringResource(R.string.ai_ask_send),
                )
                if (!isConfigured) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.ai_key_missing_hint),
                        style = com.moriafly.salt.ui.SaltTheme.textStyles.sub,
                        color = com.moriafly.salt.ui.SaltTheme.colors.subText,
                    )
                }
            }

            item {
                SummaryResult(state = uiState)
            }

            item { Spacer(modifier = Modifier.height(60.dp)) }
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
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) {
                    com.moriafly.salt.ui.SaltTheme.colors.highlight
                } else {
                    com.moriafly.salt.ui.SaltTheme.colors.subBackground
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) {
                com.moriafly.salt.ui.SaltTheme.colors.background
            } else {
                com.moriafly.salt.ui.SaltTheme.colors.text
            },
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SummaryResult(state: AiSummaryUiState) {
    when {
        state.isGenerating -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(com.moriafly.salt.ui.SaltTheme.colors.subBackground),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = com.moriafly.salt.ui.SaltTheme.colors.highlight,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.ai_generating_hint),
                        style = com.moriafly.salt.ui.SaltTheme.textStyles.sub,
                        color = com.moriafly.salt.ui.SaltTheme.colors.subText,
                    )
                }
            }
        }

        state.error != null -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(com.moriafly.salt.ui.SaltTheme.colors.subBackground)
                    .padding(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.ai_summary_failed),
                    style = com.moriafly.salt.ui.SaltTheme.textStyles.main,
                    color = com.moriafly.salt.ui.SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.error.orEmpty(),
                    style = com.moriafly.salt.ui.SaltTheme.textStyles.paragraph,
                    color = com.moriafly.salt.ui.SaltTheme.colors.subText,
                )
            }
        }

        state.summary != null -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(com.moriafly.salt.ui.SaltTheme.colors.subBackground)
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = com.moriafly.salt.ui.SaltTheme.colors.highlight,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = if (state.isUserAsk) {
                            stringResource(R.string.ai_ask_result, state.noteCount)
                        } else {
                            stringResource(R.string.ai_summary_result, state.noteCount)
                        },
                        style = com.moriafly.salt.ui.SaltTheme.textStyles.main,
                        color = com.moriafly.salt.ui.SaltTheme.colors.text,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                MarkdownText(
                    markdown = state.summary.orEmpty(),
                    style = com.moriafly.salt.ui.SaltTheme.textStyles.paragraph.copy(fontSize = 15.sp, lineHeight = 24.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(com.moriafly.salt.ui.SaltTheme.colors.subBackground),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.ai_summary_placeholder),
                    style = com.moriafly.salt.ui.SaltTheme.textStyles.sub,
                    color = com.moriafly.salt.ui.SaltTheme.colors.subText,
                )
            }
        }
    }
}
