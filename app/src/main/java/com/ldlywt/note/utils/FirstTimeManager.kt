package com.ldlywt.note.utils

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.ldlywt.note.App
import com.ldlywt.note.R
import com.ldlywt.note.bean.Note
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.ui.glass.kit.ItemOutHalfSpacer
import com.ldlywt.note.ui.glass.kit.ItemOutSpacer
import com.ldlywt.note.ui.glass.GlassTheme
import com.ldlywt.note.ui.glass.kit.BasicDialog
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class FirstTimeManager @Inject constructor() {

    @Inject
    lateinit var tagNoteRepo: TagNoteRepo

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
    BasicDialog(
        onDismissRequest = { },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            ItemOutSpacer()
            Text(
                text = stringResource(R.string.welcome),
                style = GlassTheme.textStyles.main.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = GlassTheme.colors.text
            )

            ItemOutSpacer()

            // Features Section
            FeatureItem(
                title = stringResource(R.string.welcome_pure_title),
                desc = stringResource(R.string.welcome_pure_desc),
                icon = Icons.Outlined.AutoAwesome
            )
            ItemOutSpacer()
            FeatureItem(
                title = stringResource(R.string.welcome_card_title),
                desc = stringResource(R.string.welcome_card_desc),
                icon = Icons.Outlined.Style
            )
            ItemOutSpacer()
            FeatureItem(
                title = stringResource(R.string.welcome_privacy_title),
                desc = stringResource(R.string.welcome_privacy_desc),
                icon = Icons.Outlined.Security
            )

            ItemOutSpacer()

            // Usage Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassTheme.colors.subBackground)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.usage_title),
                    style = GlassTheme.textStyles.main.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = GlassTheme.colors.text
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.warm_reminder_desc),
                    style = GlassTheme.textStyles.sub.copy(fontSize = 13.sp, lineHeight = 20.sp),
                    color = GlassTheme.colors.subText
                )
            }

            ItemOutSpacer()

            // Legal Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.browse_tos_tips_service),
                    style = GlassTheme.textStyles.sub.copy(fontSize = 12.sp, textDecoration = TextDecoration.Underline),
                    color = GlassTheme.colors.highlight,
                    modifier = Modifier.clickable { Constant.startUserAgreeUrl(context) }
                )
                Text(
                    text = " & ",
                    style = GlassTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = GlassTheme.colors.subText,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = stringResource(R.string.browse_tos_tips_privacy),
                    style = GlassTheme.textStyles.sub.copy(fontSize = 12.sp, textDecoration = TextDecoration.Underline),
                    color = GlassTheme.colors.highlight,
                    modifier = Modifier.clickable { Constant.startPrivacyUrl(context) }
                )
            }

            ItemOutSpacer()

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.ldlywt.note.ui.glass.kit.TextButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.exit),
                    onClick = { if (context is Activity) context.finish() }
                )
                com.ldlywt.note.ui.glass.kit.TextButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.agree),
                    onClick = block
                )
            }
            ItemOutSpacer()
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
            tint = GlassTheme.colors.highlight
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = GlassTheme.textStyles.main.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = GlassTheme.colors.text
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = desc,
                style = GlassTheme.textStyles.sub.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = GlassTheme.colors.subText
            )
        }
    }
}


@Composable
fun TipsDialog(block: () -> Unit) {
    BasicDialog(
        onDismissRequest = { },
        properties = DialogProperties()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.warm_reminder),
                style = GlassTheme.textStyles.main.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )
            ItemOutHalfSpacer()
            Text(
                text = stringResource(id = R.string.warm_reminder_desc),
                style = GlassTheme.textStyles.sub
            )
            ItemOutSpacer()
            com.ldlywt.note.ui.glass.kit.TextButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(id = R.string.ok),
                onClick = block
            )
        }
    }
}
