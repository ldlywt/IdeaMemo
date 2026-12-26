package com.ldlywt.note.utils

import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.platform.PickedFile
import com.ldlywt.note.platform.PlatformDirs
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 将毫秒格式化为 mm:ss（超过一小时为 h:mm:ss）。 */
fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

/**
 * 把已选文件（两端都已落到本地路径）复制进附件目录并生成 Attachment。
 * 阶段 5 替代原 Android ReceiveFileKtx.handlePickFiles(Uri)：
 * 目录布局与原版一致（file/{yyyy-MM-dd}/），备份/同步格式不变。
 * 原版用 Luban 压缩图片；Luban 依赖此前已不在构建中（悬空引用），
 * 现直接复制原图，避免继续引用不存在的库。
 */
suspend fun handlePickedFiles(
    files: List<PickedFile>,
    callback: (list: List<Attachment>) -> Unit,
) {
    val items = mutableListOf<Attachment>()
    withIO {
        files.forEach { picked ->
            try {
                val source = File(picked.path)
                if (!source.exists()) return@forEach
                val fileName = picked.name.ifBlank { source.name }
                val fileType = when {
                    fileName.isVideoFast() -> Attachment.Type.VIDEO
                    fileName.isImageFast() -> Attachment.Type.IMAGE
                    fileName.isAudioFast() -> Attachment.Type.AUDIO
                    else -> Attachment.Type.FILE
                }
                val dateDir = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
                val destDir = File(PlatformDirs.attachmentImageDir(dateDir))
                var dest = File(destDir, fileName)
                if (dest.exists()) {
                    dest = File(destDir, dest.newName())
                }
                source.copyTo(dest, overwrite = false)
                items.add(
                    Attachment(
                        path = dest.absolutePath,
                        fileName = dest.name,
                        description = dest.name,
                        type = fileType
                    )
                )
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
        callback(items)
    }
}
