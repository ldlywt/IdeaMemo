package com.ldlywt.note.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.flipYEnter
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.Constant
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi

@OptIn(UnstableSaltApi::class)
@Composable
fun WelcomePage(onAgree: () -> Unit) {
    val tokens = LocalDensityTokens.current
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    var selectedTag by remember { mutableIntStateOf(1) }
    val tags = listOf(
        R.string.welcome2_tag_idea to R.string.welcome2_ex_idea,
        R.string.welcome2_tag_life to R.string.welcome2_ex_life,
        R.string.welcome2_tag_work to R.string.welcome2_ex_work,
        R.string.welcome2_tag_read to R.string.welcome2_ex_read,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = tokens.space2Xl + 4.dp)
    ) {
        Spacer(Modifier.height(tokens.space3Xl + 8.dp))

        // Logo mark + app name（欢迎编排总长 1.2s：Logo 弹跳 → 标题 → 示例卡翻入 → 信任行 → 按钮）
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.motionEnter(kind = MotionEnterKind.Pop, durationMs = 500),
        ) {
            Box(
                modifier = Modifier
                    .size(tokens.iconBox)
                    .clip(RoundedCornerShape(tokens.iconBoxCorner))
                    .background(Brush.linearGradient(listOf(palette.muted, palette.strong))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Style, contentDescription = null, tint = palette.onStrong, modifier = Modifier.size(tokens.iconGlyph + 2.dp))
            }
            Spacer(Modifier.width(tokens.spaceM))
            Text(
                text = "IdeaMemo",
                style = SaltTheme.textStyles.main.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                color = SaltTheme.colors.text
            )
        }

        Spacer(Modifier.height(tokens.space2Xl + 4.dp))
        Text(
            modifier = Modifier.motionEnter(kind = MotionEnterKind.Up, durationMs = Motion.Card, delayMs = 140L),
            text = stringResource(R.string.welcome2_title),
            style = SaltTheme.textStyles.main.copy(fontSize = 34.sp, fontWeight = FontWeight.Black, lineHeight = 44.sp),
            color = SaltTheme.colors.text
        )
        Spacer(Modifier.height(tokens.spaceM))
        Text(
            modifier = Modifier.motionEnter(kind = MotionEnterKind.Up, durationMs = Motion.Card, delayMs = 220L),
            text = stringResource(R.string.welcome2_sub),
            style = SaltTheme.textStyles.sub.copy(fontSize = 15.sp, lineHeight = 23.sp),
            color = SaltTheme.colors.subText
        )

        Spacer(Modifier.height(tokens.space2Xl + 4.dp))

        // #tag demo card（翻入）
        Column(
            modifier = Modifier
                .flipYEnter(durationMs = 500, delayMs = 320)
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.groupCardCorner))
                .background(SaltTheme.colors.subBackground)
                .padding(tokens.spaceL + 2.dp)
        ) {
            Text(
                text = stringResource(R.string.welcome2_demo_hint),
                style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = palette.primary
            )
            Spacer(Modifier.height(tokens.spaceM))
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                tags.forEachIndexed { index, (tagRes, _) ->
                    val selected = index == selectedTag
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) palette.strong else palette.soft)
                            .motionEnter(index = index, kind = MotionEnterKind.Pop, durationMs = Motion.Chip, delayMs = 520L)
                            .motionClickable(haptic = true) { selectedTag = index }
                            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceS - 1.dp)
                    ) {
                        Text(
                            text = stringResource(tagRes),
                            style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            color = if (selected) palette.onStrong else palette.primary,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(tokens.rowPaddingH))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.groupCardCorner - 6.dp))
                    .background(SaltTheme.colors.background)
                    .border(1.dp, palette.track, RoundedCornerShape(tokens.groupCardCorner - 6.dp))
                    .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM)
            ) {
                androidx.compose.runtime.key(selectedTag) {
                Text(
                    modifier = Modifier.flipYEnter(durationMs = Motion.Standard),
                    text = stringResource(tags[selectedTag].second),
                    style = SaltTheme.textStyles.main.copy(fontSize = 14.sp, lineHeight = 20.sp),
                    color = SaltTheme.colors.text
                )
                }
            }
            Spacer(Modifier.height(tokens.sectionGap))
            Text(
                text = stringResource(R.string.welcome2_demo_note),
                style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = SaltTheme.colors.subText
            )
        }

        Spacer(Modifier.height(tokens.space2Xl + 4.dp))

        // Trust rows
        Box(modifier = Modifier.motionEnter(index = 0, kind = MotionEnterKind.Left, durationMs = Motion.Card, delayMs = 700L, staggerStepMs = 100)) { WelcomeTrustItem(Icons.Outlined.Lock, stringResource(R.string.welcome2_trust1_title), stringResource(R.string.welcome2_trust1_desc)) }
        Spacer(Modifier.height(tokens.spaceXl))
        Box(modifier = Modifier.motionEnter(index = 1, kind = MotionEnterKind.Left, durationMs = Motion.Card, delayMs = 700L, staggerStepMs = 100)) { WelcomeTrustItem(Icons.Outlined.Sync, stringResource(R.string.welcome2_trust2_title), stringResource(R.string.welcome2_trust2_desc)) }
        Spacer(Modifier.height(tokens.spaceXl))
        Box(modifier = Modifier.motionEnter(index = 2, kind = MotionEnterKind.Left, durationMs = Motion.Card, delayMs = 700L, staggerStepMs = 100)) { WelcomeTrustItem(Icons.Outlined.AutoAwesome, stringResource(R.string.welcome2_trust3_title), stringResource(R.string.welcome2_trust3_desc)) }

        Spacer(Modifier.height(tokens.space3Xl))
        Text(
            text = stringResource(R.string.welcome2_footer),
            style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = SaltTheme.colors.subText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(tokens.spaceL))

        // Legal (unchanged links/logic)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.browse_tos_tips_service),
                style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline),
                color = palette.primary,
                modifier = Modifier.clickable { Constant.startUserAgreeUrl(context) }
            )
            Text(
                text = " & ",
                style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Text(
                text = stringResource(R.string.browse_tos_tips_privacy),
                style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline),
                color = palette.primary,
                modifier = Modifier.clickable { Constant.startPrivacyUrl(context) }
            )
        }

        Spacer(Modifier.height(tokens.spaceXl))

        // Agree button (gradient, theme-following)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(tokens.toolbarHeight - 2.dp)
                .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                .background(Brush.horizontalGradient(listOf(palette.muted, palette.strong)))
                .motionEnter(kind = MotionEnterKind.Up, durationMs = Motion.Card, delayMs = 1050L)
                .motionClickable(haptic = true) { onAgree() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.agree),
                style = SaltTheme.textStyles.main.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = palette.onStrong
            )
        }
        Spacer(Modifier.height(tokens.space3Xl + 4.dp))
    }
}

@OptIn(UnstableSaltApi::class)
@Composable
private fun WelcomeTrustItem(icon: ImageVector, title: String, desc: String) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(tokens.iconBox)
                .clip(RoundedCornerShape(tokens.iconBoxCorner))
                .background(palette.soft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.primary, modifier = Modifier.size(tokens.iconGlyph))
        }
        Spacer(Modifier.width(tokens.rowPaddingH))
        Column {
            Text(
                text = title,
                style = SaltTheme.textStyles.main.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = SaltTheme.colors.text
            )
            Spacer(Modifier.height(tokens.spaceXs - 1.dp))
            Text(
                text = desc,
                style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = SaltTheme.colors.subText
            )
        }
    }
}
