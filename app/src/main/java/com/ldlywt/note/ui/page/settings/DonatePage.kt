@file:OptIn(UnstableSaltApi::class)

package com.ldlywt.note.ui.page.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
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
import com.ldlywt.note.utils.shareApp
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

/**
 * 薪火计划三方式共用 Pro：任意金额 / 共创人（固定 ¥29.9）/ 分享推荐，
 * 随便用哪一种都能开启全部 Pro 权益。
 * Pro 判定/激活沿用现有 [SharedPreferencesUtils.proActivated] 逻辑，不变。
 */

/** 篝火语义橙（不随主题色走，篝火就是篝火）。 */
private val CampfireOrange: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFFF08A3C) else Color(0xFFD96A1B)

// 设计稿暖炭黑配色（捐赠区固定深色，不随浅色主题变白）
private val WarmBg = Color(0xFF17110C)
private val WarmCard = Color(0xFF2A1D12)
private val WarmText = Color(0xFFF6EEE3)
private val WarmSub = Color(0xFFCBB79F)
private val WarmGold = Color(0xFFF6A821)
private val WarmOrange = Color(0xFFFF6B2C)
private val WarmTeal = Color(0xFF2EC4B6)

private const val KOFI_URL = "https://ko-fi.com/ldlywt"

// ---------------------------------------------------------------- 支持主页

