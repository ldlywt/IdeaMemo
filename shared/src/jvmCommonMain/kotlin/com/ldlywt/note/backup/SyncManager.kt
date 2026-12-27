package com.ldlywt.note.backup

import com.ldlywt.note.backup.api.OnSyncResultListener
import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.platform.logInfo
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.thegrizzlylabs.sardineandroid.DavResource
import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine
import com.thegrizzlylabs.sardineandroid.impl.SardineException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * WebDAV 同步（sardine 客户端）。阶段 2 迁入 shared jvmCommon，
 * Android 与桌面共用同一份实现与远端文件布局，格式不变。
 * 平台差异只有两处文案/提示，经构造参数注入：
 * [successMessage] Android 读 strings.xml，[onError] Android 弹 Toast。
 */
class SyncManager(
    private val successMessage: () -> String = { "Webdav配置成功" },
    private val onError: (String) -> Unit = {},
) {

    /** 规范化服务地址：去空白、保证以 `/` 结尾，避免拼出 `.../davIdeaMemo`。 */
    private fun normalizeBaseUrl(url: String?): String {
        val trimmed = url.orEmpty().trim().ifBlank { DEFAULT_DAV_URL }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    /**
     * 401 多是账号/密码不对（坚果云必须填第三方「应用密码」而非登录密码），
     * 403 多是服务端拒绝（如请求频率受限）；其余保留原始错误便于排查。
     */
    private fun friendlyError(e: Throwable): String = when {
        e is SardineException && e.statusCode == 401 -> Res.string.webdav_auth_failed.str
        e is SardineException && e.statusCode == 403 -> Res.string.webdav_forbidden.str
        else -> e.message ?: e.toString()
    }

    private suspend fun getSardine(): OkHttpSardine {
        val userName = SharedPreferencesUtils.davUserName.first().orEmpty().trim()
        val password = SharedPreferencesUtils.davPassword.first().orEmpty().trim()
        if (userName.isBlank() || password.isBlank()) {
            throw IOException(Res.string.webdav_cred_missing.str)
        }
        val sardine = OkHttpSardine()
        sardine.setCredentials(userName, password, true)
        return sardine
    }

    private fun ensureDirectoryExists(sardine: OkHttpSardine, dirUrl: String) {
        if (!sardine.exists(dirUrl)) {
            sardine.createDirectory(dirUrl)
        }
    }

    suspend fun uploadFile(fileName: String?, fileDir: String, localFile: File?): String = withContext(Dispatchers.IO) {

        try {
            val sardine = getSardine()
            val serverUrl = normalizeBaseUrl(SharedPreferencesUtils.davServerUrl.first())
            ensureDirectoryExists(sardine, serverUrl + fileDir)
            val url = "$serverUrl$fileDir/$fileName"
            if (sardine.exists(url)) {
                sardine.delete(url)
            }
            sardine.put(url, localFile, "application/x-www-form-urlencoded")
            "Success：$fileDir/$fileName"
        } catch (e: IOException) {
            e.printStackTrace()
            friendlyError(e)
        }
    }

    /**
     * 只测试连通性与凭据，不写入也不清除任何配置。
     * 桌面首次同步引导的「测试连接」走这里：填错时不会把已有配置清掉，
     * 测试通过后再由调用方决定是否保存（与 S3 的 test/testAndSave 对齐）。
     */
    suspend fun testConnection(url: String, account: String, pwd: String): Pair<Boolean, String> =
        withContext(Dispatchers.IO) {
            val normalizedUrl = normalizeBaseUrl(url)
            val userName = account.trim()
            val password = pwd.trim()
            if (userName.isBlank() || password.isBlank()) {
                return@withContext Pair(false, Res.string.webdav_cred_missing.str)
            }
            val sardine = OkHttpSardine()
            sardine.setCredentials(userName, password, true)
            try {
                sardine.exists(normalizedUrl)
                Pair(true, successMessage())
            } catch (e: Exception) {
                e.printStackTrace()
                Pair(false, friendlyError(e))
            }
        }

    suspend fun checkConnection(url: String, account: String, pwd: String): Pair<Boolean, String> {
        val result = testConnection(url, account, pwd)
        return if (result.first) {
            SharedPreferencesUtils.updateDavServerUrl(normalizeBaseUrl(url))
            SharedPreferencesUtils.updateDavUserName(account.trim())
            SharedPreferencesUtils.updateDavPassword(pwd.trim())
            SharedPreferencesUtils.updateDavLoginSuccess(true)
            result
        } else {
            SharedPreferencesUtils.clearDavConfig()
            result
        }
    }

    suspend fun uploadString(fileName: String?, fileLoc: String?, content: String?, listener: OnSyncResultListener?) = withContext(Dispatchers.IO) {

        try {
            val sardine = getSardine()
            val davServerUrl = normalizeBaseUrl(SharedPreferencesUtils.davServerUrl.first())
            ensureDirectoryExists(sardine, davServerUrl + fileLoc)
            val data = content!!.toByteArray()
            sardine.put("$davServerUrl$fileLoc/$fileName", data)
            listener!!.onSuccess("$fileLoc/$fileName,上传成功")
        } catch (e: IOException) {
            e.printStackTrace()
            listener!!.onError("出错了${friendlyError(e)}")
        }
    }

    suspend fun downloadFileByPath(webPath: String, localDir: String): String? = withContext(Dispatchers.IO) {
        try {
            val davServerUrl = normalizeBaseUrl(SharedPreferencesUtils.davServerUrl.first())
            val sardine = getSardine()
            val fileName = webPath.substringAfterLast("/")
            val localPath = File(localDir, fileName).path
            logInfo("wutao", "downloadFileByPath: $davServerUrl$webPath")
            sardine.get(davServerUrl + webPath).use { inputStream ->
                FileOutputStream(localPath).use { outputStream ->
                    val buffer = ByteArray(1024)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        outputStream.flush()
                    }
                }
            }
            localPath
        } catch (e: Exception) {
            onError(friendlyError(e))
            e.printStackTrace()
            null
        }
    }


    suspend fun downloadString(fileName: String?, fileLoc: String?, listener: OnSyncResultListener?) = withContext(Dispatchers.IO) {
        try {
            val davServerUrl = normalizeBaseUrl(SharedPreferencesUtils.davServerUrl.first())
            val sardine = getSardine()
            val inputStream = sardine["$davServerUrl$fileLoc/$fileName"]
            //设置输入缓冲区
            val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8)) // 实例化输入流，并获取网页代
            var s: String? // 依次循环，至到读的值为空
            val sb = StringBuilder()
            while ((reader.readLine().also { s = it }) != null) {
                sb.append(s)
            }
            reader.close()
            inputStream.close()
            val str = sb.toString()
            listener!!.onSuccess(str)
        } catch (e: IOException) {
            e.printStackTrace()
            listener!!.onError("出错了,${friendlyError(e)}")
        }

    }

    suspend fun listAllFile(dir: String?): List<DavData?> = withContext(Dispatchers.IO) {

        try {
            val davServerUrl = normalizeBaseUrl(SharedPreferencesUtils.davServerUrl.first())
            val sardine = getSardine()
            val resources = sardine.list(davServerUrl + dir) //如果是目录一定别忘记在后面加上一个斜杠
            val davData: MutableList<DavData> = ArrayList()
            for (i: DavResource in resources) {
                davData.add(DavData(i))
            }
            davData
        } catch (e: Exception) {
            e.printStackTrace()
            onError(friendlyError(e))
            emptyList()
        }
    }

    suspend fun deleteFile(fileDir: String?, listener: OnSyncResultListener?) = withContext(Dispatchers.IO) {
        try {
            val davServerUrl = normalizeBaseUrl(SharedPreferencesUtils.davServerUrl.first())
            val sardine = getSardine()
            sardine.delete(davServerUrl + fileDir)
            listener!!.onSuccess("删除成功！")
        } catch (e: IOException) {
            e.printStackTrace()
            listener!!.onError("出错了,${friendlyError(e)}")
        }

    }

    companion object {
        const val DEFAULT_DAV_URL = "https://dav.jianguoyun.com/dav/"
    }
}
