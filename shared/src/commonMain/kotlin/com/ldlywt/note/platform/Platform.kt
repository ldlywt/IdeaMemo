package com.ldlywt.note.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import io.ktor.client.HttpClient

/**
 * 阶段 2 平台抽象：commonMain 业务层只依赖这里的 expect 声明，
 * Android 专有实现隔离在 androidMain，桌面实现隔离在 jvmMain。
 * 两端均为 JVM，但 commonMain 不能直接引用 java.* / android.*。
 */

/** 本地日期 yyyy-MM-dd（S3 每日自动备份计数用，与原 java.time.LocalDate.now() 一致）。 */
expect fun todayDateString(): String

/** SHA-256 十六进制（AI 会话内缓存签名用）。 */
expect fun sha256Hex(data: ByteArray): String

/**
 * Base64 编解码（DefaultEncryption 用）。
 * Android actual 保持原 android.util.Base64.DEFAULT 行为；
 * 桌面 actual 用 java.util.Base64 MIME（同为 76 列换行 + padding），
 * 两端解码器都容忍空白，历史编码可互读。
 */
expect fun platformBase64Encode(value: String): String
expect fun platformBase64Decode(value: String): String

/**
 * 创建 Preferences DataStore（KMP 版 datastore-preferences-core）。
 * [name] 为不带扩展名的存储名，文件名为 "$name.preferences_pb"，
 * 与原 Android preferencesDataStore(name) 的落盘路径完全一致，老数据原地打开。
 * 同一 name 在进程内只能创建一个实例，调用方均为单例 object。
 */
expect fun createPreferencesDataStore(name: String): DataStore<Preferences>

/**
 * 创建 Ktor HttpClient（两端均用 CIO 引擎）。
 * 超时语义对齐原 OkHttp 配置：连接 / socket 读 / 整请求。
 */
expect fun createHttpClient(
    connectTimeoutMs: Long,
    socketTimeoutMs: Long,
    requestTimeoutMs: Long,
): HttpClient

expect fun logInfo(tag: String, message: String)
expect fun logWarn(tag: String, message: String, throwable: Throwable? = null)
expect fun logError(tag: String, message: String, throwable: Throwable? = null)

/**
 * 附件与缓存目录。路径布局与 Android 线上版一致：
 * 图片/视频在 file/{yyyy-MM-dd}/，录音在 recordings/，
 * 这样 ZIP / S3 / WebDAV 备份格式双端互通。
 */
expect object PlatformDirs {
    /** 图片/视频附件目录（已确保存在），返回绝对路径。 */
    fun attachmentImageDir(dateDir: String): String

    /** 录音附件目录（已确保存在），返回绝对路径。 */
    fun attachmentAudioDir(): String

    /** 导入解压等临时文件目录（已确保存在），返回绝对路径。 */
    fun importCacheDir(): String

    /**
     * 删除附件文件。只允许删除应用数据目录下的文件，
     * 避免误删用户外部文件（与原 Android deleteAttachmentFile 语义一致）。
     */
    fun deleteAttachmentFile(path: String)

    /**
     * 删除应用附件目录内的全部文件（图片/视频与录音，目录随用随建）。
     * 仅用于清空数据库时同步清理附件，避免留下孤儿文件。
     */
    fun clearAllAttachmentFiles()
}
