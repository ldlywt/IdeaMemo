package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Replay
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiChannel
import com.ldlywt.note.ai.AiFeatureKind
import com.ldlywt.note.ai.AiFeatureViewModel
import com.ldlywt.note.ai.AiInsightFrequency
import com.ldlywt.note.ai.AiInsightViewModel
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.gentleSway
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import dev.jeziellago.compose.markdowntext.MarkdownText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * AI 页颜色令牌：白卡 + 浅灰底，选中/发送走当前主题色。
 * 字段名保留兼容旧调用：orange=主题色 strong、peach=主题色浅底、dark=白卡。
 */
internal object AiDesign {
    val orange: Color @Composable get() = LocalAppPalette.current.strong
    val orangeDeep: Color @Composable get() = LocalAppPalette.current.primary
    val peach: Color @Composable get() = LocalAppPalette.current.soft
    val peach2: Color @Composable get() = LocalAppPalette.current.soft
    val sub: Color @Composable get() = SaltTheme.colors.subText
    val line: Color @Composable get() = SaltTheme.colors.stroke
    val dark: Color @Composable get() = SaltTheme.colors.subBackground
    val darkSub: Color @Composable get() = SaltTheme.colors.subText
    val darkBody: Color @Composable get() = SaltTheme.colors.subText
    val spark: Color @Composable get() = LocalAppPalette.current.primary
    val letterBorder: Color @Composable get() = SaltTheme.colors.stroke
    val letterSub: Color @Composable get() = SaltTheme.colors.subText
    val green: Color @Composable get() = LocalAppPalette.current.primary
}

@Composable
internal fun aiPeach(): Color = LocalAppPalette.current.soft

@Composable
internal fun aiPeach2(): Color = LocalAppPalette.current.soft

/** 设计相对时间：今天 HH:mm / 昨天 / M月d日。 */
@Composable
internal fun aiRelativeTime(time: Long): String {
    val yesterday = stringResource(R.string.ai_hub_time_yesterday)
    return remember(time, yesterday) {
        val cal = Calendar.getInstance().apply { timeInMillis = time }
        val today = Calendar.getInstance()
        val sameDay = cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        val yest = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val isYesterday = cal.get(Calendar.YEAR) == yest.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == yest.get(Calendar.DAY_OF_YEAR)
        when {
            sameDay -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(time)
            isYesterday -> yesterday
            Locale.getDefault().language == "zh" ->
                SimpleDateFormat("M月d日", Locale.getDefault()).format(time)
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(time)
        }
    }
}

/** 二级页顶栏（Muse 原版）：悬浮白圆返回 + 居中标题。 */
@Composable
internal fun AiDesignTopBar(
    navController: NavHostController,
    title: String,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(37.dp)
                .shadow(8.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(SaltTheme.colors.subBackground)
                .clickable { navController.debouncedPopBackStack() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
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
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** 唯一主按钮：黑色胶囊，无发光。 */
@Composable
internal fun AiDesignPrimaryButton(
    text: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    showPlus: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) AiDesign.orange else AiDesign.orange.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showPlus) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = LocalAppPalette.current.onStrong,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalAppPalette.current.onStrong,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** 次按钮：灰底胶囊。 */
@Composable
internal fun AiDesignGhostButton(
    text: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(SaltTheme.colors.background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 白卡：28dp 圆角、无描边、内边距 20（分组卡）。 */
@Composable
internal fun AiDesignCard(
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(aiCardColor())
            .padding(15.dp),
    ) { content() }
}

/** 统一图标位：黑色线条图标，无框无彩底。 */
@Composable
internal fun AiDesignIconBox(
    icon: ImageVector,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    corner: androidx.compose.ui.unit.Dp = 8.dp,
    iconSize: androidx.compose.ui.unit.Dp = 19.dp,
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SaltTheme.colors.text,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 已配置状态条：白卡行 24dp 圆角 + 蓝点 + 已连接通道，点进配置页。 */
@Composable
internal fun AiReadyBar(providerName: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(aiCardColor())
            .motionClickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AiDesign.green))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.ai_hub_ready, providerName),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** 未配置 Key 卡：白卡 28dp 圆角，钥匙图标 + 说明 + 去配置/怎么获取。 */
@Composable
internal fun AiKeySetupCardDesign(onSetup: () -> Unit, onHow: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(aiCardColor())
            .padding(15.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            AiDesignIconBox(icon = Icons.Outlined.VpnKey)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_v3_no_key_title),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.ai_no_key_desc_both),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiDesignPrimaryButton(
                text = stringResource(R.string.ai_hub_key_action),
                modifier = Modifier.weight(1f),
                onClick = onSetup,
            )
            AiDesignGhostButton(
                text = stringResource(R.string.ai_hub_key_how),
                modifier = Modifier.width(118.dp),
                onClick = onHow,
            )
        }
    }
}


