package com.ldlywt.note.ui.page.settings

import android.content.Intent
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.ldlywt.note.ai.AiInsightType
import com.ldlywt.note.ai.AiInsightViewModel
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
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
 * AI 入口页设计令牌（严格按设计空间 ideamemo-airu-kou-ye-she-ji）：
 * 橙 #D96A16 / 深橙 #C25A0D / 蜜桃 #FDEADD / 浅蜜桃 #FDF1E4 /
 * 墨 #1D1A17 / 次字 #8A837C / 线 #EEE7DF / 底 #F6F5F3 / 深卡 #262019。
 * 深色模式下白卡与蜜桃底自动换深色等价色，橙色主卡与深色洞察卡保持设计色。
 */
internal object AiDesign {
    val orange = Color(0xFFD96A16)
    val orangeDeep = Color(0xFFC25A0D)
    val peach = Color(0xFFFDEADD)
    val peach2 = Color(0xFFFDF1E4)
    val sub = Color(0xFF8A837C)
    val line = Color(0xFFEEE7DF)
    val dark = Color(0xFF262019)
    val darkSub = Color(0xFFB8A893)
    val darkBody = Color(0xFFCFC2AE)
    val spark = Color(0xFFF0A35C)
    val letterBorder = Color(0xFFF3DDC2)
    val letterSub = Color(0xFF9A7C5C)
    val green = Color(0xFF3D9D63)
}

@Composable
internal fun aiPeach(): Color =
    if (LocalAppPalette.current.isDark) AiDesign.orange.copy(alpha = 0.22f) else AiDesign.peach

@Composable
internal fun aiPeach2(): Color =
    if (LocalAppPalette.current.isDark) AiDesign.orange.copy(alpha = 0.16f) else AiDesign.peach2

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

/** 内部页顶栏（设计 .d-head）：46dp 白色圆返回钮 + 20sp 标题 + 12.5sp 副标题。 */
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
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(3.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(aiCardColor())
                .clickable { navController.debouncedPopBackStack() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = SaltTheme.colors.text,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** 设计主按钮（.btn-primary / .newchat）：橙色胶囊，15.5~16sp 粗体白字。 */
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
            .heightIn(min = 50.dp)
            .shadow(
                if (enabled) 8.dp else 0.dp,
                RoundedCornerShape(99.dp),
                clip = false,
                ambientColor = AiDesign.orange.copy(alpha = 0.35f),
                spotColor = AiDesign.orange.copy(alpha = 0.35f),
            )
            .clip(RoundedCornerShape(99.dp))
            .background(if (enabled) AiDesign.orange else AiDesign.orange.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showPlus) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** 设计次按钮（.btn-ghost）：蜜桃底深橙字胶囊。 */
@Composable
internal fun AiDesignGhostButton(
    text: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(aiPeach())
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (LocalAppPalette.current.isDark) AiDesign.spark else AiDesign.orangeDeep,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 设计白卡（.d-card）：圆角 24、内边距 18、柔和阴影。 */
@Composable
internal fun AiDesignCard(
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp))
            .background(aiCardColor())
            .padding(18.dp),
    ) { content() }
}

