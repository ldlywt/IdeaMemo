package com.ldlywt.note.component

// 桌面 actual：ImageIO ImageReader 只读文件头拿宽高（不整图解码），
// JPEG 再手写解析 EXIF Orientation 做宽高互换修正，与 Android 版
// （BitmapFactory + ExifInterface）语义一致。JDK ImageIO 不支持的格式
// （如 WebP）返回 null，由 AsyncImage onSuccess 回填兜底。

import java.io.File
import java.net.URI
import javax.imageio.ImageIO

actual fun decodeImageAspectRatio(path: String): Float? {
    if (path.isBlank() || path.startsWith("http://") || path.startsWith("https://")) return null
    return try {
        val file = resolveLocalFile(path) ?: return null
        if (!file.isFile) return null
        val (width, height) = readImageBounds(file) ?: return null
        if (width <= 0 || height <= 0) return null
        // EXIF 方向 5~8 表示宽高互换（竖拍照片常见），与 Android 端分类保持一致
        val swapped = readJpegExifOrientation(file) in 5..8
        if (swapped) height.toFloat() / width.toFloat() else width.toFloat() / height.toFloat()
    } catch (e: Exception) {
        null
    }
}

/** 附件路径可能是裸路径（Windows 盘符 / POSIX）或 file:// URI，统一还原成本地文件。 */
private fun resolveLocalFile(path: String): File? {
    if (!path.startsWith("file:")) return File(path)
    val uriPath = runCatching { URI(path).path }.getOrNull() ?: return null
    // file:///C:/... 解析出的 path 是 /C:/...，去掉盘符前的斜杠才是 Windows 绝对路径
    val isWindowsDrive = uriPath.length >= 3 &&
        uriPath[0] == '/' && uriPath[1].isLetter() && uriPath[2] == ':'
    return File(if (isWindowsDrive) uriPath.substring(1) else uriPath)
}

/** ImageReader 只读文件头取宽高，不解码像素。 */
private fun readImageBounds(file: File): Pair<Int, Int>? {
    val input = ImageIO.createImageInputStream(file) ?: return null
    input.use {
        val readers = ImageIO.getImageReaders(it)
        if (!readers.hasNext()) return null
        val reader = readers.next()
        try {
            reader.input = it
            return reader.getWidth(0) to reader.getHeight(0)
        } finally {
            reader.dispose()
        }
    }
}

/**
 * 手写解析 JPEG 的 EXIF Orientation（tag 0x0112），无 EXIF/非 JPEG 返回 1（正常方向）。
 * 只扫文件头一段：APP1 Exif 段按规范紧跟 SOI/APP0，256KB 内足够。
 */
private fun readJpegExifOrientation(file: File): Int {
    val head = ByteArray(256 * 1024)
    var length = 0
    file.inputStream().use { input ->
        while (length < head.size) {
            val read = input.read(head, length, head.size - length)
            if (read < 0) break
            length += read
        }
    }
    if (length < 4) return 1
    fun u8(offset: Int): Int = head[offset].toInt() and 0xFF
    if (u8(0) != 0xFF || u8(1) != 0xD8) return 1 // 非 JPEG（SOI）

    var offset = 2
    while (offset + 4 <= length) {
        if (u8(offset) != 0xFF) return 1
        val marker = u8(offset + 1)
        // SOS（压缩数据开始）/ EOI 之后不会再有 EXIF
        if (marker == 0xDA || marker == 0xD9) return 1
        val segmentLength = (u8(offset + 2) shl 8) or u8(offset + 3) // 含长度字段本身
        if (segmentLength < 2 || offset + 2 + segmentLength > length) return 1
        if (marker == 0xE1 && segmentLength >= 8 &&
            head.copyOfRange(offset + 4, offset + 10)
                .contentEquals(byteArrayOf('E'.code.toByte(), 'x'.code.toByte(), 'i'.code.toByte(),
                    'f'.code.toByte(), 0, 0))
        ) {
            return parseExifOrientation(head, offset + 10, offset + 2 + segmentLength)
        }
        offset += 2 + segmentLength
    }
    return 1
}

/** 解析 TIFF 头 + IFD0，取 Orientation；[start] 为 TIFF 头起点，[end] 为 APP1 段终点。 */
private fun parseExifOrientation(bytes: ByteArray, start: Int, end: Int): Int {
    if (start + 8 > end) return 1
    val littleEndian = when {
        bytes[start] == 'I'.code.toByte() && bytes[start + 1] == 'I'.code.toByte() -> true
        bytes[start] == 'M'.code.toByte() && bytes[start + 1] == 'M'.code.toByte() -> false
        else -> return 1
    }
    fun u16(offset: Int): Int {
        val b0 = bytes[offset].toInt() and 0xFF
        val b1 = bytes[offset + 1].toInt() and 0xFF
        return if (littleEndian) b0 or (b1 shl 8) else (b0 shl 8) or b1
    }
    fun u32(offset: Int): Long {
        var value = 0L
        for (i in 0..3) {
            val byte = bytes[if (littleEndian) offset + i else offset + 3 - i].toInt() and 0xFF
            value = value or (byte.toLong() shl (8 * i))
        }
        return value
    }
    if (u16(start + 2) != 42) return 1
    val ifdOffset = start + u32(start + 4)
    if (ifdOffset + 2 > end) return 1
    val entryCount = u16(ifdOffset.toInt())
    var entry = ifdOffset.toInt() + 2
    repeat(entryCount) {
        if (entry + 12 > end) return 1
        // Orientation：tag 0x0112、类型 SHORT(3)、数量 1，值就地存在 value 字段前两字节
        if (u16(entry) == 0x0112 && u16(entry + 2) == 3 && u32(entry + 4) == 1L) {
            return u16(entry + 8)
        }
        entry += 12
    }
    return 1
}