/**
 * 年度报告入口卡：AI 栏目首个。深暖海报卡 + 热力点阵 + 真实篇数/活跃天数，
 * 点击跳 8 页年度报告（本地统计，不需要 Key，薪火门控在报告页）。
 */
@Composable
internal fun AiAnnualReportEntryCard(
    year: Int,
    noteCount: Int,
    activeDays: Int,
    onClick: () -> Unit,
) {
    val accent = LocalAppPalette.current.strong
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF2A1B10), Color(0xFF171009))),
            )
            .motionClickable(haptic = true, onClick = onClick),
    ) {
        // 热力点阵装饰（右下）
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 12.dp)
                .size(width = 104.dp, height = 44.dp),
        ) {
            val cols = 12
            val rows = 5
            val gapX = size.width / cols
            val gapY = size.height / rows
            for (c in 0 until cols) for (r in 0 until rows) {
                val lit = (c * 7 + r * 3) % 5
                drawCircle(
                    color = accent.copy(alpha = 0.18f + lit * 0.18f),
                    radius = 3.2.dp.toPx(),
                    center = Offset(gapX * (c + 0.5f), gapY * (r + 0.5f)),
                )
            }
        }
        Column(modifier = Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.ai_annual_title, year),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF6EA),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFFC9A98C),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.ai_annual_entry_desc),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Color(0xFFC9A98C),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.ai_annual_entry_badge, noteCount, activeDays),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * AI 对话主卡：白色 hero 卡 28dp 圆角置顶（黑色不做背景），带最近对话预览，
 * 整卡点进对话列表页。
 */
