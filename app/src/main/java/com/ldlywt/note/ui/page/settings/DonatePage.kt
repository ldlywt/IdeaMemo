@file:OptIn(UnstableSaltApi::class)

package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.res.stringResource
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
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.TitleBar
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

/** 参考图里的深藏青色圆角大按钮。 */
private val DonateButtonColor = Color(0xFF1B1A5E)

/** 原「为爱发电」页，现定位为 IdeaMemo Pro：保留赞助入口，底部介绍 AI 功能。 */
@Composable
fun DonatePage(navController: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val plusActivated by SharedPreferencesUtils.plusActivated.collectAsState(false)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        TitleBar(
            onBack = { navController.debouncedPopBackStack() },
            text = R.string.pro_title.str
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
        ) {
            // 标题：❤️ + IdeaMemo Pro
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.pro_title),
                    color = SaltTheme.colors.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 说明文字：多段、行距宽松，左对齐
            listOf(
                R.string.donate_para_1,
                R.string.donate_para_2,
                R.string.donate_para_3,
                R.string.donate_para_4,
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
                text = stringResource(R.string.donate_pay_button),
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
                text = stringResource(if (plusActivated) R.string.pro_activated else R.string.pro_activate_button),
                onClick = {
                    scope.launch {
                        SharedPreferencesUtils.updatePlusActivated(true)
                    }
                },
                enabled = !plusActivated,
                buttonColor = if (plusActivated) SaltTheme.colors.highlight else DonateButtonColor
            )

            Spacer(modifier = Modifier.height(32.dp))

            // 底部：Plus 功能标题 + AI 功能卡片，仅激活后显示
            if (plusActivated) {
                Text(
                    text = stringResource(R.string.pro_features_title),
                    color = SaltTheme.colors.text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProAiFeatureCard(onClick = { navController.navigate(Screen.AiSummary) })
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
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
                text = stringResource(R.string.pro_ai_card_title),
                color = SaltTheme.colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.pro_ai_card_sub),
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
