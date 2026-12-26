package com.ldlywt.note.utils

import androidx.compose.ui.graphics.Color
import com.ldlywt.note.bean.Note
import com.ldlywt.note.platform.copyTextToClipboard
import com.ldlywt.note.platform.openExternalUrl
import com.ldlywt.note.platform.openMailFeedback
import com.ldlywt.note.platform.platformToast
import com.ldlywt.note.platform.shareText
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

fun Boolean?.orFalse(): Boolean = this ?: false

fun randomColor() = Color(Random.nextInt(255), Random.nextInt(255), Random.nextInt(255))

/**
 * 非 Composable 上下文取 CMP Resources 文案（Toast/回调/ViewModel）。
 * 阶段 5 替代原 Android R.string + App.localizedContext() 的 Int.str：
 * 两端共用同一份 composeResources，语言跟随系统/AppCompat locales。
 * getString 本质是同步资源读取，runBlocking 仅桥接其 suspend 签名；
 * Composable 内仍优先用 stringResource()。
 */
val StringResource.str: String
    get() = runBlocking { getString(this@str) }

fun StringResource.str(vararg formatArgs: Any): String =
    runBlocking { getString(this@str, *formatArgs) }

fun toast(text: String) {
    platformToast(text)
}

fun shareApp() {
    shareText(Res.string.share_app_content.str)
}

fun copy(note: Note) {
    val text = if (note.noteTitle.isNullOrEmpty()) {
        note.content
    } else {
        (note.noteTitle ?: "") + "\n\n" + note.content
    }
    copyTextToClipboard(text)
    toast(Res.string.excute_success.str)
}

fun isSystemLanguageEnglish(): Boolean =
    Locale.getDefault().language.startsWith("en")

fun openMail() {
    openMailFeedback()
}

fun openUrl(url: String) {
    openExternalUrl(url)
}

fun Date.formatName(): String {
    return SimpleDateFormat("yyyyMMddHHmm", Locale.ENGLISH).format(this)
}

val backUpFileName: String
    get() = "Idea" + Date().formatName() + ".zip"
