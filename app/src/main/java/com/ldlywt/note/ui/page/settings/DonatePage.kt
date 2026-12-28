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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.component.TitleBar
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
 * 支持区三块相互独立：Pro（任意金额开启）/ 篝火计划（固定 ¥29.9 赞助）/ 分享推荐。
 * 主页一屏三入口，各进各的子页，互不捆绑、互不影响。
 * Pro 判定/激活沿用现有 [SharedPreferencesUtils.proActivated] 逻辑，不变。
 */

/** 篝火语义橙（不随主题色走，篝火就是篝火）。 */
private val CampfireOrange: Color
    @Composable get() = if (LocalAppPalette.current.isDark) Color(0xFFF08A3C) else Color(0xFFD96A1B)

private const val KOFI_URL = "https://ko-fi.com/ldlywt"

// ---------------------------------------------------------------- 支持主页

@Composable
fun DonatePage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.pro_donate_title),
        onBack = { navController.debouncedPopBackStack() },
    ) {
        Text(
            text = stringResource(R.string.support_hub_sub),
            color = SaltTheme.colors.subText,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

        HubEntryCard(
            icon = Icons.Outlined.AutoAwesome,
            accent = palette.primary,
            title = stringResource(R.string.pro_page_title),
            sub = stringResource(R.string.hub_pro_sub),
            badge = if (proActivated) stringResource(R.string.pro_activated) else null,
            onClick = { navController.navigate(Screen.ProPage) },
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        HubEntryCard(
            icon = Icons.Outlined.Whatshot,
            accent = CampfireOrange,
            title = stringResource(R.string.campfire_title),
            sub = stringResource(R.string.hub_campfire_sub),
            badge = "¥29.9",
            onClick = { navController.navigate(Screen.CampfirePage) },
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        HubEntryCard(
            icon = Icons.Outlined.Share,
            accent = palette.primary,
            title = stringResource(R.string.share_rec_title),
            sub = stringResource(R.string.hub_share_sub),
            badge = null,
            onClick = { navController.navigate(Screen.ShareRecommendPage) },
        )

        Spacer(modifier = Modifier.height(tokens.spaceL))
        Text(
            text = stringResource(R.string.hub_independent_note),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun HubEntryCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    sub: String,
    badge: String?,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(tokens.iconBox)
                .clip(RoundedCornerShape(tokens.iconBoxCorner))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(tokens.iconGlyph + 2.dp),
            )
        }
        Spacer(modifier = Modifier.width(tokens.rowPaddingH))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = SaltTheme.colors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (badge != null) {
                    Spacer(modifier = Modifier.width(tokens.spaceS))
                    Text(
                        text = badge,
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.12f))
                            .padding(horizontal = tokens.spaceS, vertical = 2.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = sub,
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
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
    ) {
        ProBenefitsCard(
            onAiClick = { navController.navigate(Screen.AiSummary) },
            onShareClick = { toast(context.getString(R.string.pro_share_hint)) },
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))
        Text(
            text = stringResource(R.string.pro_intro),
            color = SaltTheme.colors.text,
            fontSize = 13.sp,
            lineHeight = 20.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

        // 金额输入 + 快捷档
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.pro_amount_label),
                color = SaltTheme.colors.text,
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
        Spacer(modifier = Modifier.height(tokens.spaceS))
        Text(
            text = stringResource(
                if (amountValid) R.string.pro_amount_note else R.string.pro_amount_invalid
            ),
            color = if (amountValid) SaltTheme.colors.subText else Color(0xFFD64545),
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

        PaymentSection(enabled = amountValid)
        Spacer(modifier = Modifier.height(tokens.spaceL))

        // 现有激活逻辑不变：付款后点此开启 Pro。
        PrimaryActionButton(
            text = stringResource(
                if (proActivated) R.string.pro_activated else R.string.pro_activate_button
            ),
            icon = Icons.Outlined.CheckCircleOutline,
            enabled = !proActivated,
            onClick = { scope.launch { SharedPreferencesUtils.updatePlusActivated(true) } },
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(R.string.pro_not_campfire_note),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun AmountField(value: String, valid: Boolean, onChange: (String) -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .widthIn(min = 96.dp)
            .heightIn(min = tokens.touchTargetMin)
            .clip(RoundedCornerShape(tokens.iconBoxCorner))
            .background(SaltTheme.colors.subBackground)
            .border(
                width = 1.dp,
                color = if (valid) palette.primary.copy(alpha = 0.5f) else Color(0xFFD64545),
                shape = RoundedCornerShape(tokens.iconBoxCorner),
            )
            .padding(horizontal = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "¥", color = SaltTheme.colors.subText, fontSize = 15.sp)
        Spacer(modifier = Modifier.width(tokens.spaceXs))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
            ),
            cursorBrush = SolidColor(palette.primary),
            modifier = Modifier.widthIn(min = 48.dp, max = 80.dp),
        )
    }
}

@Composable
private fun AmountChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Text(
        text = text,
        color = if (selected) palette.onStrong else SaltTheme.colors.text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.strong else SaltTheme.colors.subBackground)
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
            .background(SaltTheme.colors.subBackground)
            .padding(vertical = tokens.spaceS),
    ) {
        Text(
            text = stringResource(R.string.pro_benefits_title),
            color = SaltTheme.colors.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = tokens.spaceL, vertical = tokens.spaceS),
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

// ---------------------------------------------------------------- 篝火计划子页

@Composable
fun CampfirePage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val orange = CampfireOrange

    SupportScaffold(
        title = stringResource(R.string.campfire_title),
        onBack = { navController.debouncedPopBackStack() },
    ) {
        // 固定金额横幅
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(orange.copy(alpha = 0.12f))
                .padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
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
                    color = SaltTheme.colors.subText,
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
        Spacer(modifier = Modifier.height(tokens.spaceL))
        Text(
            text = stringResource(R.string.campfire_intro),
            color = SaltTheme.colors.text,
            fontSize = 13.sp,
            lineHeight = 20.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

        // 权益：致谢墙 + 数据迁移协助
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(SaltTheme.colors.subBackground)
                .padding(vertical = tokens.spaceS),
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
        Spacer(modifier = Modifier.height(tokens.spaceL))

        Text(
            text = stringResource(R.string.campfire_pay_note),
            color = SaltTheme.colors.text,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
        PaymentSection(enabled = true)
        Spacer(modifier = Modifier.height(tokens.spaceL))

        // 致谢墙：暂无真实名单，空状态说明，不造假。
        SectionTitle(text = stringResource(R.string.campfire_wall_title))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(SaltTheme.colors.subBackground)
                .padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
        ) {
            Text(
                text = stringResource(R.string.campfire_wall_empty),
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }
        Spacer(modifier = Modifier.height(tokens.spaceM))
        Text(
            text = stringResource(R.string.campfire_status_note),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceS))
        Text(
            text = stringResource(R.string.campfire_not_pro_note),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

// ---------------------------------------------------------------- 分享推荐子页

@Composable
fun ShareRecommendPage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    SupportScaffold(
        title = stringResource(R.string.share_rec_title),
        onBack = { navController.debouncedPopBackStack() },
    ) {
        SectionTitle(text = stringResource(R.string.share_rec_story_title))
        Text(
            text = stringResource(R.string.share_rec_story),
            color = SaltTheme.colors.text,
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

        SectionTitle(text = stringResource(R.string.share_rec_how_title))
        Text(
            text = stringResource(R.string.share_rec_how),
            color = SaltTheme.colors.text,
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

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
        Spacer(modifier = Modifier.height(tokens.spaceM))
        SecondaryActionButton(
            text = stringResource(R.string.share_rec_share_button),
            icon = Icons.Outlined.Share,
            onClick = { shareApp(context) },
        )
        Spacer(modifier = Modifier.height(tokens.spaceL))

        Text(
            text = stringResource(R.string.share_rec_pro_note),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
        Spacer(modifier = Modifier.height(tokens.spaceM))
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
    content: @Composable () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        TitleBar(onBack = onBack, text = title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.pagePaddingH, vertical = tokens.spaceM),
        ) {
            content()
            Spacer(modifier = Modifier.height(tokens.space2Xl))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    val tokens = LocalDensityTokens.current
    Text(
        text = text,
        color = SaltTheme.colors.text,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = tokens.spaceS),
    )
}

/**
 * 支付区（Pro / 篝火共用，金额规则由各自页面决定）：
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
        Spacer(modifier = Modifier.height(tokens.spaceM))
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
        Spacer(modifier = Modifier.height(tokens.spaceS))
        Text(
            text = stringResource(R.string.pay_wechat_qr_hint),
            color = SaltTheme.colors.subText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
    Spacer(modifier = Modifier.height(tokens.spaceM))
    SecondaryActionButton(
        text = stringResource(R.string.donate_pay_button),
        icon = Icons.Filled.Favorite,
        enabled = enabled,
        onClick = { DonateUtils.openALiPay(context) },
    )
    Spacer(modifier = Modifier.height(tokens.spaceM))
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
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = tokens.toolbarHeight)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) palette.strong else SaltTheme.colors.subBackground)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) palette.onStrong else SaltTheme.colors.subText,
            modifier = Modifier.size(tokens.iconGlyph),
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = text,
            color = if (enabled) palette.onStrong else SaltTheme.colors.subText,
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
            .heightIn(min = tokens.toolbarHeight)
            .clip(RoundedCornerShape(50))
            .background(SaltTheme.colors.subBackground)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) SaltTheme.colors.text else SaltTheme.colors.subText,
            modifier = Modifier.size(tokens.iconGlyph),
        )
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Text(
            text = text,
            color = if (enabled) SaltTheme.colors.text else SaltTheme.colors.subText,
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
    val tint = accent ?: LocalAppPalette.current.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(tokens.iconBox)
                .clip(RoundedCornerShape(tokens.iconBoxCorner))
                .background(tint.copy(alpha = 0.12f)),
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
                color = SaltTheme.colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = desc,
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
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
            .padding(horizontal = tokens.spaceL)
            .height(1.dp)
            .background(SaltTheme.colors.subText.copy(alpha = 0.12f)),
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
