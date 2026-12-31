package com.ldlywt.note.ui.page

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.component.DesignPrimaryButton
import com.ldlywt.note.component.LineIcon
import com.ldlywt.note.component.LineIconKind
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.LocalThemeTokens
import com.ldlywt.note.utils.Constant
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

/**
 * 首次安装欢迎引导（3 页左右滑动 + 底部指引条）：
 * ①整个 App 整体功能介绍，主标题「你尽管记，其他的交给 AI。」
 * ②数据方面介绍（本地优先、数据在自己手里、WebDAV/S3、导出、开源）
 * ③AI 功能介绍（静默打标签 / 时间线梳理与问笔记 / 一封信·洞察·年度报告）
 * 文案全部走 strings，跟随系统语言（简体/繁体/英文）。
 * 「跳过」与最后一页「开始使用」都走 [onAgree]（同意协议 + 写示例笔记 + 进首页）。
 */
private data class OnboardFeature(val icon: LineIconKind, val titleRes: Int, val descRes: Int)

private data class OnboardPage(
    val kickerRes: Int,
    val titleRes: Int,
    val subRes: Int,
    val features: List<OnboardFeature>,
    val noteRes: Int? = null,
)

private val onboardPages = listOf(
    OnboardPage(
        kickerRes = R.string.onboard1_kicker,
        titleRes = R.string.onboard1_title,
        subRes = R.string.onboard1_sub,
        features = listOf(
            OnboardFeature(LineIconKind.Chat, R.string.onboard1_f1_title, R.string.onboard1_f1_desc),
            OnboardFeature(LineIconKind.Tag, R.string.onboard1_f2_title, R.string.onboard1_f2_desc),
            OnboardFeature(LineIconKind.Calendar, R.string.onboard1_f3_title, R.string.onboard1_f3_desc),
        ),
    ),
    OnboardPage(
        kickerRes = R.string.onboard2_kicker,
        titleRes = R.string.onboard2_title,
        subRes = R.string.onboard2_sub,
        features = listOf(
            OnboardFeature(LineIconKind.Lock, R.string.onboard2_f1_title, R.string.onboard2_f1_desc),
            OnboardFeature(LineIconKind.Sync, R.string.onboard2_f2_title, R.string.onboard2_f2_desc),
            OnboardFeature(LineIconKind.Download, R.string.onboard2_f3_title, R.string.onboard2_f3_desc),
        ),
    ),
    OnboardPage(
        kickerRes = R.string.onboard3_kicker,
        titleRes = R.string.onboard3_title,
        subRes = R.string.onboard3_sub,
        features = listOf(
            OnboardFeature(LineIconKind.Ai, R.string.onboard3_f1_title, R.string.onboard3_f1_desc),
            OnboardFeature(LineIconKind.Insight, R.string.onboard3_f2_title, R.string.onboard3_f2_desc),
            OnboardFeature(LineIconKind.Star, R.string.onboard3_f3_title, R.string.onboard3_f3_desc),
        ),
        noteRes = R.string.onboard3_note,
    ),
)

