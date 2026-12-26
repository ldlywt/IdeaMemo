package com.ldlywt.note.utils

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.FileOutputStream
import java.io.IOException

// deleteAttachmentFile 已迁 shared 平台层（PlatformDirs），
// File.newName/newPath 已迁 shared jvmCommon（FileExt.kt）。

fun copyFile(context: Context, pathFrom: Uri, pathTo: String) {
    context.contentResolver.openInputStream(pathFrom).use { input ->
        var bis: BufferedInputStream? = null
        var bos: BufferedOutputStream? = null

        try {
            bis = BufferedInputStream(input)
            bos = BufferedOutputStream(FileOutputStream(pathTo, false))
            val buf = ByteArray(1024)
            bis.read(buf)
            do {
                bos.write(buf)
            } while (bis.read(buf) != -1)
        } catch (e: IOException) {
            e.printStackTrace()
        } finally {
            try {
                bis?.close()
                bos?.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }
}