package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiChannel
import com.ldlywt.note.ai.AiFeatureKind
import com.ldlywt.note.ai.AiFeatureViewModel
import com.ldlywt.note.ai.AiInsightViewModel
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import dev.jeziellago.compose.markdowntext.MarkdownText

/** AI 二级页统一顶栏：返回 + 标题（+ 一行副标题）。 */
@Composable
private fun AiHubTopBar(
    navController: NavHostController,
    title: String,
    subtitle: String? = null,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .padding(horizontal = tokens.spaceS - 2.dp, vertical = tokens.spaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { navController.debouncedPopBackStack() },
            modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin)),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = SaltTheme.colors.text,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 主按钮胶囊（触控高度 ≥44dp）。 */
@Composable
private fun AiHubPrimaryButton(text: String, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = tokens.touchTargetMin)
            .clip(RoundedCornerShape(99.dp))
            .background(palette.primary)
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM - 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(tokens.iconGlyph - 4.dp),
            )
            Spacer(modifier = Modifier.width(tokens.spaceXs))
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

/**
 * AI 对话列表页：历史会话列表（点进 AiChat 继续聊，左滑/点删除图标删会话）
 * + 顶部新建对话。无历史时空状态 + 新建按钮。
 */
@Composable
fun AiChatListPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        val tokens = LocalDensityTokens.current
        val viewModel: AiSummaryViewModel = hiltViewModel()
        val uiState by viewModel.uiState.collectAsState()
        RYScaffold(
            navController = null,
            customTopBar = {
                AiHubTopBar(
                    navController = navController,
                    title = stringResource(R.string.ai_hub_chat_title),
                    subtitle = stringResource(R.string.ai_chat_history_sub),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SaltTheme.colors.background)
                    .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
            ) {
                AiHubPrimaryButton(text = stringResource(R.string.ai_chat_new)) {
                    navController.navigate(Screen.AiChat(newChat = true))
                }
                Spacer(modifier = Modifier.height(tokens.spaceM))
                if (uiState.sessions.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AiIconBox(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            accent = LocalAppPalette.current.primary,
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceM))
                        Text(
                            text = stringResource(R.string.ai_chat_history_empty),
                            fontSize = 14.sp,
                            color = SaltTheme.colors.subText,
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceXs))
                        Text(
                            text = stringResource(R.string.ai_hub_chat_empty_desc),
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                    ) {
                        items(uiState.sessions, key = { it.id }) { session ->
                            AiHistorySessionRow(
                                session = session,
                                active = session.id == uiState.currentSessionId,
                                onSelect = {
                                    navController.navigate(Screen.AiChat(sessionId = session.id))
                                },
                                onDelete = { viewModel.deleteSession(session.id) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(tokens.spaceM))
                    Text(
                        text = stringResource(R.string.ai_chat_clear_all_history),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = tokens.touchTargetMin)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { viewModel.clearAllSessions() }
                            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS + 1.dp),
                    )
                }
            }
        }
    }
}

/**
 * AI 配置页：通道选择（智谱免费 Key / DeepSeek 自备 Key）+ Key 填写
 * + 自动标签 + 洞察频率。未填 Key 时入口门控先跳这里。
 */
@Composable
fun AiSettingsPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        val tokens = LocalDensityTokens.current
        val keyViewModel: AiSettingsViewModel = hiltViewModel()
        val insightViewModel: AiInsightViewModel = hiltViewModel()
        val insightState by insightViewModel.uiState.collectAsState()
        var keyDialogChannel by remember { mutableStateOf<AiChannel?>(null) }
        RYScaffold(
            navController = null,
            customTopBar = {
                AiHubTopBar(
                    navController = navController,
                    title = stringResource(R.string.ai_settings_title),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SaltTheme.colors.background)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 2.dp,
                            shape = RoundedCornerShape(tokens.groupCardCorner),
                            clip = false,
                        )
                        .clip(RoundedCornerShape(tokens.groupCardCorner))
                        .background(aiCardColor())
                        .padding(tokens.spaceL + 2.dp),
                ) {
                    AiSettingsContent(
                        insightFrequency = insightState.frequency,
                        onFrequencyChange = insightViewModel::setFrequency,
                        onOpenKey = { channel -> keyDialogChannel = channel },
                    )
                }
            }
        }
        keyDialogChannel?.let { channel ->
            ApiKeyDialog(
                viewModel = keyViewModel,
                channel = channel,
                onDismiss = { keyDialogChannel = null },
            )
        }
    }
}

/**
 * 灵感功能结果页（旧笔记重逢 / 本月回顾 / 待办梳理共用）：
 * 进页即生成，结果可存为笔记、可换一条/重试、可继续对话深聊，
 * 引用笔记可点开核对原文。
 */
