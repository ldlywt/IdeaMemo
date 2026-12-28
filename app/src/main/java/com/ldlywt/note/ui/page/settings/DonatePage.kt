@file:OptIn(UnstableSaltApi::class)

package com.ldlywt.note.ui.page.settings

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.utils.DonateUtils
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.openUrl
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

/**
 * 薪火计划三方式共用 Pro：任意金额 / 共创人（固定 ¥29.9）/ 分享推荐，
 * 随便用哪一种都能开启全部 Pro 权益。
 * Pro 判定/激活沿用现有 [SharedPreferencesUtils.proActivated] 逻辑，不变。
 */

/**
 * 薪火整页双格调：未开启 = 中性灰（柴火未点燃），开启后 = 薪火红（整页转暖红）。
 * 首页与三个子页共用同一套 [KindlingColors]，由 [SupportScaffold] 按激活状态注入，
 * 页面内所有背景/卡片/文字/图标/按钮都跟随，不再有写死的暖色。
 */
private data class KindlingColors(
    val bg: Color,
    val card: Color,
    val text: Color,
    val sub: Color,
    val gold: Color,
    val orange: Color,
    val coral: Color,
    val red: Color,
    val gray: Color,
    val onAccent: Color,
    val heroGradient: List<Color>,
)

/** 未开启：整页灰色格调。 */
private val KindlingGrayColors = KindlingColors(
    bg = Color(0xFF141414),
    card = Color(0xFF232323),
    text = Color(0xFFE8E8E8),
    sub = Color(0xFFA6A6A6),
    gold = Color(0xFF9A9A9A),
    orange = Color(0xFF808080),
    coral = Color(0xFF8F8F8F),
    red = Color(0xFF7A7A7A),
    gray = Color(0xFF8A8A8A),
    onAccent = Color(0xFF1A1A1A),
    heroGradient = listOf(Color(0xFF262626), Color(0xFF1C1C1C), Color(0xFF141414)),
)

/** 已开启：整页薪火红色格调。 */
private val KindlingRedColors = KindlingColors(
    bg = Color(0xFF1C0A07),
    card = Color(0xFF33150E),
    text = Color(0xFFFFEDE6),
    sub = Color(0xFFE3BBA8),
    gold = Color(0xFFF6A821),
    orange = Color(0xFFFF6B2C),
    coral = Color(0xFFFF8A5C),
    red = Color(0xFFFF3B30),
    gray = Color(0xFFB0897A),
    onAccent = Color.White,
    heroGradient = listOf(Color(0xFF4A1208), Color(0xFF2E0D06), Color(0xFF1C0A07)),
)

private val LocalKindling = staticCompositionLocalOf { KindlingGrayColors }

// 页面内沿用 Warm* 命名，实际取当前格调（灰 / 红）的颜色。
private val WarmBg: Color @Composable get() = LocalKindling.current.bg
private val WarmCard: Color @Composable get() = LocalKindling.current.card
private val WarmText: Color @Composable get() = LocalKindling.current.text
private val WarmSub: Color @Composable get() = LocalKindling.current.sub
private val WarmGold: Color @Composable get() = LocalKindling.current.gold
private val WarmOrange: Color @Composable get() = LocalKindling.current.orange
private val WarmCoral: Color @Composable get() = LocalKindling.current.coral
private val WarmRed: Color @Composable get() = LocalKindling.current.red
private val WarmGray: Color @Composable get() = LocalKindling.current.gray
private val WarmOnAccent: Color @Composable get() = LocalKindling.current.onAccent

private const val KOFI_URL = "https://ko-fi.com/ldlywt"

// ---------------------------------------------------------------- 支持主页

