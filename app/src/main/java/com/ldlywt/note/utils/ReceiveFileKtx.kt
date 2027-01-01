package com.ldlywt.note.utils

import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.ldlywt.note.App
import com.ldlywt.note.bean.Attachment
import top.zibin.luban.Luban
import java.io.File

suspend fun handlePickFiles(
    uris: Set<Uri>, callback: (list: List<Attachment>) -> Unit
) {
    val items = mutableListOf<Attachment>()
    withIO {
        uris.forEach { uri ->
            val context = App.instance
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                cursor.moveToFirst()
                var fileName = cursor.getStringValue(OpenableColumns.DISPLAY_NAME)
//                val size = cursor.getLongValue(OpenableColumns.SIZE)
                val type = context.contentResolver.getType(uri) ?: ""
                var extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(type)
                if (extension.isNullOrEmpty()) {
                    extension = fileName.getFilenameExtension()
                }
                if (extension.isNotEmpty()) {
                    fileName = fileName.getFilenameWithoutExtension() + "." + extension
                }
                cursor.close()
                val fileType: Attachment.Type
                try {
                    val dir = when {
                        fileName.isVideoFast() -> {
                            fileType = Attachment.Type.VIDEO
                            Environment.DIRECTORY_MOVIES
                        }

                        fileName.isImageFast() -> {
                            fileType = Attachment.Type.IMAGE
                            Environment.DIRECTORY_PICTURES
                        }

                        fileName.isAudioFast() -> {
                            fileType = Attachment.Type.AUDIO
                            Environment.DIRECTORY_MUSIC
                        }

                        else -> {
                            fileType = Attachment.Type.FILE
                            Environment.DIRECTORY_DOCUMENTS
                        }
                    }
                    val dst = context.getExternalFilesDir(dir)!!.path + "/$fileName"
                    val dstFile = File(dst)
                    // 同名文件已存在时新文件落到唯一名；后续压缩/删除必须以
                    // 实际落点为准，否则会附上旧图并把旧笔记的原图删掉（P0-2）
                    val actualPath = if (dstFile.exists()) dstFile.newPath() else dst
                    copyFile(context, uri, actualPath)
                    Luban.with(context).setTargetDir(context.getExternalFilesDir(dir)!!.path)
                        .load(actualPath).get().forEach {
                            if (it.exists() && it.path != actualPath) {
                                // 只删本次拷贝的源文件，绝不删同名旧文件
                                File(actualPath).delete()
                            }
                            items.add(Attachment(path = it.path, fileName = it.name, description = it.name, type = fileType))
                        }
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }
        }
        callback(items)
    }
}