/** 设计图标盒（.iconbox）：浅蜜桃底橙图标，默认 44dp/圆角14。 */
@Composable
internal fun AiDesignIconBox(
    icon: ImageVector,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    corner: androidx.compose.ui.unit.Dp = 14.dp,
    iconSize: androidx.compose.ui.unit.Dp = 23.dp,
) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(aiPeach2()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AiDesign.orange,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 已配置状态条（.readybar）：浅蜜桃胶囊 + 绿点 + 已连接通道，点进配置页。 */
@Composable
internal fun AiReadyBar(providerName: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(99.dp))
            .background(aiPeach2())
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AiDesign.green))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.ai_hub_ready, providerName),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (LocalAppPalette.current.isDark) AiDesign.spark else AiDesign.orangeDeep,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = AiDesign.orangeDeep.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/** 未配置 Key 卡（.keycard）：白卡圆角26，钥匙图标盒 + 说明 + 去配置/怎么获取。 */
@Composable
internal fun AiKeySetupCardDesign(onSetup: () -> Unit, onHow: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(26.dp), clip = false)
            .clip(RoundedCornerShape(26.dp))
            .background(aiCardColor())
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            AiDesignIconBox(
                icon = Icons.Outlined.VpnKey,
                size = 50.dp,
                corner = 16.dp,
                iconSize = 25.dp,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_v3_no_key_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = stringResource(R.string.ai_no_key_desc_both),
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
 * AI 对话主卡（.chatcard）：橙色渐变圆角28 置顶，带最近一条对话预览条，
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
            .shadow(
                14.dp,
                RoundedCornerShape(28.dp),
                clip = false,
                ambientColor = AiDesign.orange.copy(alpha = 0.4f),
                spotColor = AiDesign.orange.copy(alpha = 0.4f),
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFE2761F), AiDesign.orange, Color(0xFFC95F10)),
                ),
            )
            .clickable(onClick = onClick),
    ) {
        // 右上/右下装饰圆（设计 ::after / ::before）
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 44.dp, y = (-44).dp)
                .size(150.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.13f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-34).dp, y = 58.dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f)),
        )
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_hub_chat_title),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.ai_hub_chat_sub),
                        fontSize = 13.5.sp,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = AiDesign.orange,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (recentTitle.isNullOrBlank()) {
                        stringResource(R.string.ai_hub_recent_empty)
                    } else {
                        stringResource(R.string.ai_hub_recent, recentTitle)
                    },
                    fontSize = 13.5.sp,
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (recentTime != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = aiRelativeTime(recentTime),
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** 迷你信封（.env 52x38）：白封身 + 蜜桃封口三角 + 橙色邮戳圆。 */
@Composable
internal fun AiMiniEnvelope() {
    Canvas(modifier = Modifier.size(width = 52.dp, height = 38.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = Color.White,
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = Color(0xFFE8B57E),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx()),
        )
        val flap = Path().apply {
            moveTo(2.dp.toPx(), 2.dp.toPx())
            lineTo(w - 2.dp.toPx(), 2.dp.toPx())
            lineTo(w / 2f, 22.dp.toPx())
            close()
        }
        drawPath(flap, color = Color(0xFFFBE3C8))
        drawCircle(
            color = AiDesign.orange,
            radius = 5.5.dp.toPx(),
            center = Offset(w - 10.5.dp.toPx(), h - 10.5.dp.toPx()),
        )
    }
}

/** 写给自己的信卡（.lettercard）：暖纸渐变 + 信封图形，与洞察卡并排。 */
@Composable
internal fun AiLetterEntryCard(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val isDark = LocalAppPalette.current.isDark
    Box(
        modifier = modifier
            .heightIn(min = 172.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                if (isDark) {
                    Brush.linearGradient(listOf(Color(0xFF3A2C1C), Color(0xFF2E2114)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFFFFF7EC), Color(0xFFFDEEDA)))
                },
            )
            .border(
                1.dp,
                if (isDark) Color(0xFF57402A) else AiDesign.letterBorder,
                RoundedCornerShape(26.dp),
            )
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 16.dp, y = 20.dp)
                .size(104.dp)
                .clip(CircleShape)
                .background(AiDesign.orange.copy(alpha = 0.16f)),
        )
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
        ) {
            AiMiniEnvelope()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.ai_year_letter_title),
                fontSize = 18.5.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = stringResource(R.string.ai_year_letter_desc),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = if (isDark) Color(0xFFC4A582) else AiDesign.letterSub,
            )
        }
    }
}