@Composable
fun DonatePage(navController: NavHostController) {
    val context = LocalContext.current
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.support_hub_title),
        onBack = { navController.debouncedPopBackStack() },
        activated = proActivated,
    ) {
        CampfireHero(activated = proActivated)
        Spacer(modifier = Modifier.height(10.dp))

        // 首页先告知 Pro 权益：三种方式随便选一种，都能开启全部 Pro。
        ProBenefitsCard(
            activated = proActivated,
            onAiClick = {
                // AI 在薪火计划内：未开启时留在薪火页提示开启，已开启才进 AI 页
                if (proActivated) {
                    navController.navigate(Screen.AiSummary)
                } else {
                    toast(context.getString(R.string.pro_ai_hint))
                }
            },
            onShareClick = { toast(context.getString(R.string.pro_share_hint)) },
            onSyncClick = {
                if (proActivated) {
                    navController.navigate(Screen.SyncSettings) { launchSingleTop = true }
                } else {
                    toast(context.getString(R.string.pro_sync_hint))
                }
            },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.hub_pro_benefits_note),
            color = WarmSub,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))

        HubEntryCard(
            icon = Icons.Outlined.AutoAwesome,
            accent = WarmGold,
            title = stringResource(R.string.hub_pro_title),
            sub = stringResource(R.string.hub_pro_sub),
            onClick = { navController.navigate(Screen.ProPage) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        HubEntryCard(
            icon = Icons.Outlined.Whatshot,
            accent = WarmRed,
            title = stringResource(R.string.campfire_title),
            sub = stringResource(R.string.hub_campfire_sub),
            onClick = { navController.navigate(Screen.CampfirePage) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        HubEntryCard(
            icon = Icons.Outlined.Campaign,
            accent = WarmCoral,
            title = stringResource(R.string.share_rec_title),
            sub = stringResource(R.string.hub_share_sub),
            onClick = { navController.navigate(Screen.ShareRecommendPage) },
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.hub_independent_note),
            color = WarmText,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.hub_footer),
            color = WarmSub,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 火焰 Hero：暖炭黑渐变 + 火焰光晕/火星 +「众人拾柴火焰高」。 */
@Composable
private fun CampfireHero(activated: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(LocalKindling.current.heroGradient))
            .border(1.dp, (if (activated) WarmRed else WarmGray).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.radialGradient(
                                listOf((if (activated) WarmRed else WarmGray).copy(alpha = if (activated) 0.50f else 0.16f), Color.Transparent)
                            )
                        )
                )
                Icon(
                    imageVector = Icons.Outlined.Whatshot,
                    contentDescription = null,
                    tint = if (activated) WarmRed else WarmGray,
                    modifier = Modifier.size(44.dp),
                )
                // 火星
                listOf(-38 to -26, 34 to -34, 46 to 6, -48 to 10, 18 to -44).forEach { (x, y) ->
                    Box(
                        modifier = Modifier
                            .padding(start = (x * 2 / 3 + 32).dp, top = (y * 2 / 3 + 32).dp)
                            .align(Alignment.TopStart)
                            .size(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background((if (activated) WarmGold else WarmGray).copy(alpha = if (activated) 0.90f else 0.35f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.support_hero_title_prefix),
                    color = WarmText,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.support_hero_title_accent),
                    color = if (activated) WarmRed else WarmGray,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (activated) R.string.kindling_status_on_sub else R.string.support_hero_sub
                ),
                color = WarmSub,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background((if (activated) WarmRed else WarmGray).copy(alpha = 0.16f))
                    .border(1.dp, (if (activated) WarmRed else WarmGray).copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Whatshot,
                    contentDescription = null,
                    tint = if (activated) WarmRed else WarmGray,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(
                        if (activated) R.string.kindling_status_on else R.string.kindling_status_off
                    ),
                    color = if (activated) WarmRed else WarmGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HubEntryCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    sub: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.72f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = WarmOnAccent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = WarmText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sub,
                color = WarmSub,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = WarmSub,
            modifier = Modifier.size(18.dp),
        )
    }
}

// ---------------------------------------------------------------- Pro 子页

@Composable
fun ProPage(navController: NavHostController) {
    val scope = rememberCoroutineScope()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.pro_page_title),
        onBack = { navController.debouncedPopBackStack() },
        activated = proActivated,
        roomy = true,
    ) {
        PaymentSection(enabled = true)
        Spacer(modifier = Modifier.height(10.dp))

        // 现有激活逻辑不变：付款后点此开启 Pro。
        PrimaryActionButton(
            text = stringResource(
                if (proActivated) R.string.pro_activated else R.string.pro_activate_button
            ),
            icon = Icons.Outlined.CheckCircleOutline,
            enabled = true,
            onClick = {
                scope.launch {
                    if (!proActivated) SharedPreferencesUtils.updatePlusActivated(true)
                    navController.debouncedPopBackStack()
                }
            },
        )
    }
}

/** 薪火权益清单卡片：AI 智能总结 / 向笔记提问 / 高级分享长图（纸张免费）/ 桌面端数据同步。 */
@Composable
private fun ProBenefitsCard(
    activated: Boolean = true,
    onAiClick: () -> Unit,
    onShareClick: () -> Unit,
    onSyncClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(WarmCard)
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = stringResource(R.string.pro_benefits_title),
            color = WarmText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
        BenefitRow(
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(R.string.pro_benefit_ai_title),
            desc = stringResource(R.string.pro_benefit_ai_desc),
            accent = WarmRed,
            onClick = onAiClick,
        )
        BenefitDivider()
        BenefitRow(
            icon = Icons.Outlined.Lightbulb,
            title = stringResource(R.string.pro_benefit_qa_title),
            desc = stringResource(R.string.pro_benefit_qa_desc),
            accent = WarmRed,
            onClick = onAiClick,
        )
        BenefitDivider()
        BenefitRow(
            icon = Icons.Outlined.Image,
            title = stringResource(R.string.pro_benefit_share_title),
            desc = stringResource(R.string.pro_benefit_share_desc),
            accent = WarmRed,
            onClick = onShareClick,
        )
        BenefitDivider()
        BenefitRow(
            icon = Icons.Outlined.Sync,
            title = stringResource(R.string.pro_benefit_sync_title),
            desc = stringResource(R.string.pro_benefit_sync_desc),
            accent = WarmRed,
            onClick = onSyncClick,
        )
    }
}

