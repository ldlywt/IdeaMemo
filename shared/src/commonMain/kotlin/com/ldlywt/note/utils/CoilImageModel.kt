package com.ldlywt.note.utils

/**
 * 把附件本地路径转成 Coil 3 能正确解析的 model。
 *
 * Coil 3 把 String model 按 URI 解析：Android 的 "/storage/..." 无 scheme
 * 会被当作文件路径，但 Windows 的 "C:\Users\..." 会把盘符当 scheme
 * （或丢掉盘符），桌面端图片加载不到。本地绝对路径统一转成 file:// URI；
 * 已有 scheme 的（http/https/content/file/data 等）原样返回。
 * 路径中的 %、空格、#、? 做百分号编码，Coil 解析时会对 path 解码。
 */
fun coilImageModel(path: String?): String? {
    if (path.isNullOrBlank()) return path
    if (path.contains("://") ||
        path.startsWith("data:") ||
        path.startsWith("content:") ||
        path.startsWith("file:") ||
        path.startsWith("android.resource:")
    ) {
        return path
    }
    val normalized = path.replace('\\', '/')
    val isWindowsAbsolute = normalized.length >= 3 &&
        normalized[0].isLetter() && normalized[1] == ':' && normalized[2] == '/'
    if (!isWindowsAbsolute && !normalized.startsWith("/")) {
        // 相对路径保持原样，Coil 按相对文件处理。
        return path
    }
    val encoded = normalized
        .replace("%", "%25")
        .replace(" ", "%20")
        .replace("#", "%23")
        .replace("?", "%3F")
    return if (isWindowsAbsolute) "file:///$encoded" else "file://$encoded"
}