@Composable
internal fun AiChatEntryCard(
    recentTitle: String?,
    recentTime: Long?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(aiCardColor())
            .motionClickable(haptic = true, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = SaltTheme.colors.text,
                        modifier = Modifier.size(25.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_hub_chat_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.text,
                    )
                    Text(
                        text = stringResource(R.string.ai_hub_chat_sub),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Box(
                    modifier = Modifier.size(22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = Color(0xFFC4C4C9),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SaltTheme.colors.background)
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (recentTitle.isNullOrBlank()) {
                        stringResource(R.string.ai_hub_recent_empty)
                    } else {
                        stringResource(R.string.ai_hub_recent, recentTitle)
                    },
                    fontSize = 13.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (recentTime != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = aiRelativeTime(recentTime),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** 迷你信封：卡面封身 + 主题气泡色封口三角 + 主题主色邮戳圆。 */
@Composable
internal fun AiMiniEnvelope() {
    val lineColor = AiDesign.line
    val flapColor = com.ldlywt.note.ui.theme.LocalThemeTokens.current.bubbleMe
    val stampColor = LocalAppPalette.current.primary
    val bodyColor = SaltTheme.colors.subBackground
    Canvas(modifier = Modifier.size(width = 52.dp, height = 38.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = bodyColor,
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = lineColor,
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx()),
        )
        val flap = Path().apply {
            moveTo(2.dp.toPx(), 2.dp.toPx())
            lineTo(w - 2.dp.toPx(), 2.dp.toPx())
            lineTo(w / 2f, 22.dp.toPx())
            close()
        }
        drawPath(flap, color = flapColor)
        drawCircle(
            color = stampColor,
            radius = 5.5.dp.toPx(),
            center = Offset(w - 10.5.dp.toPx(), h - 10.5.dp.toPx()),
        )
    }
}

/** 写给自己的信卡：白色功能块 24dp + 信封，与洞察卡并排。 */
@Composable
internal fun AiLetterEntryCard(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val isDark = LocalAppPalette.current.isDark
    Box(
        modifier = modifier
            .heightIn(min = 172.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(aiCardColor())
            .motionClickable(haptic = true, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(14.dp),
        ) {
            // 信封图标轻晃暗示可拆
            Box(modifier = Modifier.gentleSway()) { AiMiniEnvelope() }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.ai_year_letter_title),
                fontSize = 15.5.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.ai_year_letter_desc),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = AiDesign.letterSub,
            )
        }
    }
}

/** AI 洞察卡：白色功能块 24dp + 黑色星光图标 + 每日一条状态。 */
@Composable
internal fun AiInsightEntryCard(
    dailyText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 172.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(aiCardColor())
            .motionClickable(haptic = true, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .heightIn(min = 172.dp)
                .padding(14.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.ai_random_insight_title),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.ai_random_insight_desc),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = AiDesign.darkSub,
            )
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = dailyText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 功能格：白卡 24dp 圆角、无描边，黑线图标 + 标题 + 说明 + 底部徽章。 */
@Composable
internal fun AiHubTile(
    icon: ImageVector,
    title: String,
    desc: String,
    badge: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .heightIn(min = 118.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(aiCardColor())
            .motionClickable(onClick = onClick)
            .padding(14.dp),
    ) {
        AiDesignIconBox(icon = icon)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = desc,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = badge,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * AI 对话列表页（设计 chat 页）：橙色「＋ 新对话」置顶，
 * 会话白卡圆角22（蜜桃头像首字 + 标题 + 预览 + 时间），左滑删除。
 */
@Composable
fun AiChatListPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        val viewModel: AiSummaryViewModel = hiltViewModel()
        val uiState by viewModel.uiState.collectAsState()
        RYScaffold(
            navController = null,
            customTopBar = {
                AiDesignTopBar(
                    navController = navController,
                    title = stringResource(R.string.ai_hub_chat_title),
                    subtitle = stringResource(R.string.ai_chat_list_sub),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 12.dp),
            ) {
                AiDesignPrimaryButton(
                    text = stringResource(R.string.ai_chat_new),
                    showPlus = true,
                ) {
                    navController.navigate(Screen.AiChat(newChat = true))
                }
                Spacer(modifier = Modifier.height(18.dp))
                if (uiState.sessions.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AiDesignIconBox(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            size = 50.dp,
                            corner = 16.dp,
                            iconSize = 25.dp,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.ai_chat_history_empty),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.text,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.ai_hub_chat_empty_desc),
                            fontSize = 13.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.ai_chat_clear_all_history),
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.clearAllSessions() }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                    )
                }
            }
        }
    }
}

/**
 * AI 配置页（设计 config 页）：智谱/DeepSeek 双选卡 + Key 输入框 + 锁说明
 * + 保存并启用 + 获取教程；下方保留自动标签与洞察频率（更多设置）。
 * 未填 Key 时入口门控先跳这里，保存成功自动返回。
 */
