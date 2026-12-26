@file:OptIn(UnstableSaltApi::class)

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.DonateUtils
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.openUrl
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.shared.resources.*
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

/** 参考图里的深藏青色圆角大按钮。 */
private val DonateButtonColor = Color(0xFF1B1A5E)

/** 原「为爱发电」页，现定位为 IdeaMemo Pro：保留赞助入口，底部介绍 AI 功能。 */
@Composable
fun DonatePage(navController: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val proActivated by SharedPreferencesUtils.proActivated.collectAsState(false)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        TitleBar(
            onBack = { navController.debouncedPopBackStack() },
            text = R.string.pro_donate_title.str
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
        ) {
            // 标题：❤️ + 捐赠支持
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(Res.string.pro_donate_title),
                    color = SaltTheme.colors.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 说明文字：多段、行距宽松，左对齐
            listOf(
                Res.string.donate_para_1,
                Res.string.donate_para_2,
                Res.string.donate_para_3,
                Res.string.donate_para_4,
            ).forEach { res ->
                Text(
                    text = stringResource(res),
                    color = SaltTheme.colors.text,
                    fontSize = 17.sp,
                    lineHeight = 27.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 按钮一：支付宝付款
            DonateActionButton(
                text = stringResource(Res.string.donate_pay_button),
                onClick = { DonateUtils.openALiPay(context) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 按钮二：KO-FI
            DonateActionButton(
                text = "KO-FI",
                onClick = { context.openUrl("https://ko-fi.com/ldlywt") }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 按钮三：我已付款，激活 Plus
            DonateActionButton(
                text = stringResource(if (proActivated) Res.string.pro_activated else Res.string.pro_activate_button),
                onClick = {
                    scope.launch {
                        SharedPreferencesUtils.updatePlusActivated(true)
                    }
                },
                enabled = !proActivated,
                buttonColor = if (proActivated) SaltTheme.colors.highlight else DonateButtonColor
            )

            Spacer(modifier = Modifier.height(32.dp))

            // 底部：Pro 权益清单卡片，逐条展示每项权益（始终可见）
            ProBenefitsCard(
                onAiClick = { navController.navigate(Screen.AiSummary) },
                onShareClick = { toast(context.getString(R.string.pro_share_hint)) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Pro 权益清单卡片：在一个卡片内逐条展示所有 Pro 权益。 */
@Composable
private fun ProBenefitsCard(
    onAiClick: () -> Unit,
    onShareClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = stringResource(Res.string.pro_benefits_title),
            color = SaltTheme.colors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        BenefitRow(
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(Res.string.pro_benefit_ai_title),
            desc = stringResource(Res.string.pro_benefit_ai_desc),
            onClick = onAiClick
        )
        BenefitDivider()
        BenefitRow(
            icon = Icons.Outlined.Lightbulb,
            title = stringResource(Res.string.pro_benefit_qa_title),
            desc = stringResource(Res.string.pro_benefit_qa_desc),
            onClick = onAiClick
        )
        BenefitDivider()
        BenefitRow(
            icon = Icons.Outlined.Image,
            title = stringResource(Res.string.pro_benefit_share_title),
            desc = stringResource(Res.string.pro_benefit_share_desc),
            onClick = onShareClick
        )
    }
}

@Composable
private fun BenefitRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SaltTheme.colors.highlight,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SaltTheme.colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = desc,
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun BenefitDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(SaltTheme.colors.subText.copy(alpha = 0.12f))
    )
}

/** Plus 功能 AI 卡片：图标 + 标题 + 简介，点击跳转到 AI 总结页。侧边栏与 Pro 页共用。 */
@Composable
fun ProAiFeatureCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = SaltTheme.colors.highlight,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.pro_ai_card_title),
                color = SaltTheme.colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.pro_ai_card_sub),
                color = SaltTheme.colors.subText,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

/** Plus 权益：高级分享长图卡片。与 AI 卡片同款样式。 */
@Composable
fun ProShareFeatureCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Image,
            contentDescription = null,
            tint = SaltTheme.colors.highlight,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.pro_share_card_title),
                color = SaltTheme.colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.pro_share_card_sub),
                color = SaltTheme.colors.subText,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

/** 深蓝圆角药丸按钮：白色心形 + 白色文字居中。 */
@Composable
private fun DonateActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    buttonColor: Color = DonateButtonColor
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(50))
            .background(buttonColor)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
