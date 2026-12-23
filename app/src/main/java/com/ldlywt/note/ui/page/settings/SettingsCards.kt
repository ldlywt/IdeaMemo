package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.ui.glass.GlassTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 连续记录天数：从今天往前数，遇到第一个没有笔记的日期即止。 */
internal fun computeStreakDays(notes: List<NoteShowBean>): Int {
    val zone = ZoneId.systemDefault()
    val activeDates = HashSet<LocalDate>()
    notes.forEach { bean ->
        if (bean.note.isDeleted) return@forEach
        activeDates.add(Instant.ofEpochMilli(bean.note.createTime).atZone(zone).toLocalDate())
    }
    var streak = 0
    var cursor = LocalDate.now()
    while (activeDates.contains(cursor)) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

/**
 * 黑白极简头部：大标题 + 细线圆环 + 一行三栏统计与 1px 分隔线。
 * 不使用渐层、品牌色与悬浮卡片，深浅色模式自动反转。
 */
@Composable
internal fun SettingsHeroHeader(
    noteCount: Int,
    tagCount: Int,
    streakDays: Int,
    proActivated: Boolean,
    onOpenPro: () -> Unit,
) {
    val lineColor = GlassTheme.colors.subText.copy(alpha = 0.20f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .padding(top = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    color = GlassTheme.colors.text,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    fontSize = 12.sp,
                    color = GlassTheme.colors.subText,
                )
            }
            if (proActivated) {
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp, top = 6.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, lineColor, RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenPro)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "PRO",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = GlassTheme.colors.subText,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(1.dp, lineColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = GlassTheme.colors.text,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsStatCell(noteCount.toString(), stringResource(R.string.settings_stat_notes), Modifier.weight(1f))
            SettingsStatCell(tagCount.toString(), stringResource(R.string.settings_stat_tags), Modifier.weight(1f))
            SettingsStatCell(streakDays.toString(), stringResource(R.string.settings_stat_streak), Modifier.weight(1f))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(lineColor)
        )
    }
}

@Composable
private fun SettingsStatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            color = GlassTheme.colors.text,
        )
        Spacer(Modifier.height(3.dp))
        Text(text = label, fontSize = 10.sp, color = GlassTheme.colors.subText)
    }
}

/** 小号大写英文分组标签，无对照文字、无卡片。 */
@Composable
internal fun SettingsSectionLabel(label: String, modifier: Modifier = Modifier) {
    Text(
        text = label,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 2.sp,
        color = GlassTheme.colors.subText,
        modifier = modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * 单色开关行：开启用主文字色（黑/白），关闭用浅灰，不引入任何主题高亮色。
 * 参数与 SaltUI ItemSwitcher 对齐，便于原位替换。
 */
@Composable
internal fun SettingsSwitchRow(
    state: Boolean,
    onChange: (Boolean) -> Unit,
    text: String,
    sub: String? = null,
    iconPainter: Painter? = null,
    iconColor: Color? = null,
    iconPaddingValues: PaddingValues = PaddingValues(0.dp),
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onChange(!state) }
            .padding(
                horizontal = GlassTheme.dimens.innerHorizontalPadding,
                vertical = GlassTheme.dimens.innerVerticalPadding
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        iconPainter?.let {
            Image(
                modifier = Modifier
                    .size(24.dp)
                    .padding(iconPaddingValues),
                painter = iconPainter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(iconColor ?: GlassTheme.colors.subText),
            )
            Spacer(Modifier.width(GlassTheme.dimens.contentPadding))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, color = GlassTheme.colors.text)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = sub, style = GlassTheme.textStyles.sub)
            }
        }
        Spacer(Modifier.width(GlassTheme.dimens.contentPadding))
        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 20.dp)
                .clip(CircleShape)
                .background(if (state) GlassTheme.colors.text else GlassTheme.colors.subText.copy(alpha = 0.32f))
                .padding(horizontal = 2.dp),
            contentAlignment = if (state) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(GlassTheme.colors.subBackground)
            )
        }
    }
}

/** 底部版本信息。 */
@Composable
internal fun SettingsVersionFooter() {
    val context = LocalContext.current
    val version = rememberVersionName(context)
    Text(
        text = "${stringResource(R.string.app_name).uppercase()} · $version",
        fontSize = 10.sp,
        letterSpacing = 0.6.sp,
        color = GlassTheme.colors.subText.copy(alpha = 0.75f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    )
}

@Composable
private fun rememberVersionName(context: android.content.Context): String {
    return try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }
}