@Composable
fun AiSettingsPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        val keyViewModel: AiSettingsViewModel = hiltViewModel()
        val insightViewModel: AiInsightViewModel = hiltViewModel()
        val insightState by insightViewModel.uiState.collectAsState()
        val scope = rememberCoroutineScope()
        val channel by SharedPreferencesUtils.aiChannel.collectAsState(AiChannel.ZHIPU)
        val zhipuKey by SharedPreferencesUtils.zhipuApiKey.collectAsState(null)
        val deepSeekKey by SharedPreferencesUtils.deepSeekApiKey.collectAsState(null)
        var draft by remember(channel) { mutableStateOf("") }
        var showTutorial by remember { mutableStateOf(false) }
        val configured = when (channel) {
            AiChannel.ZHIPU -> !zhipuKey.isNullOrBlank()
            AiChannel.DEEPSEEK -> !deepSeekKey.isNullOrBlank()
        }
        val providerName = stringResource(
            if (channel == AiChannel.ZHIPU) R.string.ai_provider_zhipu
            else R.string.ai_provider_deepseek,
        )
        val savedToast = stringResource(R.string.ai_config_saved, providerName)
        RYScaffold(
            navController = null,
            customTopBar = {
                AiDesignTopBar(
                    navController = navController,
                    title = stringResource(R.string.ai_config_title),
                    subtitle = stringResource(R.string.ai_config_sub),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 40.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProviderButton(
                        name = stringResource(R.string.ai_provider_zhipu),
                        sub = stringResource(R.string.ai_config_zhipu_sub),
                        selected = channel == AiChannel.ZHIPU,
                        modifier = Modifier.weight(1f),
                    ) {
                        scope.launch { SharedPreferencesUtils.updateAiChannel(AiChannel.ZHIPU) }
                    }
                    AiProviderButton(
                        name = stringResource(R.string.ai_provider_deepseek),
                        sub = stringResource(R.string.ai_config_deepseek_sub),
                        selected = channel == AiChannel.DEEPSEEK,
                        modifier = Modifier.weight(1f),
                    ) {
                        scope.launch {
                            SharedPreferencesUtils.updateAiChannel(AiChannel.DEEPSEEK)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    placeholder = {
                        Text(
                            text = stringResource(
                                if (configured) R.string.ai_key_replace_hint
                                else R.string.ai_config_key_placeholder,
                            ),
                            fontSize = 15.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                        )
                    },
                    textStyle = TextStyle(fontSize = 15.sp, color = SaltTheme.colors.text),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = aiCardColor(),
                        unfocusedContainerColor = aiCardColor(),
                        focusedIndicatorColor = AiDesign.orange,
                        unfocusedIndicatorColor = AiDesign.line,
                        cursorColor = AiDesign.orange,
                    ),
                )
                Row(
                    modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 15.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = AiDesign.orange,
                        modifier = Modifier.size(17.dp).padding(top = 1.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_config_lock),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.weight(1f),
                    )
                }
                AiDesignPrimaryButton(
                    text = stringResource(R.string.ai_config_save),
                    enabled = draft.isNotBlank() || configured,
                ) {
                    scope.launch {
                        if (draft.isNotBlank()) {
                            if (channel == AiChannel.ZHIPU) {
                                SharedPreferencesUtils.updateZhipuApiKey(draft.trim())
                            } else {
                                SharedPreferencesUtils.updateDeepSeekApiKey(draft.trim())
                            }
                        }
                        SharedPreferencesUtils.updateAiChannel(channel)
                        draft = ""
                        toast(savedToast)
                        navController.debouncedPopBackStack()
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                AiDesignGhostButton(text = stringResource(R.string.ai_config_tutorial)) {
                    showTutorial = true
                }
                Spacer(modifier = Modifier.height(26.dp))
                Text(
                    text = stringResource(R.string.ai_config_more),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                )
                AiDesignGhostButton(text = stringResource(R.string.ai_skill_memory_title)) {
                    navController.navigate(Screen.AiMemoryProfile) { launchSingleTop = true }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AiDesignCard {
                    AutoTagSettingCard()
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = stringResource(R.string.ai_insight_freq_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SaltTheme.colors.text,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.ai_insight_freq_desc),
                        fontSize = 12.5.sp,
                        color = SaltTheme.colors.subText,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiScopeChip(
                            label = stringResource(R.string.ai_insight_freq_daily),
                            selected = insightState.frequency == AiInsightFrequency.DAILY,
                            onClick = {
                                insightViewModel.setFrequency(AiInsightFrequency.DAILY)
                            },
                        )
                        AiScopeChip(
                            label = stringResource(R.string.ai_insight_freq_important),
                            selected = insightState.frequency == AiInsightFrequency.IMPORTANT_ONLY,
                            onClick = {
                                insightViewModel.setFrequency(AiInsightFrequency.IMPORTANT_ONLY)
                            },
                        )
                        AiScopeChip(
                            label = stringResource(R.string.ai_insight_freq_off),
                            selected = insightState.frequency == AiInsightFrequency.OFF,
                            onClick = {
                                insightViewModel.setFrequency(AiInsightFrequency.OFF)
                            },
                        )
                    }
                }
            }
        }
        if (showTutorial) {
            ApiKeyDialog(
                viewModel = keyViewModel,
                channel = channel,
                onDismiss = { showTutorial = false },
            )
        }
    }
}

