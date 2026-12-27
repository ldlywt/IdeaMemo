package com.ldlywt.note.platform

import android.content.Context
import android.os.Environment
import android.util.Base64
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import okio.Path.Companion.toPath
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate

/**
 * Android 平台上下文持有者。App.onCreate 第一时间调用 [init]，
 * 之后 shared 的 DataStore / 目录 actual 才能工作。
 * 原代码靠 App.instance 单例，现收敛到 shared androidMain，
 * 避免 shared 反向依赖 :app 的 Application 类。
 */
object AndroidPlatform {
    lateinit var applicationContext: Context
        private set

    fun init(context: Context) {
        applicationContext = context.applicationContext
    }
}

actual fun todayDateString(): String = LocalDate.now().toString()

actual fun sha256Hex(data: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

actual fun platformBase64Encode(value: String): String =
    Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.DEFAULT)

actual fun platformBase64Decode(value: String): String =
    String(Base64.decode(value.toByteArray(Charsets.UTF_8), Base64.DEFAULT), Charsets.UTF_8)

actual fun createPreferencesDataStore(name: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = {
            // 与原 preferencesDataStore(name) 完全相同的文件位置：filesDir/datastore/<name>.preferences_pb
            File(AndroidPlatform.applicationContext.filesDir, "datastore/$name.preferences_pb")
                .absolutePath.toPath()
        }
    )

actual fun createHttpClient(
    connectTimeoutMs: Long,
    socketTimeoutMs: Long,
    requestTimeoutMs: Long,
): HttpClient = HttpClient(CIO) {
    install(HttpTimeout) {
        connectTimeoutMillis = connectTimeoutMs
        socketTimeoutMillis = socketTimeoutMs
        requestTimeoutMillis = requestTimeoutMs
    }
}

actual fun logInfo(tag: String, message: String) {
    Log.i(tag, message)
}

actual fun logWarn(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) Log.w(tag, message, throwable) else Log.w(tag, message)
}

actual fun logError(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
}

actual object PlatformDirs {
    private val context: Context get() = AndroidPlatform.applicationContext

    actual fun attachmentImageDir(dateDir: String): String {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "file/$dateDir").apply { mkdirs() }.absolutePath
    }

    actual fun attachmentAudioDir(): String {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        return File(base, "recordings").apply { mkdirs() }.absolutePath
    }

    actual fun importCacheDir(): String = context.cacheDir.apply { mkdirs() }.absolutePath

    actual fun deleteAttachmentFile(path: String) {
        if (path.isBlank()) return
        try {
            val file = File(path)
            if (!file.exists()) return
            val appDirs = listOfNotNull(
                context.getExternalFilesDir(null),
                context.filesDir,
                context.cacheDir,
            )
            val canonicalFile = file.canonicalFile
            if (appDirs.any { canonicalFile.startsWith(it.canonicalFile) }) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    actual fun clearAllAttachmentFiles() {
        try {
            val imageBase = context.getExternalFilesDir(null) ?: context.filesDir
            File(imageBase, "file").deleteRecursively()
            val audioBase = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            File(audioBase, "recordings").deleteRecursively()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
