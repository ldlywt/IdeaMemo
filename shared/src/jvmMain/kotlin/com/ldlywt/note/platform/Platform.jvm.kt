package com.ldlywt.note.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.ldlywt.note.db.desktopDataDir
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import okio.Path.Companion.toPath
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.util.Base64

actual fun todayDateString(): String = LocalDate.now().toString()

actual fun sha256Hex(data: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

actual fun platformBase64Encode(value: String): String =
    Base64.getMimeEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))

actual fun platformBase64Decode(value: String): String =
    String(Base64.getMimeDecoder().decode(value.toByteArray(Charsets.UTF_8)), Charsets.UTF_8)

actual fun createPreferencesDataStore(name: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = {
            File(desktopDataDir(), "datastore/$name.preferences_pb")
                .apply { parentFile?.mkdirs() }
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
    println("I/$tag: $message")
}

actual fun logWarn(tag: String, message: String, throwable: Throwable?) {
    System.err.println("W/$tag: $message")
    throwable?.printStackTrace()
}

actual fun logError(tag: String, message: String, throwable: Throwable?) {
    System.err.println("E/$tag: $message")
    throwable?.printStackTrace()
}

actual object PlatformDirs {
    actual fun attachmentImageDir(dateDir: String): String =
        File(desktopDataDir(), "file/$dateDir").apply { mkdirs() }.absolutePath

    actual fun attachmentAudioDir(): String =
        File(desktopDataDir(), "recordings").apply { mkdirs() }.absolutePath

    actual fun importCacheDir(): String =
        File(desktopDataDir(), "cache").apply { mkdirs() }.absolutePath

    actual fun deleteAttachmentFile(path: String) {
        if (path.isBlank()) return
        try {
            val file = File(path)
            if (!file.exists()) return
            if (file.canonicalFile.startsWith(desktopDataDir().canonicalFile)) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    actual fun clearAllAttachmentFiles() {
        try {
            // 只删应用数据目录下的附件子目录，不碰数据库/偏好文件
            File(desktopDataDir(), "file").deleteRecursively()
            File(desktopDataDir(), "recordings").deleteRecursively()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