@Composable
fun DonatePage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val context = LocalContext.current
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.support_hub_title),
        onBack = { navController.debouncedPopBackStack() },
    ) {
        CampfireHero()
        Spacer(modifier = Modifier.height(tokens.spaceL))

        // 首页先告知 Pro 权益：三种方式随便选一种，都能开启全部 Pro。
        ProBenefitsCard(
            onAiClick = { navController.navigate(Screen.AiSummary) },
            onShareClick = { toast(context.getString(R.string.pro_share_hint)) },
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(R.string.hub_pro_benefits_note),
            color = WarmSub,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

        HubEntryCard(
            icon = Icons.Outlined.AutoAwesome,
            accent = WarmGold,
            title = stringResource(R.string.hub_pro_title),
            sub = stringResource(R.string.hub_pro_sub),
            badge = if (proActivated) stringResource(R.string.pro_activated) else stringResource(R.string.hub_pro_badge),
            price = stringResource(R.string.hub_pro_price),
            priceSub = stringResource(R.string.hub_pro_price_sub),
            onClick = { navController.navigate(Screen.ProPage) },
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        HubEntryCard(
            icon = Icons.Outlined.Whatshot,
            accent = WarmOrange,
            title = stringResource(R.string.campfire_title),
            sub = stringResource(R.string.hub_campfire_sub),
            badge = stringResource(R.string.hub_campfire_badge),
            price = "¥29.9",
            priceSub = stringResource(R.string.hub_campfire_price_sub),
            onClick = { navController.navigate(Screen.CampfirePage) },
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        HubEntryCard(
            icon = Icons.Outlined.Campaign,
            accent = WarmTeal,
            title = stringResource(R.string.share_rec_title),
            sub = stringResource(R.string.hub_share_sub),
            badge = stringResource(R.string.hub_share_badge),
            price = "¥0",
            priceSub = stringResource(R.string.hub_share_price_sub),
            onClick = { navController.navigate(Screen.ShareRecommendPage) },
        )

        Spacer(modifier = Modifier.height(tokens.spaceL))
        Text(
            text = stringResource(R.string.hub_independent_note),
            color = WarmText,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(R.string.hub_footer),
            color = WarmSub,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 火焰 Hero：暖炭黑渐变 + 火焰光晕/火星 +「众人拾柴火焰高」。 */
@Composable
private fun CampfireHero() {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2E1B0E), Color(0xFF1E130B), Color(0xFF17110C))
                )
            )
            .border(1.dp, WarmOrange.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
            .padding(horizontal = tokens.spaceL, vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.radialGradient(
                                listOf(WarmOrange.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )
                Icon(
                    imageVector = Icons.Outlined.Whatshot,
                    contentDescription = null,
                    tint = WarmOrange,
                    modifier = Modifier.size(64.dp),
                )
                // 火星
                listOf(-38 to -26, 34 to -34, 46 to 6, -48 to 10, 18 to -44).forEach { (x, y) ->
                    Box(
                        modifier = Modifier
                            .padding(start = (x + 48).dp, top = (y + 48).dp)
                            .align(Alignment.TopStart)
                            .size(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(WarmGold.copy(alpha = 0.85f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceM))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.support_hero_title_prefix),
                    color = WarmText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.support_hero_title_accent),
                    color = WarmOrange,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(tokens.spaceS))
            Text(
                text = stringResource(R.string.support_hero_sub),
                color = WarmSub,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HubEntryCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    sub: String,
    badge: String?,
    price: String,
    priceSub: String,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.72f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF241407),
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.width(tokens.rowPaddingH))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = WarmText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                if (badge != null) {
                    Spacer(modifier = Modifier.width(tokens.spaceS))
                    Text(
                        text = badge,
                        color = Color(0xFF241407),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .padding(horizontal = tokens.spaceS, vertical = 2.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = sub,
                color = WarmSub,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = price,
                color = accent,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = priceSub,
                color = WarmSub,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = WarmSub,
            modifier = Modifier.size(tokens.iconGlyph),
        )
    }
}

// ---------------------------------------------------------------- Pro 子页

@Composable
fun ProPage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    // 任意金额：默认 ¥6，可改，低于 6 也可以，下限 ¥0.01。
    var amountText by remember { mutableStateOf("6") }
    val amount = amountText.toDoubleOrNull()
    val amountValid = amount != null && amount >= 0.01

    SupportScaffold(
        title = stringResource(R.string.pro_page_title),
        onBack = { navController.debouncedPopBackStack() },
        roomy = true,
    ) {
        ProBenefitsCard(
            onAiClick = { navController.navigate(Screen.AiSummary) },
            onShareClick = { toast(context.getString(R.string.pro_share_hint)) },
        )
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.pro_intro),
            color = WarmText,
            fontSize = 14.sp,
            lineHeight = 25.sp,
        )
        Spacer(modifier = Modifier.height(28.dp))

        // 金额输入 + 快捷档
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.pro_amount_label),
                color = WarmText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.width(tokens.spaceM))
            AmountField(
                value = amountText,
                valid = amountValid,
                onChange = { input ->
                    // 只收数字与一个小数点，最多两位小数。
                    val cleaned = input.filter { it.isDigit() || it == '.' }
                    val parts = cleaned.split('.')
                    amountText = when {
                        parts.size > 2 -> amountText
                        parts.size == 2 -> parts[0].take(6) + "." + parts[1].take(2)
                        else -> cleaned.take(6)
                    }
                },
            )
            Spacer(modifier = Modifier.width(tokens.spaceM))
            listOf("1", "6", "18").forEach { preset ->
                AmountChip(
                    text = "¥$preset",
                    selected = amountText == preset,
                    onClick = { amountText = preset },
                )
                Spacer(modifier = Modifier.width(tokens.spaceS))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (amountValid) R.string.pro_amount_note else R.string.pro_amount_invalid
            ),
            color = if (amountValid) WarmSub else Color(0xFFD64545),
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )
        Spacer(modifier = Modifier.height(28.dp))

        PaymentSection(enabled = amountValid)
        Spacer(modifier = Modifier.height(28.dp))

        // 现有激活逻辑不变：付款后点此开启 Pro。
        PrimaryActionButton(
            text = stringResource(
                if (proActivated) R.string.pro_activated else R.string.pro_activate_button
            ),
            icon = Icons.Outlined.CheckCircleOutline,
            enabled = !proActivated,
            onClick = { scope.launch { SharedPreferencesUtils.updatePlusActivated(true) } },
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.pro_not_campfire_note),
            color = WarmSub,
            fontSize = 13.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AmountField(value: String, valid: Boolean, onChange: (String) -> Unit) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .widthIn(min = 96.dp)
            .heightIn(min = tokens.touchTargetMin)
            .clip(RoundedCornerShape(tokens.iconBoxCorner))
            .background(WarmCard)
            .border(
                width = 1.dp,
                color = if (valid) WarmGold.copy(alpha = 0.7f) else Color(0xFFD64545),
                shape = RoundedCornerShape(tokens.iconBoxCorner),
            )
            .padding(horizontal = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "¥", color = WarmSub, fontSize = 15.sp)
        Spacer(modifier = Modifier.width(tokens.spaceXs))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmText,
            ),
            cursorBrush = SolidColor(WarmGold),
            modifier = Modifier.widthIn(min = 48.dp, max = 80.dp),
        )
    }
}

@Composable
private fun AmountChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    Text(
        text = text,
        color = if (selected) Color(0xFF241407) else WarmText,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) WarmGold else WarmCard)
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS),
    )
}

