package com.ldlywt.note.utils

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.annotation.Keep
import androidx.documentfile.provider.DocumentFile
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.platform.AndroidPlatform
import dalvik.system.ZipPathValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Android 专有导入导出入口（Uri / SAF / ContentResolver）。
 * 阶段 2：核心格式逻辑在 shared jvmCommon 的 [BackUp]，
 * 这里以扩展函数保留原签名，Android 调用方行为不变；
 * 桌面端直接用 BackUp 的 File/流签名。
 */

suspend fun BackUp.exportTXTFile(
    list: List<NoteShowBean>,
    uri: Uri,
    onProgress: (Float) -> Unit = {}
) = withContext(Dispatchers.IO) {
    val context = AndroidPlatform.applicationContext
    val root = DocumentFile.fromTreeUri(context, uri) ?: return@withContext
    val ideaMemoDir = root.findFile("IdeaMemo") ?: root.createDirectory("IdeaMemo") ?: root
    val total = list.size.coerceAtLeast(1)

    list.forEachIndexed { index, noteShowBean ->
        val title = noteShowBean.note.noteTitle
        val content = noteShowBean.note.content
        var fileName = if (!title.isNullOrBlank()) {
            title.trim().take(50)
        } else {
            val snippet = if (content.length > 20) content.take(20) else content
            snippet.trim().ifBlank { "note" }
        }
        fileName = fileName.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_")
        val finalFileName = "${fileName}_${noteShowBean.note.createTime}.txt"

        val file = ideaMemoDir.createFile("text/plain", finalFileName) ?: return@forEachIndexed
        context.contentResolver.openOutputStream(file.uri)?.use { stream ->
            val writer = BufferedWriter(OutputStreamWriter(stream))
            writer.append("${noteShowBean.note.createTime.toTime()}\n")
            if (!title.isNullOrBlank()) {
                writer.append("Title: ${title.trim()}\n")
            }
            if (!noteShowBean.note.locationInfo.isNullOrEmpty()) {
                writer.append(noteShowBean.note.locationInfo.plus("\n"))
            }
            writer.append(noteShowBean.note.content)
            writer.close()
        }

        // Export image attachments
        val attachments =
            noteShowBean.note.attachments.filter { it.type == Attachment.Type.IMAGE }
        if (attachments.isNotEmpty()) {
            val fileDir = ideaMemoDir.findFile("file") ?: ideaMemoDir.createDirectory("file")
                ?: ideaMemoDir
            val dateDirName = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.ENGLISH
            ).format(Date(noteShowBean.note.createTime))
            val dateDir =
                fileDir.findFile(dateDirName) ?: fileDir.createDirectory(dateDirName) ?: fileDir
            val noteDir = dateDir.findFile(noteShowBean.note.noteId.toString())
                ?: dateDir.createDirectory(noteShowBean.note.noteId.toString()) ?: dateDir

            attachments.forEach { attachment ->
                val sourceFile = File(attachment.path)
                if (sourceFile.exists()) {
                    val destFile =
                        noteDir.createFile("image/*", sourceFile.name) ?: return@forEach
                    context.contentResolver.openOutputStream(destFile.uri)?.use { output ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
        onProgress((index + 1).toFloat() / total)
    }
}

fun BackUp.exportMarkDownFile(
    list: List<NoteShowBean>,
    uri: Uri,
    onProgress: (Float) -> Unit = {}
) {
    val context = AndroidPlatform.applicationContext
    val stream = context.contentResolver.openOutputStream(uri) ?: return
    exportMarkDownFile(list, stream, onProgress)
}

suspend fun BackUp.exportHtmlZip(
    list: List<NoteShowBean>,
    uri: Uri,
    includeAttachments: Boolean = true,
    onProgress: (Float) -> Unit = {}
) {
    val context = AndroidPlatform.applicationContext
    val stream = context.contentResolver.openOutputStream(uri) ?: return
    exportHtmlZip(list, stream, includeAttachments, onProgress)
}

@Keep
suspend fun BackUp.importFromHtmlZip(
    context: Context,
    uri: Uri,
    onProgress: (Float) -> Unit = {}
): Result<Int> {
    clearZipPathValidator()
    val input = context.contentResolver.openInputStream(uri)
        ?: return Result.failure(Exception("Unable to open zip file"))
    return importFromHtmlZip(input, tagNoteRepo(), onProgress)
}

@Keep
suspend fun BackUp.importFromSnapNoteZip(
    context: Context,
    uri: Uri,
    onProgress: (Float) -> Unit = {}
): Result<Int> {
    clearZipPathValidator()
    val input = context.contentResolver.openInputStream(uri)
        ?: return Result.failure(Exception("Unable to open zip file"))
    return importFromSnapNoteZip(input, tagNoteRepo(), onProgress)
}

@Keep
suspend fun BackUp.importFromMarkdownOrText(
    context: Context,
    uri: Uri,
    onProgress: (Float) -> Unit = {}
): Result<Int> = withContext(Dispatchers.IO) {
    try {
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        } ?: return@withContext Result.failure(Exception("Unable to read file"))
        val fileName = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty()
        importFromMarkdownOrText(text, fileName, tagNoteRepo(), onProgress)
    } catch (e: Exception) {
        e.printStackTrace()
        Result.failure(e)
    }
}

/** Android 14+ 解压校验回调清理，与原实现一致。 */
private fun clearZipPathValidator() {
    if (Build.VERSION.SDK_INT >= 34) {
        runCatching { ZipPathValidator.clearCallback() }
    }
}

/** 原 Hilt EntryPointAccessors 取仓库，改走 Koin 全局容器（同一单例）。 */
private fun tagNoteRepo(): TagNoteRepo = GlobalContext.get().get()

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull()
}
