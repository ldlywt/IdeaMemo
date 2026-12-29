package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.skill.displaySkillTag
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.RYScaffold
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
    content: @Composable () -> Unit,
) {
    AiProGate(navController = navController) {
        RYScaffold(
            navController = null,
            customTopBar = {
                AiDesignTopBar(navController = navController, title = title, subtitle = subtitle)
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
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (on) palette.onStrong else palette.primary,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (on) palette.primary else palette.soft)
                    .clickable { onToggle(index) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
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
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        color = palette.primary,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(palette.soft)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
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
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier.size(22.dp).clip(CircleShape).background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onStrong,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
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
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = SaltTheme.colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = palette.primary,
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = palette.primary,
            strokeWidth = 2.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, fontSize = 13.5.sp, color = SaltTheme.colors.subText)
    }
}

@Composable
internal fun AiSkillError(message: String, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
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
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

/** AI 建议卡外壳：AI 头像点 + 卡片（设计 airow/aicard）。 */
@Composable
internal fun AiSuggestionCard(content: @Composable () -> Unit) {
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(palette.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.onStrong,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            AiDesignCard { content() }
        }
    }
}

@Composable
internal fun AiSkillCloseButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onClick),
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