/** Pro 权益清单卡片：AI 智能总结 / 向笔记提问 / 高级分享长图（纸张免费）。 */
@Composable
private fun ProBenefitsCard(onAiClick: () -> Unit, onShareClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(WarmCard)
            .padding(vertical = 10.dp),
    ) {
        Text(
            text = stringResource(R.string.pro_benefits_title),
            color = WarmText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        )
        BenefitRow(
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(R.string.pro_benefit_ai_title),
            desc = stringResource(R.string.pro_benefit_ai_desc),
            onClick = onAiClick,
        )
        BenefitDivider()
        BenefitRow(
            icon = Icons.Outlined.Lightbulb,
            title = stringResource(R.string.pro_benefit_qa_title),
            desc = stringResource(R.string.pro_benefit_qa_desc),
            onClick = onAiClick,
        )
        BenefitDivider()
        BenefitRow(
            icon = Icons.Outlined.Image,
            title = stringResource(R.string.pro_benefit_share_title),
            desc = stringResource(R.string.pro_benefit_share_desc),
            onClick = onShareClick,
        )
    }
}

// ---------------------------------------------------------------- 薪火计划·共创人子页

@Composable
fun CampfirePage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val orange = CampfireOrange
    val scope = rememberCoroutineScope()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.campfire_title),
        onBack = { navController.debouncedPopBackStack() },
        roomy = true,
    ) {
        // 固定金额横幅
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(orange.copy(alpha = 0.16f))
                .border(1.dp, orange.copy(alpha = 0.45f), RoundedCornerShape(tokens.groupCardCorner))
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Whatshot,
                contentDescription = null,
                tint = orange,
                modifier = Modifier.size(tokens.iconBoxSmall),
            )
            Spacer(modifier = Modifier.width(tokens.rowPaddingH))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.campfire_price_label),
                    color = WarmSub,
                    fontSize = 12.sp,
                )
                Text(
                    text = "¥29.9",
                    color = orange,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.campfire_intro),
            color = WarmText,
            fontSize = 14.sp,
            lineHeight = 25.sp,
        )
        Spacer(modifier = Modifier.height(28.dp))

        // 权益：致谢墙 + 数据迁移协助
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(WarmCard)
                .padding(vertical = 10.dp),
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
        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = stringResource(R.string.campfire_pay_note),
            color = WarmText,
            fontSize = 14.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(18.dp))
        PaymentSection(enabled = true)
        Spacer(modifier = Modifier.height(28.dp))

        // 共创人同样开启全部 Pro：与任意金额、分享共用现有激活逻辑。
        PrimaryActionButton(
            text = stringResource(
                if (proActivated) R.string.pro_activated else R.string.pro_activate_button
            ),
            icon = Icons.Outlined.CheckCircleOutline,
            enabled = !proActivated,
            onClick = { scope.launch { SharedPreferencesUtils.updatePlusActivated(true) } },
        )
        Spacer(modifier = Modifier.height(36.dp))

        // 致谢墙：暂无真实名单，空状态说明，不造假。
        SectionTitle(text = stringResource(R.string.campfire_wall_title))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(WarmCard)
                .padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
            Text(
                text = stringResource(R.string.campfire_wall_empty),
                color = WarmSub,
                fontSize = 13.sp,
                lineHeight = 22.sp,
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.campfire_status_note),
            color = WarmSub,
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.campfire_not_pro_note),
            color = WarmSub,
            fontSize = 13.sp,
            lineHeight = 21.sp,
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
        roomy = true,
    ) {
        // 参考 photoo 分享页：缘起居中、大字号、高行高、段间大留白，不挤成一团。
        Spacer(modifier = Modifier.height(20.dp))
        SectionTitle(text = stringResource(R.string.share_rec_story_title), centered = true)
        Text(
            text = stringResource(R.string.share_rec_story),
            color = WarmText,
            fontSize = 16.sp,
            lineHeight = 31.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(44.dp))

        SectionTitle(text = stringResource(R.string.share_rec_how_title), centered = true)
        Text(
            text = stringResource(R.string.share_rec_how),
            color = WarmText,
            fontSize = 16.sp,
            lineHeight = 31.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(44.dp))

        SecondaryActionButton(
            text = stringResource(R.string.share_rec_copy_button),
            icon = Icons.Outlined.ContentCopy,
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(
                    ClipData.newPlainText(null, context.getString(R.string.share_rec_copy_text))
                )
                toast(context.getString(R.string.share_rec_copied))
            },
        )
        Spacer(modifier = Modifier.height(16.dp))
        SecondaryActionButton(
            text = stringResource(R.string.share_rec_share_button),
            icon = Icons.Outlined.Share,
            onClick = { shareApp(context) },
        )
        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = stringResource(R.string.share_rec_pro_note),
            color = WarmSub,
            fontSize = 13.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(20.dp))
        // 分享开启 Pro：与付费开启共用现有激活逻辑。
        PrimaryActionButton(
            text = stringResource(
                if (proActivated) R.string.pro_activated else R.string.share_rec_activate_button
            ),
            icon = Icons.Outlined.CheckCircleOutline,
            enabled = !proActivated,
            onClick = { scope.launch { SharedPreferencesUtils.updatePlusActivated(true) } },
        )
    }
}