/** AI 洞察卡（.insightcard）：深色卡 + 星光图标 + 每日一条状态。 */
@Composable
internal fun AiInsightEntryCard(
    dailyText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 172.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(AiDesign.dark)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 30.dp, y = (-30).dp)
                .size(100.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFE8842F).copy(alpha = 0.5f), Color.Transparent),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .heightIn(min = 172.dp)
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = AiDesign.spark,
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.ai_random_insight_title),
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF5EDE2),
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = stringResource(R.string.ai_random_insight_desc),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = AiDesign.darkSub,
            )
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = dailyText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = AiDesign.spark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 2x2 梳理卡（.tile）：白卡圆角24，图标盒 + 标题 + 说明 + 底部橙色动态徽章。 */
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
            .heightIn(min = 128.dp)
            .shadow(4.dp, RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp))
            .background(aiCardColor())
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 16.dp, top = 17.dp, bottom = 15.dp),
    ) {
        AiDesignIconBox(icon = icon)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = desc,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = badge,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = AiDesign.orange,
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
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp),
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
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { viewModel.clearAllSessions() }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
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
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 36.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 14.dp, bottom = 20.dp),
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
                    color = Color(0xFFA39A8F),
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                )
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
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) aiPeach2() else aiCardColor())
            .border(
                width = 2.dp,
                color = if (selected) AiDesign.orange else AiDesign.line,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = name,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                selected && LocalAppPalette.current.isDark -> AiDesign.spark
                selected -> AiDesign.orangeDeep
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
 * AI 洞察页（设计 insight 页）：深色大卡（标题 + 正文 + 橙色反问），
 * 先展示每日洞察，「换一条」随机翻旧笔记生成新洞察，可分享/深聊，
 * 引用笔记可点开核对原文。
 */
@Composable
fun AiInsightPage(navController: NavHostController) {
    AiProGate(navController = navController) {
        val viewModel: AiInsightViewModel = hiltViewModel()
        val state by viewModel.uiState.collectAsState()
        val context = LocalContext.current
        // 先给每日洞察加载留一拍；仍为空（关闭/素材不足）才随机生成一条
        val latestState by androidx.compose.runtime.rememberUpdatedState(state)
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(700)
            val current = latestState
            if (current.insight == null && current.randomInsight == null &&
                !current.randomInsightLoading && current.randomInsightError == null
            ) {
                viewModel.generateRandomInsight()
            }
        }
        val random = state.randomInsight
        val daily = state.insight
        // 随机洞察文本解析：💡标题 / 正文 / 🧭反问
        val randomLines = remember(random?.text) {
            random?.text?.lineSequence()?.map { it.trim() }
                ?.filter { it.isNotBlank() }?.toList().orEmpty()
        }
        val bucketLabel = stringResource(
            when (daily?.bucket) {
                0 -> R.string.ai_insight_bucket_morning
                1 -> R.string.ai_insight_bucket_afternoon
                3 -> R.string.ai_insight_bucket_night
                else -> R.string.ai_insight_bucket_evening
            },
        )
        val dailyDate = remember(daily?.oldestTime) {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(daily?.oldestTime ?: 0L)
        }
        val dailyHeadline = daily?.let { insight ->
            insight.headline.ifBlank {
                stringResource(
                    when (insight.type) {
                        AiInsightType.HABIT -> R.string.ai_insight_local_habit
                        AiInsightType.THEME -> R.string.ai_insight_local_theme
                        AiInsightType.REUNION -> R.string.ai_insight_local_reunion
                        AiInsightType.FOLLOW_UP -> R.string.ai_insight_local_follow_up
                    },
                    when (insight.type) {
                        AiInsightType.HABIT -> bucketLabel
                        AiInsightType.THEME -> insight.tag.orEmpty()
                        AiInsightType.REUNION -> dailyDate
                        AiInsightType.FOLLOW_UP -> ""
                    },
                )
            }
        }
        val dailyEvidence = daily?.let { insight ->
            when (insight.type) {
                AiInsightType.HABIT -> stringResource(
                    R.string.ai_insight_evidence_habit,
                    insight.noteCount, insight.itemCount, bucketLabel,
                )
                AiInsightType.THEME -> stringResource(
                    R.string.ai_insight_evidence_theme,
                    insight.noteCount, insight.tag.orEmpty(),
                )
                AiInsightType.REUNION -> stringResource(
                    R.string.ai_insight_evidence_reunion, dailyDate,
                )
                AiInsightType.FOLLOW_UP -> stringResource(
                    R.string.ai_insight_evidence_follow_up,
                    insight.itemCount, insight.noteCount, dailyDate,
                )
            }
        }
        val dailyQuestion = daily?.let { insight ->
            insight.question.ifBlank {
                stringResource(
                    when (insight.type) {
                        AiInsightType.HABIT -> R.string.ai_insight_question_habit
                        AiInsightType.THEME -> R.string.ai_insight_question_theme
                        AiInsightType.REUNION -> R.string.ai_insight_question_reunion
                        AiInsightType.FOLLOW_UP -> R.string.ai_insight_question_follow_up
                    },
                )
            }
        }
        val headline = when {
            random != null -> randomLines.firstOrNull { it.contains("💡") }
                ?.replace("💡", "")?.removePrefix("###")?.trim()
                ?: randomLines.firstOrNull().orEmpty()
            else -> dailyHeadline.orEmpty()
        }
        val body = when {
            random != null -> randomLines
                .filterNot { it.contains("💡") || it.contains("🧭") }
                .joinToString("\n\n")
            else -> dailyEvidence.orEmpty()
        }
        val question = when {
            random != null -> randomLines.firstOrNull { it.contains("🧭") }
                ?.replace("🧭", "")?.removePrefix(">")?.trim().orEmpty()
            else -> dailyQuestion.orEmpty()
        }
        val references = random?.references ?: daily?.references.orEmpty()
        val shareTitle = stringResource(R.string.ai_random_insight_title)
        RYScaffold(
            navController = null,
            customTopBar = {
                AiDesignTopBar(
                    navController = navController,
                    title = stringResource(R.string.ai_random_insight_title),
                    subtitle = stringResource(R.string.ai_insight_page_sub),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 36.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(AiDesign.dark)
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                ) {
                    when {
                        state.randomInsightLoading -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = AiDesign.spark,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.ai_random_insight_loading),
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp,
                                color = AiDesign.darkBody,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        state.randomInsightError != null && random == null && daily == null ->
                            Text(
                                text = state.randomInsightError.orEmpty(),
                                fontSize = 15.sp,
                                lineHeight = 24.sp,
                                color = AiDesign.darkBody,
                            )
                        else -> {
                            Text(
                                text = headline,
                                fontSize = 20.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF5EDE2),
                            )
                            if (body.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = body,
                                    fontSize = 15.sp,
                                    lineHeight = 27.sp,
                                    color = AiDesign.darkBody,
                                )
                            }
                            if (question.isNotBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color(0xFF453A2C)),
                                )
                                Spacer(modifier = Modifier.height(15.dp))
                                Text(
                                    text = question,
                                    fontSize = 14.5.sp,
                                    lineHeight = 24.sp,
                                    color = AiDesign.spark,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                AiDesignPrimaryButton(
                    text = stringResource(
                        if (state.randomInsightError != null) R.string.ai_random_insight_retry
                        else R.string.ai_random_insight_again,
                    ),
                    enabled = !state.randomInsightLoading,
                    onClick = viewModel::generateRandomInsight,
                )
                Spacer(modifier = Modifier.height(10.dp))
                AiDesignGhostButton(
                    text = stringResource(R.string.ai_insight_share),
                    enabled = headline.isNotBlank(),
                ) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                        putExtra(
                            Intent.EXTRA_TEXT,
                            listOf(headline, body, question)
                                .filter { it.isNotBlank() }.joinToString("\n\n") +
                                "\n\n— IdeaMemo",
                        )
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, shareTitle))
                    }
                }
                if (question.isNotBlank() && references.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.ai_insight_deep_chat),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AiDesign.orange,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                navController.navigate(
                                    Screen.AiChat(
                                        initialPrompt = question,
                                        newChat = true,
                                        pinnedNoteIds = references.map { it.noteId },
                                        pinnedOnly = true,
                                    ),
                                )
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
                if (references.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.ai_random_insight_references),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFA39A8F),
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                    )
                    references.forEach { reference ->
                        AiReferenceNoteCard(
                            reference = reference,
                            onClick = {
                                navController.navigate(Screen.MemoPreview(reference.noteId))
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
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
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 36.dp),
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
                                fontSize = 14.5.sp,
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
                                            color = Color(0xFFB3AA9E),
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
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(aiPeach()),
                                        )
                                        Spacer(modifier = Modifier.width(13.dp))
                                        MarkdownText(
                                            markdown = result.text,
                                            style = SaltTheme.textStyles.paragraph.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 25.sp,
                                                color = SaltTheme.colors.subText,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        )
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
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AiStatBox(
                                        value = (stats?.monthNoteCount ?: references.size)
                                            .toString(),
                                        label = stringResource(R.string.ai_feature_stat_notes),
                                        modifier = Modifier.weight(1f),
                                    )
                                    AiStatBox(
                                        value = (stats?.monthActiveDays ?: 0).toString(),
                                        label = stringResource(R.string.ai_feature_stat_days),
                                        modifier = Modifier.weight(1f),
                                    )
                                    AiStatBox(
                                        value = stats?.monthTopTag ?: "—",
                                        label = stringResource(
                                            R.string.ai_feature_stat_top_tag,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                AiDesignCard {
                                    Text(
                                        text = stringResource(R.string.ai_feature_month_card),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SaltTheme.colors.text,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    MarkdownText(
                                        markdown = result.text,
                                        style = SaltTheme.textStyles.paragraph.copy(
                                            fontSize = 14.sp,
                                            lineHeight = 24.sp,
                                            color = SaltTheme.colors.subText,
                                        ),
                                    )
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
                                        style = SaltTheme.textStyles.paragraph.copy(
                                            fontSize = 14.5.sp,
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
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { viewModel.regenerate() }
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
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
                                        .clip(RoundedCornerShape(99.dp))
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
                                        .clip(RoundedCornerShape(99.dp))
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
                                color = Color(0xFFA39A8F),
                                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                            )
                            references.forEach { reference ->
                                AiReferenceNoteCard(
                                    reference = reference,
                                    onClick = {
                                        navController.navigate(
                                            Screen.MemoPreview(reference.noteId),
                                        )
                                    },
                                )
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
            .shadow(3.dp, RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(aiCardColor())
            .padding(horizontal = 8.dp, vertical = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontSize = 22.sp,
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
