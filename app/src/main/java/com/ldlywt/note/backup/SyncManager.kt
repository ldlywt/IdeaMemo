package com.ldlywt.note.backup

import android.content.Context
import android.util.Log
import androidx.lifecycle.asLiveData
import com.ldlywt.note.R
import com.ldlywt.note.backup.api.OnSyncResultListener
import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.toast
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

class SyncManager(
    private val context: Context,
) {

    private suspend fun getSardine(): OkHttpSardine {
        val sardine = OkHttpSardine()
        sardine.setCredentials(SharedPreferencesUtils.davUserName.first(), SharedPreferencesUtils.davPassword.first(), true)
        return sardine
    }

    private fun ensureDirectoryExists(sardine: OkHttpSardine, dirUrl: String) {
        if (!sardine.exists(dirUrl)) {
            sardine.createDirectory(dirUrl)
        }
    }

    /**
     * 上传文件。[overwrite]=false 时同名已存在直接报错不删除，
     * 同步包用唯一文件名（毫秒+设备 id+随机后缀）走此路，
     * 两台设备同秒推送不再先删后传互相覆盖。
     */
    suspend fun uploadFile(
        fileName: String?,
        fileDir: String,
        localFile: File?,
        overwrite: Boolean = true,
    ): String = withContext(Dispatchers.IO) {
        try {
            val sardine = getSardine()
            val serverUrl = SharedPreferencesUtils.davServerUrl.first()
            ensureDirectoryExists(sardine, serverUrl + fileDir)
            val url = "$serverUrl$fileDir/$fileName"
            if (sardine.exists(url)) {
                if (!overwrite) {
                    return@withContext "Already exists: $fileDir/$fileName"
                }
                sardine.delete(url)
            }
            sardine.put(url, localFile, "application/x-www-form-urlencoded")
            "Success：$fileDir/$fileName"
        } catch (e: IOException) {
            e.printStackTrace()
            e.message.toString()
        }
    }

    /** 上传小文件字节（同步清单 manifest 用），失败抛异常由调用方处理。 */
    suspend fun uploadBytes(fileName: String, fileDir: String, data: ByteArray) =
        withContext(Dispatchers.IO) {
            val sardine = getSardine()
            val serverUrl = SharedPreferencesUtils.davServerUrl.first()
            ensureDirectoryExists(sardine, serverUrl + fileDir)
            sardine.put("$serverUrl$fileDir/$fileName", data)
        }

    /** 删除远端文件（同步包保留清理用），失败抛异常由调用方降级。 */
    suspend fun deleteFileByPath(webPath: String) = withContext(Dispatchers.IO) {
        val sardine = getSardine()
        val serverUrl = SharedPreferencesUtils.davServerUrl.first()
        sardine.delete(serverUrl + webPath)
    }

    suspend fun checkConnection(url: String, account: String, pwd: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val sardine = OkHttpSardine()
        sardine.setCredentials(account, pwd, true)
        return@withContext try {
            sardine.exists(url)
            SharedPreferencesUtils.updateDavServerUrl(url)
            SharedPreferencesUtils.updateDavUserName(account)
            SharedPreferencesUtils.updateDavPassword(pwd)
            SharedPreferencesUtils.updateDavLoginSuccess(true)
            Pair(true, context.getString(R.string.webdav_config_success))
        } catch (e: SardineException) {
            e.printStackTrace()
            SharedPreferencesUtils.clearDavConfig()
            Pair(false, e.message.toString())
        }
    }

    suspend fun uploadString(fileName: String?, fileLoc: String?, content: String?, listener: OnSyncResultListener?) = withContext(Dispatchers.IO) {

        try {
            val sardine = getSardine()
            val davServerUrl = SharedPreferencesUtils.davServerUrl.first()
            ensureDirectoryExists(sardine, davServerUrl + fileLoc)
            val data = content!!.toByteArray()
            sardine.put("$davServerUrl$fileLoc/$fileName", data)
            listener!!.onSuccess("$fileLoc/$fileName,上传成功")
        } catch (e: IOException) {
            e.printStackTrace()
            listener!!.onError("出错了$e")
        }
    }

    /**
     * 下载 WebDAV 文件到本地目录。[quiet] 为双端同步引擎专用：失败只返回 null
     * 不弹 toast，由引擎统一置失败状态（自动同步不应在后台弹提示）。
     */
    suspend fun downloadFileByPath(
        webPath: String,
        localDir: String,
        quiet: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        try {

            val davServerUrl = SharedPreferencesUtils.davServerUrl.first()
            val sardine = getSardine()
            val fileName = webPath.substringAfterLast("/")
            val localPath = File(localDir, fileName).path
            Log.i("wutao", "downloadFileByPath: $davServerUrl$webPath")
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
            if (!quiet) toast(e.message.toString())
            e.printStackTrace()
            null
        }
    }


    suspend fun downloadString(fileName: String?, fileLoc: String?, listener: OnSyncResultListener?) = withContext(Dispatchers.IO) {
        try {
            val davServerUrl = SharedPreferencesUtils.davServerUrl.first()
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
            listener!!.onError("出错了,$e")
        }

    }

    suspend fun listAllFile(dir: String?): List<DavData?> = withContext(Dispatchers.IO) {

        try {
            val davServerUrl = SharedPreferencesUtils.davServerUrl.first()
            val sardine = getSardine()
            val resources = sardine.list(davServerUrl + dir) //如果是目录一定别忘记在后面加上一个斜杠
            val davData: MutableList<DavData> = ArrayList()
            for (i: DavResource in resources) {
                davData.add(DavData(i))
            }
            davData
        } catch (e: Exception) {
            e.printStackTrace()
            toast(e.message.toString())
            emptyList()
        }
    }

    /**
     * 列目录的严格版（双端同步引擎探远端版本用）：失败向上抛、不弹 toast，
     * 引擎据此区分「云端为空」与「连不上」，避免网络错误时误判为空并推送覆盖。
     * 目录不存在（404）视为空目录返回空表——首次同步时 IdeaMemo/ 还没建。
     */
    suspend fun listAllFileStrict(dir: String): List<DavData> = withContext(Dispatchers.IO) {
        val davServerUrl = SharedPreferencesUtils.davServerUrl.first()
        val sardine = getSardine()
        try {
            sardine.list(davServerUrl + dir).map { DavData(it) }
        } catch (e: SardineException) {
            if (e.statusCode == 404) emptyList() else throw e
        }
    }

    suspend fun deleteFile(fileDir: String?, listener: OnSyncResultListener?) = withContext(Dispatchers.IO) {
        try {
            val davServerUrl = SharedPreferencesUtils.davServerUrl.asLiveData().value
            val sardine = getSardine()
            sardine.delete(davServerUrl + fileDir)
            listener!!.onSuccess("删除成功！")
        } catch (e: IOException) {
            e.printStackTrace()
            listener!!.onError("出错了,$e")
        }

    }
}