// ---------------------------------------------------------------- 共用组件

@Composable
private fun SupportScaffold(
    title: String,
    onBack: () -> Unit,
    // 阅读型子页（Pro/篝火/分享）用大留白排版，不随全 App 密度收缩；
    // 参考 photoo 分享页：宽边距、居中标题区、段间大间隔。
    roomy: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (roomy) 20.dp else tokens.spaceM,
                    vertical = if (roomy) 14.dp else tokens.spaceM,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(maxOf(tokens.touchTargetMin, 44.dp))
                    .clip(RoundedCornerShape(50))
                    .background(WarmCard)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = WarmText,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(tokens.spaceM))
            Text(
                text = title,
                color = WarmText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (roomy) 28.dp else tokens.pagePaddingH,
                    vertical = if (roomy) 10.dp else tokens.spaceM,
                ),
        ) {
            content()
            Spacer(modifier = Modifier.height(if (roomy) 56.dp else tokens.space2Xl))
        }
    }
}

@Composable
private fun SectionTitle(text: String, centered: Boolean = false) {
    Text(
        text = text,
        color = WarmText,
        fontSize = if (centered) 17.sp else 16.sp,
        fontWeight = FontWeight.Bold,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (centered) 22.dp else 14.dp),
    )
}

/**
 * 支付区（Pro / 共创人共用，金额规则由各自页面决定）：
 * 微信收款二维码图 + 支付宝现有跳转（链接不改）+ Ko-fi 海外。
 */
@Composable
private fun PaymentSection(enabled: Boolean) {
    val tokens = LocalDensityTokens.current
    val context = LocalContext.current
    var showQr by remember { mutableStateOf(false) }

    SecondaryActionButton(
        text = stringResource(R.string.pay_wechat),
        icon = Icons.Outlined.Image,
        enabled = enabled,
        onClick = { showQr = !showQr },
    )
    if (showQr) {
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(Color.White)
                .padding(tokens.spaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.wechat_pay_qr),
                contentDescription = stringResource(R.string.pay_wechat),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth()
                    .aspectRatio(1304f / 1777f),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.pay_wechat_qr_hint),
            color = WarmSub,
            fontSize = 13.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    SecondaryActionButton(
        text = stringResource(R.string.donate_pay_button),
        icon = Icons.Filled.Favorite,
        enabled = enabled,
        onClick = { DonateUtils.openALiPay(context) },
    )
    Spacer(modifier = Modifier.height(16.dp))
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
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) Brush.horizontalGradient(listOf(WarmGold, WarmOrange)) else SolidColor(WarmCard))
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) Color(0xFF241407) else WarmSub,
            modifier = Modifier.size(tokens.iconGlyph),
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = text,
            color = if (enabled) Color(0xFF241407) else WarmSub,
            fontSize = 15.sp,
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
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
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
            modifier = Modifier.size(tokens.iconGlyph),
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = text,
            color = if (enabled) WarmText else WarmSub,
            fontSize = 15.sp,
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
    val tokens = LocalDensityTokens.current
    val tint = accent ?: WarmGold
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(tokens.iconBox)
                .clip(RoundedCornerShape(tokens.iconBoxCorner))
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(tokens.iconGlyph + 2.dp),
            )
        }
        Spacer(modifier = Modifier.width(tokens.rowPaddingH))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = WarmText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = desc,
                color = WarmSub,
                fontSize = 13.sp,
                lineHeight = 21.sp,
            )
        }
    }
}

@Composable
private fun BenefitDivider() {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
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
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(tokens.spaceL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LocalAppPalette.current.primary,
            modifier = Modifier.size(tokens.iconBoxSmall - 6.dp),
        )
        Spacer(modifier = Modifier.width(tokens.rowPaddingH))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SaltTheme.colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = sub,
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}
