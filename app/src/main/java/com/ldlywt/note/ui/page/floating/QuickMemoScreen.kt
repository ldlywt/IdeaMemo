package com.ldlywt.note.ui.page.floating

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.AccentColor
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.ui.theme.StyleTheme
import com.ldlywt.note.ui.theme.baseColorsFor
import com.ldlywt.note.ui.theme.paletteFor
import com.ldlywt.note.ui.theme.styleColorsFor
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltColors
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.saltConfigs
import kotlinx.coroutines.delay

/** 与应用内一致的 Salt 主题，供快速记录卡片单独使用。 */
@OptIn(UnstableSaltApi::class)
@Composable
fun QuickMemoTheme(content: @Composable () -> Unit) {
    val themeMode by SettingsPreferences.themeMode.collectAsState(SettingsPreferences.ThemeMode.SYSTEM)
    val accentColor by SettingsPreferences.accentColor.collectAsState(AccentColor.ORANGE)
    val styleTheme by SettingsPreferences.styleTheme.collectAsState(StyleTheme.DEFAULT)
    val systemDark by SettingsPreferences.systemDark.collectAsState()
    val styleColors = styleColorsFor(styleTheme)
    val darkTheme = styleColors?.palette?.isDark ?: when (themeMode) {
        SettingsPreferences.ThemeMode.LIGHT -> false
        SettingsPreferences.ThemeMode.DARK -> true
        SettingsPreferences.ThemeMode.SYSTEM -> systemDark
    }
    val palette = styleColors?.palette ?: paletteFor(accentColor, darkTheme)
    val colors = if (styleColors != null) {
        SaltColors(
            highlight = palette.primary,
            text = styleColors.text,
            subText = styleColors.subText,
            background = styleColors.background,
            subBackground = styleColors.subBackground,
            popup = styleColors.popup,
            stroke = styleColors.stroke,
        )
    } else {
        val base = baseColorsFor(accentColor, darkTheme)
        SaltColors(
            highlight = palette.primary, text = base.text, subText = base.subText,
            background = base.background, subBackground = base.surface,
            popup = base.popup, stroke = base.stroke,
        )
    }
    CompositionLocalProvider(LocalAppPalette provides palette) {
        SaltTheme(colors = colors, configs = saltConfigs(isDarkTheme = darkTheme), content = content)
    }
}

@Composable
fun QuickMemoScreen(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val tokens = LocalDensityTokens.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    // 横竖屏切换会重建 Activity，用 rememberSaveable 保留已输入草稿
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }

    val canSave = text.text.isNotBlank()

    LaunchedEffect(Unit) {
        delay(150)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    BackHandler { onDismiss() }

    val dismissInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .clickable(
                interactionSource = dismissInteraction,
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = tokens.spaceXl)
                .fillMaxWidth()
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {}
                )
                .background(SaltTheme.colors.background, RoundedCornerShape(tokens.groupCardCorner))
                .padding(horizontal = tokens.spaceL, vertical = tokens.sectionGap)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.quick_memo_title),
                    style = SaltTheme.textStyles.main.copy(
                        fontSize = 17.sp,
                        color = SaltTheme.colors.text,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = SaltTheme.colors.subText
                    )
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 240.dp)
                    .focusRequester(focusRequester),
                placeholder = {
                    Text(
                        text = stringResource(R.string.quick_memo_hint),
                        color = SaltTheme.colors.subText,
                        fontSize = 15.sp
                    )
                },
                textStyle = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 16.sp,
                    color = SaltTheme.colors.text
                ),
                shape = RoundedCornerShape(tokens.iconBoxCorner),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SaltTheme.colors.subBackground,
                    unfocusedContainerColor = SaltTheme.colors.subBackground,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = SaltTheme.colors.highlight,
                    focusedTextColor = SaltTheme.colors.text,
                    unfocusedTextColor = SaltTheme.colors.text
                ),
                maxLines = 12
            )

            Spacer(Modifier.height(tokens.spaceS - 2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.quick_memo_supports_tags),
                    style = SaltTheme.textStyles.sub.copy(
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText
                    )
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { if (canSave) onSave(text.text.trim()) },
                    enabled = canSave
                ) {
                    Text(
                        text = stringResource(R.string.quick_memo_save),
                        color = if (canSave) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
