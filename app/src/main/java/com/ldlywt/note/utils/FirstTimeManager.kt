package com.ldlywt.note.utils

import com.ldlywt.note.component.AppTextButton

import com.ldlywt.note.component.AppBasicDialog
import com.ldlywt.note.component.AppItemOutHalfSpacer
import com.ldlywt.note.component.AppItemOutSpacer
import com.ldlywt.note.ui.theme.AppTheme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.ldlywt.note.App
import com.ldlywt.note.bean.Note
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.flow.first

class FirstTimeManager constructor(
    private val tagNoteRepo: TagNoteRepo,
) {

    fun generateIntroduceNoteList() {
        lunchIo {
            if (!SettingsPreferences.firstLaunch.first() || tagNoteRepo.queryAllNoteList().isNotEmpty()) {
                return@lunchIo
            }
            if (App.instance.isSystemLanguageEnglish()) {
                generateEnglishIntroduceNoteList()
            } else {
                generateChineseIntroduceNoteList()
            }
        }
    }

    private fun generateChineseIntroduceNoteList() {
        val functionNote = Note(
            content = "#灵感 \n生活不止眼前的苟且 还有诗和远方。",
        )
        tagNoteRepo.insertOrUpdate(functionNote)
    }

    private fun generateEnglishIntroduceNoteList() {
        val functionNote = Note(
            content = "#Life \nLess is more.",
        )
        tagNoteRepo.insertOrUpdate(functionNote)
    }

}

@Composable
fun FirstTimeWarmDialog(block: () -> Unit) {
    val context = LocalContext.current
    AppBasicDialog(
        onDismissRequest = { },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            AppItemOutSpacer()
            Text(
                text = stringResource(Res.string.welcome),
                style = AppTheme.textStyles.main.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = AppTheme.colors.text
            )

            AppItemOutSpacer()

            // Features Section
            FeatureItem(
                title = stringResource(Res.string.welcome_pure_title),
                desc = stringResource(Res.string.welcome_pure_desc),
                icon = Icons.Outlined.AutoAwesome
            )
            AppItemOutSpacer()
            FeatureItem(
                title = stringResource(Res.string.welcome_card_title),
                desc = stringResource(Res.string.welcome_card_desc),
                icon = Icons.Outlined.Style
            )
            AppItemOutSpacer()
            FeatureItem(
                title = stringResource(Res.string.welcome_privacy_title),
                desc = stringResource(Res.string.welcome_privacy_desc),
                icon = Icons.Outlined.Security
            )

            AppItemOutSpacer()

            // Usage Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.colors.subBackground)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.usage_title),
                    style = AppTheme.textStyles.main.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = AppTheme.colors.text
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.warm_reminder_desc),
                    style = AppTheme.textStyles.sub.copy(fontSize = 13.sp, lineHeight = 20.sp),
                    color = AppTheme.colors.subText
                )
            }

            AppItemOutSpacer()

            // Legal Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.browse_tos_tips_service),
                    style = AppTheme.textStyles.sub.copy(fontSize = 12.sp, textDecoration = TextDecoration.Underline),
                    color = AppTheme.colors.highlight,
                    modifier = Modifier.clickable { Constant.startUserAgreeUrl(context) }
                )
                Text(
                    text = " & ",
                    style = AppTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = AppTheme.colors.subText,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = stringResource(Res.string.browse_tos_tips_privacy),
                    style = AppTheme.textStyles.sub.copy(fontSize = 12.sp, textDecoration = TextDecoration.Underline),
                    color = AppTheme.colors.highlight,
                    modifier = Modifier.clickable { Constant.startPrivacyUrl(context) }
                )
            }

            AppItemOutSpacer()

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.exit),
                    onClick = { if (context is Activity) context.finish() }
                )
                AppTextButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.agree),
                    onClick = block
                )
            }
            AppItemOutSpacer()
        }
    }
}

@Composable
private fun FeatureItem(title: String, desc: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp).padding(top = 2.dp),
            tint = AppTheme.colors.highlight
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = AppTheme.textStyles.main.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = AppTheme.colors.text
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = desc,
                style = AppTheme.textStyles.sub.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = AppTheme.colors.subText
            )
        }
    }
}


@Composable
fun TipsDialog(block: () -> Unit) {
    AppBasicDialog(
        onDismissRequest = { },
        properties = DialogProperties()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.warm_reminder),
                style = AppTheme.textStyles.main.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )
            AppItemOutHalfSpacer()
            Text(
                text = stringResource(Res.string.warm_reminder_desc),
                style = AppTheme.textStyles.sub
            )
            AppItemOutSpacer()
            AppTextButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.ok),
                onClick = block
            )
        }
    }
}