@OptIn(UnstableSaltApi::class)
@Composable
fun WelcomePage(onAgree: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { onboardPages.size })
    val page = pagerState.currentPage
    val isLast = page == onboardPages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 顶栏：品牌 + 跳过（最后一页隐藏跳过，只留开始使用）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.soft),
                contentAlignment = Alignment.Center,
            ) {
                LineIcon(LineIconKind.Pen, palette.primary, Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "IdeaMemo",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
            )
            Spacer(Modifier.weight(1f))
            if (!isLast) {
                Text(
                    text = stringResource(R.string.onboard_skip),
                    fontSize = 15.sp,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAgree() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { index ->
            OnboardPageContent(index = index, page = onboardPages[index])
        }

        // 指引条：三段进度 + 页码，当前段主题色填满
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            onboardPages.indices.forEach { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index <= page) palette.primary else palette.track)
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.onboard_page_count, page + 1, onboardPages.size),
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
            )
        }

        Spacer(Modifier.height(20.dp))

        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
            DesignPrimaryButton(
                text = stringResource(if (isLast) R.string.onboard_start else R.string.onboard_next),
                onClick = {
                    if (isLast) onAgree()
                    else scope.launch { pagerState.animateScrollToPage(page + 1) }
                },
            )
        }

        // 协议链接（与旧欢迎页一致的同意语义）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.browse_tos_tips_service),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
                color = palette.primary,
                modifier = Modifier.clickable { Constant.startUserAgreeUrl(context) },
            )
            Text(
                text = " & ",
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            Text(
                text = stringResource(R.string.browse_tos_tips_privacy),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
                color = palette.primary,
                modifier = Modifier.clickable { Constant.startPrivacyUrl(context) },
            )
        }
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun OnboardPageContent(index: Int, page: OnboardPage) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        // kicker 小胶囊
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.soft)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(page.kickerRes),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(page.titleRes),
            fontSize = 30.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(page.subRes),
            fontSize = 15.sp,
            lineHeight = 24.sp,
            color = SaltTheme.colors.subText,
        )
        Spacer(Modifier.height(24.dp))

        OnboardVisual(index = index)

        Spacer(Modifier.height(24.dp))

        // 功能清单白卡
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LocalThemeTokens.current.groupCorner))
                .background(SaltTheme.colors.subBackground)
                .padding(horizontal = 18.dp, vertical = 6.dp),
        ) {
            page.features.forEachIndexed { i, feature ->
                if (i > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(SaltTheme.colors.stroke.copy(alpha = 0.5f))
                    )
                }
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.soft),
                        contentAlignment = Alignment.Center,
                    ) {
                        LineIcon(feature.icon, palette.primary, Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(feature.titleRes),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SaltTheme.colors.text,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(feature.descRes),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = SaltTheme.colors.subText,
                        )
                    }
                }
            }
        }

        page.noteRes?.let { noteRes ->
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(noteRes),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = SaltTheme.colors.subText,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** 每页顶部的极简界面示意（纯 Compose 绘制，跟随主题色与深浅）。 */
@OptIn(UnstableSaltApi::class)
@Composable
private fun OnboardVisual(index: Int) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(LocalThemeTokens.current.groupCorner))
            .background(SaltTheme.colors.subBackground)
            .padding(20.dp),
    ) {
        when (index) {
            0 -> {
                // 聊天式速记：气泡 + 输入胶囊
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                            .background(palette.soft)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            VisualLine(150.dp, palette.primary.copy(alpha = 0.55f))
                            VisualLine(104.dp, palette.primary.copy(alpha = 0.35f))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp))
                            .background(SaltTheme.colors.background)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        VisualLine(120.dp, SaltTheme.colors.subText.copy(alpha = 0.45f))
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(LocalThemeTokens.current.inputBackground)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LineIcon(LineIconKind.Pen, SaltTheme.colors.subText, Modifier.size(17.dp))
                        Spacer(Modifier.width(10.dp))
                        VisualLine(90.dp, SaltTheme.colors.subText.copy(alpha = 0.4f))
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.strong),
                            contentAlignment = Alignment.Center,
                        ) {
                            LineIcon(LineIconKind.Upload, palette.onStrong, Modifier.size(15.dp))
                        }
                    }
                }
            }
            1 -> {
                // 数据在自己手里：锁 + 同步/导出通道胶囊
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(palette.soft),
                        contentAlignment = Alignment.Center,
                    ) {
                        LineIcon(LineIconKind.Lock, palette.primary, Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("WebDAV", "S3", "Markdown").forEach { label ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SaltTheme.colors.background)
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SaltTheme.colors.text,
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                // AI 整理：笔记卡 + 自动标签胶囊
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.soft),
                            contentAlignment = Alignment.Center,
                        ) {
                            LineIcon(LineIconKind.Ai, palette.primary, Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            VisualLine(160.dp, SaltTheme.colors.subText.copy(alpha = 0.5f))
                            VisualLine(112.dp, SaltTheme.colors.subText.copy(alpha = 0.35f))
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(64.dp, 52.dp, 76.dp).forEach { width ->
                            Box(
                                modifier = Modifier
                                    .width(width)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.soft),
                                contentAlignment = Alignment.Center,
                            ) {
                                VisualLine(width - 24.dp, palette.primary.copy(alpha = 0.6f))
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        VisualLine(210.dp, SaltTheme.colors.subText.copy(alpha = 0.3f))
                        VisualLine(168.dp, SaltTheme.colors.subText.copy(alpha = 0.3f))
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualLine(width: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .width(width)
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
    )
}
