package com.ldlywt.note.ui.page.settings

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.utils.Constant
import com.ldlywt.note.utils.DonateUtils
import com.ldlywt.note.utils.openUrl
import com.ldlywt.note.utils.shareApp

/**
 * 关于页（原「其他信息」页改版，参考 NeriPlayer 关于页结构）：
 * 大图标 + 名字 + slogan + 版本胶囊、功能卡、构建信息卡、项目卡、致谢、footer。
 * 颜色全部取主题令牌（主题色 + 深浅），不写死。
 */
@Composable
fun AboutPage(navController: NavHostController) {
    val context = LocalContext.current
    val tokens = LocalThemeTokens.current
    val palette = tokens.palette
    val base = tokens.base

    val packageInfo = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val versionName = packageInfo?.versionName.orEmpty()
    val versionCode = packageInfo?.longVersionCode ?: 0L
    val isDebug = remember {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val abi = remember { Build.SUPPORTED_ABIS.firstOrNull().orEmpty() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(base.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = { navController.debouncedPopBackStack() },
            text = stringResource(R.string.about)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // 头部：大图标（主题色柔和光晕）+ 名字 + slogan + 胶囊
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(16.dp))
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(148.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(palette.soft, base.background.copy(alpha = 0f))
                                ),
                                CircleShape
                            )
                    )
                    ResourcesCompat.getDrawable(context.resources, R.mipmap.ic_launcher, null)?.let {
                        Image(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(22.dp)),
                            bitmap = it.toBitmap().asImageBitmap(),
                            contentDescription = null
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = base.text
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.about_slogan),
                    fontSize = 13.sp,
                    color = base.subText
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (versionName.isNotBlank()) AboutChip(versionName, highlighted = true)
                    AboutChip(if (isDebug) "Debug" else "Release")
                    if (abi.isNotBlank()) AboutChip(abi)
                }
            }

            Spacer(Modifier.height(24.dp))
            // 功能卡：分享 + 好评（原其他信息页功能）
            AboutCard {
                AboutRow(
                    icon = Icons.Outlined.Share,
                    title = stringResource(R.string.share_app),
                    showDivider = true
                ) { shareApp(context) }
                AboutRow(
                    icon = Icons.Outlined.Star,
                    title = stringResource(R.string.five_star_review)
                ) { DonateUtils.openGooglePlay(context) }
            }

            // 构建信息：只显示真实数据（版本名/版本号/ABI），无编译时间与 UUID 来源不编造
            AboutSectionTitle(stringResource(R.string.about_build_info))
            AboutCard {
                AboutInfoRow(
                    title = stringResource(R.string.about_version),
                    value = if (versionCode > 0) "$versionName ($versionCode)" else versionName,
                    showDivider = abi.isNotBlank()
                )
                if (abi.isNotBlank()) {
                    AboutInfoRow(title = "ABI", value = abi)
                }
            }

            // 项目卡
            AboutSectionTitle(stringResource(R.string.about_project))
            AboutCard {
                AboutRow(
                    icon = Icons.Outlined.Code,
                    title = stringResource(R.string.about_source),
                    subtitle = "github.com/ldlywt/IdeaMemo",
                    external = true,
                    showDivider = true
                ) { context.openUrl(Constant.GITHUB_URL) }
                AboutRow(
                    icon = Icons.Outlined.NewReleases,
                    title = stringResource(R.string.about_releases),
                    subtitle = "GitHub Releases",
                    external = true,
                    showDivider = true
                ) { context.openUrl(Constant.GITHUB_URL + "/releases") }
                AboutRow(
                    icon = Icons.Outlined.BugReport,
                    title = stringResource(R.string.about_feedback),
                    subtitle = "GitHub Issues",
                    external = true,
                    showDivider = true
                ) { context.openUrl(Constant.GITHUB_URL + "/issues") }
                AboutRow(
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    title = stringResource(R.string.user_agree),
                    external = true,
                    showDivider = true
                ) { context.openUrl(Constant.USER_AGREEMENT) }
                AboutRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = stringResource(R.string.privacy_policy),
                    external = true,
                    showDivider = true
                ) { context.openUrl(Constant.PRIVACY_POLICY) }
                AboutRow(
                    icon = Icons.Outlined.Gavel,
                    title = stringResource(R.string.about_license),
                    subtitle = "GNU General Public License v3.0",
                    external = true
                ) { context.openUrl(Constant.GITHUB_URL + "/blob/master/LICENSE") }
            }

            // 致谢：原 AboutComposeScreen 的作者/邮箱/图标致谢合并到这里
            AboutSectionTitle(stringResource(R.string.about_credits))
            AboutCard {
                AboutRow(
                    icon = Icons.Outlined.Person,
                    title = stringResource(R.string.author),
                    showDivider = true
                ) { context.openUrl(Constant.GITHUB_URL) }
                AboutRow(
                    icon = Icons.Outlined.Email,
                    title = stringResource(R.string.email),
                    showDivider = true
                ) { runCatching { context.openUrl("mailto:ldlywt@gmail.com") } }
                AboutRow(
                    icon = Icons.Outlined.Palette,
                    title = stringResource(R.string.about_icon),
                    subtitle = "iconfont · flaticon · iconpark",
                    external = true
                ) { context.openUrl("https://www.iconfont.cn/") }
            }

            Spacer(Modifier.height(24.dp))
            // footer
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(base.surface)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "IdeaMemo · GPL-3.0",
                        fontSize = 12.sp,
                        color = base.subText
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "© ldlywt",
                    fontSize = 12.sp,
                    color = base.subText.copy(alpha = 0.7f)
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AboutChip(text: String, highlighted: Boolean = false) {
    val tokens = LocalThemeTokens.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (highlighted) tokens.palette.soft else tokens.base.surface)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (highlighted) tokens.palette.primary else tokens.base.subText
        )
    }
}

@Composable
private fun AboutSectionTitle(text: String) {
    Spacer(Modifier.height(24.dp))
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = LocalThemeTokens.current.base.text,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    val tokens = LocalThemeTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCorner))
            .background(tokens.base.surface)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) { content() }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    external: Boolean = false,
    showDivider: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalThemeTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tokens.base.text,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 15.sp, color = tokens.base.text)
            if (subtitle != null) {
                Text(text = subtitle, fontSize = 12.sp, color = tokens.base.subText)
            }
        }
        if (external) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                tint = tokens.base.subText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
    if (showDivider) AboutDivider()
}

@Composable
private fun AboutInfoRow(title: String, value: String, showDivider: Boolean = false) {
    val tokens = LocalThemeTokens.current
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(text = title, fontSize = 13.sp, color = tokens.base.subText)
        Spacer(Modifier.height(2.dp))
        Text(text = value, fontSize = 15.sp, color = tokens.base.text)
    }
    if (showDivider) AboutDivider()
}

@Composable
private fun AboutDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalThemeTokens.current.base.stroke)
    )
}
