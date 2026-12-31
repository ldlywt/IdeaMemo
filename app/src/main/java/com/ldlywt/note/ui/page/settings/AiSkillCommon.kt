package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.skill.displaySkillTag
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * AI Skill 页面共用组件：门控跳转、建议 chip、引用卡、加载/失败态。
 * 门控与现有 AI 模块一致：未开启薪火跳薪火计划页，未配 Key 跳 AI 配置页。
 */
@Composable
internal fun rememberAiSkillNavigator(navController: NavHostController): (Screen) -> Unit {
    val scope = rememberCoroutineScope()
    return { screen ->
        scope.launch {
            when {
                !SharedPreferencesUtils.proActivated.first() ->
                    navController.navigate(Screen.DonatePage) { launchSingleTop = true }
                !SharedPreferencesUtils.aiChannelReadyNow() ->
                    navController.navigate(Screen.AiSettings) { launchSingleTop = true }
                else -> navController.navigate(screen) { launchSingleTop = true }
            }
        }
    }
}

/** 薪火门控包装的 Skill 独立页骨架（设计顶栏 + 内容）。 */
@Composable
internal fun AiSkillScaffold(
    navController: NavHostController,
    title: String,
    subtitle: String? = null,
    help: AiHelpKind? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AiProGate(navController = navController) {
        RYScaffold(
            navController = null,
            customTopBar = {
                AiDesignTopBar(
                    navController = navController,
                    title = title,
                    subtitle = subtitle,
                    trailing = if (help == null && trailing == null) null else {
                        {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                trailing?.invoke()
                                if (help != null) AiHelpButton(help)
                            }
                        }
                    },
                )
            },
        ) {
            Box(modifier = Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiSkillChips(
    labels: List<String>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
) {
    val palette = LocalAppPalette.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val on = index in selected
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (on) palette.onStrong else SaltTheme.colors.text,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (on) palette.strong else SaltTheme.colors.subBackground)
                    .clickable { onToggle(index) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
internal fun AiSkillTagChip(tag: String, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val label = displaySkillTag(tag)
    if (label.isBlank()) return
    Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        color = SaltTheme.colors.subText,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SaltTheme.colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** 引用卡：编号 + 日期 + 摘要片段，点开跳原文（回答必带出处）。 */
@Composable
internal fun AiCitationCard(
    index: Int,
    bean: NoteShowBean,
    note: String? = null,
    onClick: () -> Unit,
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier.size(22.dp).clip(RoundedCornerShape(999.dp)).background(palette.strong),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onStrong,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(bean.note.createTime) +
                    bean.tagList.map { displaySkillTag(it.tag) }
                        .filter { it.isNotBlank() }.distinct()
                        .joinToString(" ", prefix = " · ").takeIf { it.length > 3 }.orEmpty(),
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bean.note.content.replace("\n", " ").take(120)
                    .ifBlank { bean.note.noteTitle.orEmpty() },
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = SaltTheme.colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
    }
}

@Composable
internal fun AiSkillLoading(text: String = stringResource(R.string.ai_skill_generating)) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = palette.primary,
            strokeWidth = 2.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = text, fontSize = 13.sp, color = SaltTheme.colors.subText)
    }
}

@Composable
internal fun AiSkillError(message: String, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.height(12.dp))
        AiDesignGhostButton(text = stringResource(R.string.ai_skill_image_retry), onClick = onRetry)
    }
}

@Composable
internal fun AiSkillSectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
    )
}

/** AI 建议卡外壳：白卡 28dp 圆角。 */
@Composable
internal fun AiSuggestionCard(content: @Composable () -> Unit) {
    AiDesignCard { content() }
}

@Composable
internal fun AiSkillCloseButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(999.dp)).background(SaltTheme.colors.background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.close),
            tint = SaltTheme.colors.subText,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * AI 功能说明（问号）：每个功能页顶栏右上角白色圆形问号，
 * 点击底部上滑弹层讲清干什么 / 怎么用 / 数据去哪。
 * 正文字符串以空行分段，每段首行是小标题。
 */
internal enum class AiHelpKind(val titleRes: Int, val bodyRes: Int) {
    Memory(R.string.ai_skill_memory_title, R.string.ai_help_memory),
    Timeline(R.string.ai_timeline_title, R.string.ai_help_timeline),
    Semantic(R.string.ai_skill_semantic_title, R.string.ai_help_semantic),
    Letter(R.string.ai_year_letter_title, R.string.ai_help_letter),
    Insight(R.string.ai_random_insight_title, R.string.ai_help_insight),
    Annual(R.string.ai_help_annual_title, R.string.ai_help_annual),
    OldNote(R.string.ai_feature_old_note_title, R.string.ai_help_old_note),
    Monthly(R.string.ai_feature_monthly_title, R.string.ai_help_monthly),
    Todo(R.string.ai_feature_todo_title, R.string.ai_help_todo),
    TagOrganize(R.string.ai_tag_organize_title, R.string.ai_help_tag_organize),
    Echo(R.string.ai_skill_echo_title, R.string.ai_help_echo),
    ImageCard(R.string.ai_skill_image_title, R.string.ai_help_image_card),
    Studio(R.string.ai_skill_studio_title, R.string.ai_help_studio),
    Threads(R.string.ai_skill_thread_title, R.string.ai_help_threads),
}

/** 顶栏问号按钮：默认与返回键同尺寸（48dp）白色圆形，可按页面风格调色。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiHelpButton(
    help: AiHelpKind,
    size: Dp = 48.dp,
    containerColor: Color? = null,
    tintColor: Color? = null,
) {
    var show by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(size)
            .shadow(8.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(containerColor ?: SaltTheme.colors.subBackground)
            .clickable { show = true },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.ai_help_desc),
            tint = tintColor ?: SaltTheme.colors.text,
            modifier = Modifier.size(22.dp),
        )
    }
    if (show) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { show = false },
            sheetState = sheetState,
            containerColor = SaltTheme.colors.subBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { SaltDragHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(help.titleRes),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    AiSkillCloseButton(onClick = { show = false })
                }
                stringResource(help.bodyRes).split("\n\n").forEach { section ->
                    val lines = section.split("\n", limit = 2)
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = lines.first(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalAppPalette.current.primary,
                    )
                    if (lines.size > 1) {
                        Text(
                            text = lines[1],
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            color = SaltTheme.colors.text,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                AiDesignPrimaryButton(
                    text = stringResource(R.string.ai_help_got_it),
                    onClick = { show = false },
                )
            }
        }
    }
}
