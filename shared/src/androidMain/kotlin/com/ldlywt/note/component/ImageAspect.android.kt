package com.ldlywt.note.component

// Android actual（与 master 4e25f41 的 decodeImageAspect 一致）：
// BitmapFactory inJustDecodeBounds 只读文件头 + ExifInterface 方向修正。
// Context 不再取 LocalContext，改用 shared 已注册的 AndroidPlatform.applicationContext。

import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import com.ldlywt.note.platform.AndroidPlatform
import java.io.File

actual fun decodeImageAspectRatio(path: String): Float? {
    if (path.isBlank() || path.startsWith("http://") || path.startsWith("https://")) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        var orientation = ExifInterface.ORIENTATION_NORMAL
        when {
            path.startsWith("content://") -> {
                val context = AndroidPlatform.applicationContext
                val uri = Uri.parse(path)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    orientation = ExifInterface(input)
                        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }
            }
            else -> {
                val filePath = if (path.startsWith("file://")) Uri.parse(path).path ?: path else path
                if (!File(filePath).exists()) return null
                BitmapFactory.decodeFile(filePath, bounds)
                orientation = ExifInterface(filePath)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        }
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null
        // EXIF 方向 5~8 表示宽高互换（竖拍照片常见），与 Coil 显示方向保持一致
        val swapped = orientation in ExifInterface.ORIENTATION_TRANSPOSE..ExifInterface.ORIENTATION_ROTATE_270
        if (swapped) height.toFloat() / width.toFloat() else width.toFloat() / height.toFloat()
    } catch (e: Exception) {
        null
    }
}