/** 配置页通道双选钮（.provider button）：选中橙描边 + 浅蜜桃底。 */
@Composable
private fun AiProviderButton(
    name: String,
    sub: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) aiPeach2() else SaltTheme.colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = name,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                selected -> SaltTheme.colors.text
                else -> SaltTheme.colors.subText
            },
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = sub,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
        )
    }
}

/**
 * 灵感功能结果页（设计 reunion / month / todo 页共用骨架）：
 * 进页即生成；旧笔记重逢=原文卡+左橙线感悟，本月回顾=三统计+小结卡，
 * 待办梳理=清单卡+篇数说明。结果可存为笔记、可深聊、可换一条，
 * 引用笔记可点开核对原文。
 */
@Composable
fun AiFeaturePage(navController: NavHostController, feature: String) {
    AiProGate(navController = navController) {
        val kind = remember(feature) {
            AiFeatureKind.entries.firstOrNull { it.name == feature }
                ?: AiFeatureKind.OLD_NOTE
        }
        val viewModel: AiFeatureViewModel = hiltViewModel()
        val state by viewModel.uiState.collectAsState()
        LaunchedEffect(kind) { viewModel.generate(kind) }

        val now = remember { Calendar.getInstance() }
        val titleRes = when (kind) {
            AiFeatureKind.OLD_NOTE -> R.string.ai_feature_old_note_title
            AiFeatureKind.MONTHLY_REVIEW -> R.string.ai_feature_monthly_title
            AiFeatureKind.TODO_DIGEST -> R.string.ai_feature_todo_title
        }
        val subtitle = when (kind) {
            AiFeatureKind.OLD_NOTE -> stringResource(R.string.ai_feature_old_note_desc)
            AiFeatureKind.MONTHLY_REVIEW -> stringResource(
                R.string.ai_feature_month_sub,
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1,
            )
            AiFeatureKind.TODO_DIGEST -> stringResource(R.string.ai_feature_todo_sub)
        }
        val title = stringResource(titleRes)
        val savedText = stringResource(R.string.ai_year_letter_saved)
        val saveFailedText = stringResource(R.string.ai_feature_save_failed)
        val deepChatPrompt = stringResource(R.string.ai_feature_deep_chat_prompt, title)
        val result = state.result
        val references = result?.references.orEmpty()

        fun save() {
            viewModel.save(title) { saved ->
                toast(if (saved) savedText else saveFailedText)
            }
        }
        fun deepChat() {
            navController.navigate(
                Screen.AiChat(
                    initialPrompt = deepChatPrompt,
                    newChat = true,
                    pinnedNoteIds = references.map { it.noteId },
                    pinnedOnly = true,
                ),
            )
        }

        RYScaffold(
            navController = null,
            customTopBar = {
                AiDesignTopBar(
                    navController = navController,
                    title = title,
                    subtitle = subtitle,
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 40.dp),
            ) {
                when {
                    state.loading -> AiDesignCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = AiDesign.orange,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.ai_feature_loading),
                                fontSize = 14.sp,
                                color = SaltTheme.colors.subText,
                            )
                        }
                    }
                    state.error != null -> {
                        AiDesignCard {
                            Text(
                                text = state.error.orEmpty(),
                                fontSize = 15.sp,
                                lineHeight = 24.sp,
                                color = SaltTheme.colors.text,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        AiDesignPrimaryButton(
                            text = stringResource(R.string.ai_random_insight_retry),
                            onClick = viewModel::regenerate,
                        )
                    }
                    result != null -> {
                        when (kind) {
                            AiFeatureKind.OLD_NOTE -> {
                                val ref = references.firstOrNull()
                                // 旧笔记重逢：旧卡从时间线深处升起 600ms
                                Box(
                                    modifier = Modifier.motionEnter(
                                        kind = MotionEnterKind.Hero, durationMs = Motion.Reunion
                                    )
                                ) {
                                AiDesignCard {
                                    if (ref != null) {
                                        Text(
                                            text = SimpleDateFormat(
                                                "yyyy年M月d日",
                                                Locale.getDefault(),
                                            ).format(ref.createTime) +
                                                if (ref.tags.isNotEmpty()) {
                                                    " · " + ref.tags.joinToString(" ")
                                                } else {
                                                    ""
                                                },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SaltTheme.colors.subText,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "「" + ref.excerpt.take(160) + "」",
                                            fontSize = 15.5.sp,
                                            lineHeight = 25.sp,
                                            color = SaltTheme.colors.text,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(aiPeach()),
                                        )
                                        Spacer(modifier = Modifier.width(13.dp))
                                        MarkdownText(
                                            markdown = result.text,
                                            // 生成长文不吞触摸，外层页面可上下滑动
                                            disableLinkMovementMethod = true,
                                            style = SaltTheme.textStyles.paragraph.copy(
                                                fontSize = 15.sp,
                                                lineHeight = 25.sp,
                                                color = SaltTheme.colors.subText,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                AiDesignPrimaryButton(
                                    text = stringResource(R.string.ai_feature_reunion_open),
                                    enabled = ref != null,
                                ) {
                                    ref?.let {
                                        navController.navigate(Screen.MemoPreview(it.noteId))
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                AiDesignGhostButton(
                                    text = stringResource(R.string.ai_feature_reunion_again),
                                    onClick = viewModel::regenerate,
                                )
                            }
                            AiFeatureKind.MONTHLY_REVIEW -> {
                                val stats = result.stats
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AiStatBox(
                                        value = (stats?.monthNoteCount ?: references.size)
                                            .toString(),
                                        label = stringResource(R.string.ai_feature_stat_notes),
                                        modifier = Modifier.weight(1f).motionEnter(index = 0, kind = MotionEnterKind.Pop, durationMs = Motion.Reunion),
                                    )
                                    AiStatBox(
                                        value = (stats?.monthActiveDays ?: 0).toString(),
                                        label = stringResource(R.string.ai_feature_stat_days),
                                        modifier = Modifier.weight(1f).motionEnter(index = 1, kind = MotionEnterKind.Pop, durationMs = Motion.Reunion, staggerStepMs = 90),
                                    )
                                    AiStatBox(
                                        value = stats?.monthTopTag ?: "—",
                                        label = stringResource(
                                            R.string.ai_feature_stat_top_tag,
                                        ),
                                        modifier = Modifier.weight(1f).motionEnter(
                                            index = 2, kind = MotionEnterKind.Pop,
                                            durationMs = Motion.Reunion, staggerStepMs = 90,
                                        ),
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                // 月回顾卡升起 600ms
                                Box(
                                    modifier = Modifier.motionEnter(
                                        kind = MotionEnterKind.Up, durationMs = Motion.Reunion, delayMs = 180L
                                    )
                                ) {
                                AiDesignCard {
                                    Text(
                                        text = stringResource(R.string.ai_feature_month_card),
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SaltTheme.colors.text,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    MarkdownText(
                                        markdown = result.text,
                                        // 生成长文不吞触摸，外层页面可上下滑动
                                        disableLinkMovementMethod = true,
                                        style = SaltTheme.textStyles.paragraph.copy(
                                            fontSize = 14.sp,
                                            lineHeight = 24.sp,
                                            color = SaltTheme.colors.subText,
                                        ),
                                    )
                                }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                AiDesignPrimaryButton(
                                    text = stringResource(
                                        if (state.saved) R.string.ai_year_letter_saved
                                        else R.string.ai_year_letter_save,
                                    ),
                                    onClick = ::save,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                AiDesignGhostButton(
                                    text = stringResource(R.string.ai_insight_deep_chat),
                                    onClick = ::deepChat,
                                )
                            }
                            AiFeatureKind.TODO_DIGEST -> {
                                AiDesignCard {
                                    MarkdownText(
                                        markdown = result.text,
                                        // 生成长文不吞触摸，外层页面可上下滑动
                                        disableLinkMovementMethod = true,
                                        style = SaltTheme.textStyles.paragraph.copy(
                                            fontSize = 15.sp,
                                            lineHeight = 25.sp,
                                            color = SaltTheme.colors.text,
                                        ),
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(
                                        R.string.ai_feature_todo_summary,
                                        result.stats?.todoNoteCount ?: references.size,
                                    ),
                                    fontSize = 13.5.sp,
                                    lineHeight = 22.sp,
                                    color = SaltTheme.colors.subText,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                AiDesignPrimaryButton(
                                    text = stringResource(
                                        if (state.saved) R.string.ai_year_letter_saved
                                        else R.string.ai_feature_todo_save,
                                    ),
                                    onClick = ::save,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                AiDesignGhostButton(
                                    text = stringResource(R.string.ai_insight_deep_chat),
                                    onClick = ::deepChat,
                                )
                            }
                        }
                        if (kind != AiFeatureKind.OLD_NOTE) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.ai_random_insight_again),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AiDesign.orange,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.regenerate() }
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                            )
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(
                                        if (state.saved) R.string.ai_year_letter_saved
                                        else R.string.ai_year_letter_save,
                                    ),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AiDesign.orange,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = ::save)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                )
                                Text(
                                    text = stringResource(R.string.ai_insight_deep_chat),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AiDesign.orange,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = ::deepChat)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                )
                            }
                        }
                        if (references.isNotEmpty() && kind != AiFeatureKind.OLD_NOTE) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.ai_random_insight_references),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SaltTheme.colors.subText,
                                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                            )
                            references.forEachIndexed { refIndex, reference ->
                                Box(
                                    modifier = Modifier.motionEnter(
                                        index = refIndex, kind = MotionEnterKind.Up,
                                        durationMs = Motion.Card, delayMs = 240L,
                                    )
                                ) {
                                AiReferenceNoteCard(
                                    reference = reference,
                                    onClick = {
                                        navController.navigate(
                                            Screen.MemoPreview(reference.noteId),
                                        )
                                    },
                                )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 本月回顾统计盒（.stat）：白卡圆角20，橙色大数字 + 小标签。 */
@Composable
private fun AiStatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(aiCardColor())
            .padding(horizontal = 8.dp, vertical = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AiDesign.orange,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
        )
    }
}

/** 入口页四卡图标（设计 SVG 对应 Material 图标）。 */
internal object AiHubIcons {
    val reunion: ImageVector = Icons.Outlined.Replay
    val month: ImageVector = Icons.Outlined.CalendarMonth
    val todo: ImageVector = Icons.Outlined.Checklist
    val tags: ImageVector = Icons.Outlined.LocalOffer
}