@Composable
fun AiFeaturePage(navController: NavHostController, feature: String) {
    AiProGate(navController = navController) {
        val tokens = LocalDensityTokens.current
        val palette = LocalAppPalette.current
        val kind = remember(feature) {
            AiFeatureKind.entries.firstOrNull { it.name == feature }
                ?: AiFeatureKind.OLD_NOTE
        }
        val viewModel: AiFeatureViewModel = hiltViewModel()
        val state by viewModel.uiState.collectAsState()
        LaunchedEffect(kind) { viewModel.generate(kind) }

        val titleRes = when (kind) {
            AiFeatureKind.OLD_NOTE -> R.string.ai_feature_old_note_title
            AiFeatureKind.MONTHLY_REVIEW -> R.string.ai_feature_monthly_title
            AiFeatureKind.TODO_DIGEST -> R.string.ai_feature_todo_title
        }
        val descRes = when (kind) {
            AiFeatureKind.OLD_NOTE -> R.string.ai_feature_old_note_desc
            AiFeatureKind.MONTHLY_REVIEW -> R.string.ai_feature_monthly_desc
            AiFeatureKind.TODO_DIGEST -> R.string.ai_feature_todo_desc
        }
        val icon: ImageVector = when (kind) {
            AiFeatureKind.OLD_NOTE -> Icons.Outlined.Replay
            AiFeatureKind.MONTHLY_REVIEW -> Icons.Outlined.TrendingUp
            AiFeatureKind.TODO_DIGEST -> Icons.Outlined.Checklist
        }
        val title = stringResource(titleRes)
        val savedText = stringResource(R.string.ai_year_letter_saved)
        val saveFailedText = stringResource(R.string.ai_feature_save_failed)
        val deepChatPrompt = stringResource(R.string.ai_feature_deep_chat_prompt, title)

        RYScaffold(
            navController = null,
            customTopBar = {
                AiHubTopBar(
                    navController = navController,
                    title = title,
                    subtitle = stringResource(descRes),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SaltTheme.colors.background)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 2.dp,
                            shape = RoundedCornerShape(tokens.groupCardCorner),
                            clip = false,
                        )
                        .clip(RoundedCornerShape(tokens.groupCardCorner))
                        .background(aiCardColor())
                        .padding(tokens.spaceL),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AiIconBox(icon = icon, accent = palette.primary)
                        Spacer(modifier = Modifier.width(tokens.rowIconGap))
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(tokens.spaceM))
                    when {
                        state.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = palette.primary,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(tokens.spaceS))
                            Text(
                                text = stringResource(R.string.ai_feature_loading),
                                fontSize = 13.sp,
                                color = SaltTheme.colors.subText,
                            )
                        }
                        state.error != null -> Text(
                            text = state.error.orEmpty(),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = SaltTheme.colors.subText,
                        )
                        state.result != null -> MarkdownText(
                            markdown = state.result?.text.orEmpty(),
                            style = SaltTheme.textStyles.paragraph.copy(
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = SaltTheme.colors.text,
                            ),
                        )
                    }
                    if (state.result != null || state.error != null) {
                        Spacer(modifier = Modifier.height(tokens.rowPaddingH))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.result != null) {
                                Text(
                                    text = stringResource(
                                        if (state.saved) R.string.ai_year_letter_saved
                                        else R.string.ai_year_letter_save,
                                    ),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .heightIn(min = tokens.touchTargetMin)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.primary)
                                        .clickable {
                                            viewModel.save(title) { saved ->
                                                toast(
                                                    if (saved) savedText else saveFailedText,
                                                )
                                            }
                                        }
                                        .padding(
                                            horizontal = tokens.spaceL,
                                            vertical = tokens.spaceS + 1.dp,
                                        ),
                                )
                                Text(
                                    text = stringResource(R.string.ai_insight_deep_chat),
                                    fontSize = 13.sp,
                                    color = palette.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .heightIn(min = tokens.touchTargetMin)
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable {
                                            navController.navigate(
                                                Screen.AiChat(
                                                    initialPrompt = deepChatPrompt,
                                                    newChat = true,
                                                    pinnedNoteIds = state.result
                                                        ?.references?.map { it.noteId }
                                                        .orEmpty(),
                                                    pinnedOnly = true,
                                                ),
                                            )
                                        }
                                        .padding(
                                            horizontal = tokens.spaceM,
                                            vertical = tokens.spaceS + 1.dp,
                                        ),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .heightIn(min = tokens.touchTargetMin)
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { viewModel.regenerate() }
                                    .padding(
                                        horizontal = tokens.spaceM,
                                        vertical = tokens.spaceS + 1.dp,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = SaltTheme.colors.subText,
                                    modifier = Modifier.size(tokens.iconGlyph - 6.dp),
                                )
                                Spacer(modifier = Modifier.width(tokens.spaceXs))
                                Text(
                                    text = stringResource(
                                        if (state.error != null) {
                                            R.string.ai_random_insight_retry
                                        } else {
                                            R.string.ai_random_insight_again
                                        },
                                    ),
                                    fontSize = 13.sp,
                                    color = SaltTheme.colors.subText,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                val references = state.result?.references.orEmpty()
                if (references.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(tokens.spaceL))
                    Text(
                        text = stringResource(R.string.ai_random_insight_references),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.subText,
                    )
                    Spacer(modifier = Modifier.height(tokens.sectionGap))
                    references.forEach { reference ->
                        AiReferenceNoteCard(
                            reference = reference,
                            onClick = {
                                navController.navigate(Screen.MemoPreview(reference.noteId))
                            },
                        )
                        Spacer(modifier = Modifier.height(tokens.sectionGap))
                    }
                }
                Spacer(modifier = Modifier.height(tokens.spaceS))
            }
        }
    }
}
