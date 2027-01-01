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
import android.os.Environment
import com.ldlywt.note.App
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.db.repo.TagNoteRepo
import java.io.File
import com.moriafly.salt.ui.ItemOutHalfSpacer
import com.moriafly.salt.ui.ItemOutSpacer
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.dialog.BasicDialog
import javax.inject.Inject

class FirstTimeManager @Inject constructor() {

    @Inject
    lateinit var tagNoteRepo: TagNoteRepo

    /**
     * 全新安装走完欢迎引导（点「开始使用」或「跳过」）时写入三条海边旅行示例笔记：
     * 每条四五行、带标签，图片 1 张 / 2 张 / 3 张三种卡片样式。
     * 图片是打包在 assets/sample 的自绘插画（无版权问题、不联网），
     * 写入时复制到与用户图片相同的目录，附件路径与普通笔记一致，
     * 备份/同步/删除清理都走现有逻辑。文案走 strings，跟随系统语言
     * （简体/繁体/英文）。示例 id 记在 DataStore 本地标记，不改 Room schema；
     * 用户首次新增时弹框问清不清（见 MaskHomePage）。
     * 老用户升级 firstLaunch 已为 false，不显示引导也不写入示例；
     * 库里已有笔记时同样不写，避免污染真实数据。
     */
    fun seedSampleNotesIfNeeded() {
        lunchIo {
            // 调用方是欢迎引导完成回调，本身只在全新安装（firstLaunch）时出现；
            // 这里再守一道空库，避免任何情况下污染已有数据
            if (tagNoteRepo.queryAllNoteList().isNotEmpty()) {
                return@lunchIo
            }
            val context = App.localizedContext()
            val now = System.currentTimeMillis()
            val samples = listOf(
                Triple(R.string.sample_note1, listOf("sample_beach.jpg"), now - 3 * 3600_000L),
                Triple(
                    R.string.sample_note2,
                    listOf("sample_boat.jpg", "sample_seafood.jpg"),
                    now - 2 * 3600_000L,
                ),
                Triple(
                    R.string.sample_note3,
                    listOf("sample_sunset.jpg", "sample_lighthouse.jpg", "sample_night.jpg"),
                    now - 3600_000L,
                ),
            )
            val ids = samples.map { (contentRes, images, time) ->
                tagNoteRepo.insertOrUpdate(
                    Note(
                        content = context.getString(contentRes),
                        createTime = time,
                        updateTime = time,
                        attachments = images.mapNotNull { copySampleImage(it) },
                    )
                )
            }
            SettingsPreferences.markSampleNotes(ids)
            // 同步身份库同步登记：示例笔记不推云、不参与冲突判定
            runCatching {
                com.ldlywt.note.backup.SyncIdentityStore(App.instance)
                    .setSampleNoteIds(ids)
            }
        }
    }

    /** 把 assets 里的示例插画复制到用户图片目录，返回普通图片附件。 */
    private fun copySampleImage(fileName: String): Attachment? = runCatching {
        val context = App.instance
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: context.filesDir
        if (!dir.exists()) dir.mkdirs()
        val dst = File(dir, fileName)
        if (!dst.exists()) {
            context.assets.open("sample/$fileName").use { input ->
                dst.outputStream().use { output -> input.copyTo(output) }
            }
        }
        Attachment(
            type = Attachment.Type.IMAGE,
            path = dst.absolutePath,
            description = fileName,
            fileName = fileName,
        )
    }.getOrNull()

    companion object {
        /** 欢迎引导完成时从 Compose 层调用（无 Hilt 注入点，走 AppEntryPoint）。 */
        fun seedFromWelcome() {
            runCatching {
                dagger.hilt.android.EntryPointAccessors.fromApplication(
                    App.instance, com.ldlywt.note.AppEntryPoint::class.java,
                ).firstTimeManager().seedSampleNotesIfNeeded()
            }
        }
    }
}

@OptIn(UnstableSaltApi::class)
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
                style = SaltTheme.textStyles.main.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = SaltTheme.colors.text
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
                    .background(SaltTheme.colors.subBackground)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.usage_title),
                    style = SaltTheme.textStyles.main.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = SaltTheme.colors.text
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.warm_reminder_desc),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp, lineHeight = 20.sp),
                    color = SaltTheme.colors.subText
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
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, textDecoration = TextDecoration.Underline),
                    color = SaltTheme.colors.highlight,
                    modifier = Modifier.clickable { Constant.startUserAgreeUrl(context) }
                )
                Text(
                    text = " & ",
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp),
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = stringResource(R.string.browse_tos_tips_privacy),
                    style = SaltTheme.textStyles.sub.copy(fontSize = 12.sp, textDecoration = TextDecoration.Underline),
                    color = SaltTheme.colors.highlight,
                    modifier = Modifier.clickable { Constant.startPrivacyUrl(context) }
                )
            }

            ItemOutSpacer()

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.moriafly.salt.ui.TextButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.exit),
                    onClick = { if (context is Activity) context.finish() }
                )
                com.moriafly.salt.ui.TextButton(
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
            tint = SaltTheme.colors.highlight
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = SaltTheme.textStyles.main.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = desc,
                style = SaltTheme.textStyles.sub.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = SaltTheme.colors.subText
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
                style = SaltTheme.textStyles.main.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )
            ItemOutHalfSpacer()
            Text(
                text = stringResource(id = R.string.warm_reminder_desc),
                style = SaltTheme.textStyles.sub
            )
            ItemOutSpacer()
            com.moriafly.salt.ui.TextButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(id = R.string.ok),
                onClick = block
            )
        }
    }
}
