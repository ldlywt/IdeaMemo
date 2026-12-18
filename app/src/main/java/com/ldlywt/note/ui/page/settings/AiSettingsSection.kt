package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.ItemTitle
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

/**
 * 设置页中的「AI 摘要」区块：DeepSeek API Key 配置 + 进入总结页入口。
 * 与截图一致：标题、说明、带显隐切换的 Key 输入框、保存/移除按钮。
 */
@OptIn(UnstableSaltApi::class)
@Composable
fun AiSettingsSection(navController: NavHostController) {
    val scope = rememberCoroutineScope()
    val apiKey by SharedPreferencesUtils.deepSeekApiKey.collectAsState(initial = null)
    val configured = !apiKey.isNullOrBlank()
    var draft by remember { mutableStateOf("") }

    ItemTitle(text = stringResource(R.string.ai_summary))

    RoundedColumn {
        Column(modifier = Modifier.padding(horizontal = SaltTheme.dimens.innerHorizontalPadding, vertical = 12.dp)) {
            Text(
                text = stringResource(R.string.ai_key_title),
                style = SaltTheme.textStyles.main,
                color = SaltTheme.colors.text,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (configured) {
                    stringResource(R.string.ai_key_saved)
                } else {
                    stringResource(R.string.ai_key_sub)
                },
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
            )
        }

        ItemEditPassword(
            text = draft,
            onChange = { draft = it },
            hint = if (configured) stringResource(R.string.ai_key_replace_hint) else stringResource(R.string.ai_key_placeholder),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SaltTheme.dimens.innerHorizontalPadding, vertical = 8.dp),
        ) {
            Spacer(modifier = Modifier.weight(1f))
            if (configured) {
                TextButton(
                    onClick = {
                        scope.launch {
                            SharedPreferencesUtils.updateDeepSeekApiKey(null)
                            draft = ""
                        }
                    },
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.ai_key_remove),
                    textColor = SaltTheme.colors.subText,
                    backgroundColor = SaltTheme.colors.subBackground,
                )
            }
            TextButton(
                onClick = {
                    scope.launch {
                        SharedPreferencesUtils.updateDeepSeekApiKey(draft)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.weight(1f),
                text = if (configured) stringResource(R.string.ai_key_update) else stringResource(R.string.ai_key_save),
            )
        }

            Text(
                text = stringResource(R.string.ai_key_privacy),
                style = SaltTheme.textStyles.sub.copy(fontSize = 11.sp),
                color = SaltTheme.colors.subText,
                modifier = Modifier.padding(horizontal = SaltTheme.dimens.innerHorizontalPadding, vertical = 8.dp),
            )
    }

    Spacer(modifier = Modifier.height(12.dp))

    RoundedColumn {
        Item(
            onClick = { navController.navigate(Screen.AiSummary) },
            text = R.string.ai_summary_entry.str,
            sub = stringResource(R.string.ai_summary_entry_sub),
            iconPainter = rememberVectorPainter(Icons.Outlined.AutoAwesome),
        )
    }
}