// ---------------------------------------------------------------- 薪火计划·共创人子页

@Composable
fun CampfirePage(navController: NavHostController) {
    val orange = WarmOrange
    val scope = rememberCoroutineScope()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.campfire_title),
        onBack = { navController.debouncedPopBackStack() },
        activated = proActivated,
        roomy = true,
    ) {
        // 固定金额横幅
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(orange.copy(alpha = 0.16f))
                .border(1.dp, orange.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Whatshot,
                contentDescription = null,
                tint = orange,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.campfire_price_label),
                    color = WarmSub,
                    fontSize = 12.sp,
                )
                Text(
                    text = "¥29.9",
                    color = orange,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.campfire_intro),
            color = WarmText,
            fontSize = 13.sp,
            lineHeight = 20.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))

        // 权益：致谢墙 + 数据迁移协助
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(WarmCard)
                .padding(vertical = 6.dp),
        ) {
            BenefitRow(
                icon = Icons.Filled.Favorite,
                title = stringResource(R.string.campfire_benefit_wall_title),
                desc = stringResource(R.string.campfire_benefit_wall_desc),
                accent = orange,
                onClick = {},
            )
            BenefitDivider()
            BenefitRow(
                icon = Icons.Outlined.SwapHoriz,
                title = stringResource(R.string.campfire_benefit_migrate_title),
                desc = stringResource(R.string.campfire_benefit_migrate_desc),
                accent = orange,
                onClick = {},
            )
        }
        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.campfire_pay_note),
            color = WarmText,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        PaymentSection(enabled = true)
        Spacer(modifier = Modifier.height(10.dp))

        // 共创人同样开启全部 Pro：与任意金额、分享共用现有激活逻辑。
        PrimaryActionButton(
            text = stringResource(
                if (proActivated) R.string.pro_activated else R.string.pro_activate_button
            ),
            icon = Icons.Outlined.CheckCircleOutline,
            enabled = true,
            onClick = {
                scope.launch {
                    if (!proActivated) SharedPreferencesUtils.updatePlusActivated(true)
                    navController.debouncedPopBackStack()
                }
            },
        )
        Spacer(modifier = Modifier.height(8.dp))

        // 致谢墙：暂无真实名单，空状态说明，不造假。
        SectionTitle(text = stringResource(R.string.campfire_wall_title))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(WarmCard)
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.campfire_wall_empty),
                color = WarmSub,
                fontSize = 12.sp,
                lineHeight = 19.sp,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.campfire_status_note),
            color = WarmSub,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.campfire_not_pro_note),
            color = WarmSub,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

// ---------------------------------------------------------------- 分享推荐子页

@Composable
fun ShareRecommendPage(navController: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.share_rec_title),
        onBack = { navController.debouncedPopBackStack() },
        activated = proActivated,
        roomy = true,
    ) {
        // 参考 photoo 分享页：缘起居中排版，字号行高紧凑不挤。
        Spacer(modifier = Modifier.height(8.dp))
        SectionTitle(text = stringResource(R.string.share_rec_story_title), centered = true)
        Text(
            text = stringResource(R.string.share_rec_story),
            color = WarmText,
            fontSize = 15.sp,
            lineHeight = 25.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(24.dp))

        SectionTitle(text = stringResource(R.string.share_rec_how_title), centered = true)
        Text(
            text = stringResource(R.string.share_rec_how),
            color = WarmText,
            fontSize = 15.sp,
            lineHeight = 25.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(24.dp))

        // 只有一个分享按钮：调用系统分享，文案 + 下载地址一起发出去。
        SecondaryActionButton(
            text = stringResource(R.string.share_rec_share_button),
            icon = Icons.Outlined.Share,
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_rec_share_text))
                }
                context.startActivity(
                    Intent.createChooser(intent, context.getString(R.string.share_rec_share_button))
                )
            },
        )
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.share_rec_pro_note),
            color = WarmSub,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        // 分享开启 Pro：与付费开启共用现有激活逻辑。
        PrimaryActionButton(
            text = stringResource(
                if (proActivated) R.string.pro_activated else R.string.share_rec_activate_button
            ),
            icon = Icons.Outlined.CheckCircleOutline,
            enabled = true,
            onClick = {
                scope.launch {
                    if (!proActivated) SharedPreferencesUtils.updatePlusActivated(true)
                    navController.debouncedPopBackStack()
                }
            },
        )
    }
}

// ---------------------------------------------------------------- 共用组件

@Composable
private fun SupportScaffold(
    title: String,
    onBack: () -> Unit,
    // 整页格调开关：false 灰色 / true 薪火红，首页与三子页一致。
    activated: Boolean = false,
    // 阅读型子页（Pro/篝火/分享）居中阅读排版，但整体紧凑：一屏多显示。
    roomy: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    CompositionLocalProvider(
        LocalKindling provides if (activated) KindlingRedColors else KindlingGrayColors
    ) {
    // 顶栏（状态栏+标题栏）置顶固定，不跟随内容滑动；仅下方内容区滚动。
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WarmBg)
                .statusBarsPadding()
                .padding(
                    horizontal = if (roomy) 16.dp else tokens.spaceM,
                    vertical = if (roomy) 10.dp else 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WarmCard)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = WarmText,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                color = WarmText,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (roomy) 18.dp else tokens.pagePaddingH,
                    vertical = if (roomy) 8.dp else 8.dp,
                ),
        ) {
            content()
            Spacer(modifier = Modifier.height(if (roomy) 28.dp else 16.dp))
        }
    }
    }
}

@Composable
private fun SectionTitle(text: String, centered: Boolean = false) {
    Text(
        text = text,
        color = WarmText,
        fontSize = if (centered) 15.sp else 14.sp,
        fontWeight = FontWeight.Bold,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (centered) 12.dp else 8.dp),
    )
}

/**
 * 支付区（Pro / 共创人共用，金额规则由各自页面决定）：
 * 微信收款二维码图 + 支付宝现有跳转（链接不改）+ Ko-fi 海外。
 */
@Composable
private fun PaymentSection(enabled: Boolean) {
    val context = LocalContext.current
    var showQr by remember { mutableStateOf(false) }

    SecondaryActionButton(
        text = stringResource(R.string.pay_wechat),
        icon = Icons.Outlined.Image,
        enabled = enabled,
        onClick = { showQr = !showQr },
    )
    if (showQr) {
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.wechat_pay_qr),
                contentDescription = stringResource(R.string.pay_wechat),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .fillMaxWidth()
                    .aspectRatio(1304f / 1777f),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.pay_wechat_qr_hint),
            color = WarmSub,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(modifier = Modifier.height(10.dp))
    SecondaryActionButton(
        text = stringResource(R.string.donate_pay_button),
        icon = Icons.Filled.Favorite,
        enabled = enabled,
        onClick = { DonateUtils.openALiPay(context) },
    )
    Spacer(modifier = Modifier.height(10.dp))
    SecondaryActionButton(
        text = stringResource(R.string.pay_kofi),
        icon = Icons.Filled.Favorite,
        enabled = enabled,
        onClick = { context.openUrl(KOFI_URL) },
    )
}

@Composable
private fun PrimaryActionButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) Brush.horizontalGradient(listOf(WarmRed, WarmOrange)) else SolidColor(WarmCard))
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) Color.White else WarmSub,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = if (enabled) Color.White else WarmSub,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SecondaryActionButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(WarmCard)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) WarmText else WarmSub,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = if (enabled) WarmText else WarmSub,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun BenefitRow(
    icon: ImageVector,
    title: String,
    desc: String,
    accent: Color? = null,
    onClick: () -> Unit,
) {
    val tint = accent ?: WarmGold
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = WarmText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                color = WarmSub,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun BenefitDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(WarmSub.copy(alpha = 0.12f)),
    )
}

/** Plus 功能 AI 卡片：侧边栏与 Pro 页共用（保留原有导出）。 */
@Composable
fun ProAiFeatureCard(onClick: () -> Unit) {
    FeatureCard(
        icon = Icons.Outlined.AutoAwesome,
        title = stringResource(R.string.pro_ai_card_title),
        sub = stringResource(R.string.pro_ai_card_sub),
        onClick = onClick,
    )
}

/** Plus 权益：高级分享长图卡片。与 AI 卡片同款样式（保留原有导出）。 */
@Composable
fun ProShareFeatureCard(onClick: () -> Unit) {
    FeatureCard(
        icon = Icons.Outlined.Image,
        title = stringResource(R.string.pro_share_card_title),
        sub = stringResource(R.string.pro_share_card_sub),
        onClick = onClick,
    )
}

@Composable
private fun FeatureCard(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LocalAppPalette.current.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SaltTheme.colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sub,
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}
