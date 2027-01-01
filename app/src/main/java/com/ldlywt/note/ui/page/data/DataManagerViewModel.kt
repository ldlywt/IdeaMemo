package com.ldlywt.note.ui.page.data

import android.content.Context
import androidx.lifecycle.ViewModel
import com.ldlywt.note.App
import com.ldlywt.note.backup.S3BackupManager
import com.ldlywt.note.backup.SyncGate
import com.ldlywt.note.backup.SyncIdentityStore
import com.ldlywt.note.backup.SyncManager
import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.getAppName
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.backUpFileName
import com.ldlywt.note.utils.withIO
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject


@HiltViewModel
class DataManagerViewModel @Inject constructor(
    private val tagNoteRepo: TagNoteRepo,
    private val syncManager: SyncManager,
    private val s3BackupManager: S3BackupManager,
) : ViewModel() {

    // ---- S3 对象存储 ----

    suspend fun s3Test(
        endpoint: String, region: String, bucket: String,
        accessKey: String, secretKey: String, pathStyle: Boolean,
    ) = s3BackupManager.test(endpoint, region, bucket, accessKey, secretKey, pathStyle)

    suspend fun s3TestAndSave(
        endpoint: String, region: String, bucket: String, prefix: String,
        accessKey: String, secretKey: String, pathStyle: Boolean,
    ) = s3BackupManager.testAndSave(endpoint, region, bucket, prefix, accessKey, secretKey, pathStyle)

    suspend fun s3Sync(
        notes: List<NoteShowBean>? = null,
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
    ): Result<S3BackupManager.S3SyncResult> = s3BackupManager.syncIncremental(notes, onProgress, onStage)

    suspend fun s3RestoreCloud(
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
    ): Result<Int> = s3BackupManager.restoreIncremental(onProgress, onStage)

    suspend fun s3CloudStats(): S3BackupManager.S3CloudStats? = s3BackupManager.cloudStats()

    suspend fun s3ClearCloud(onProgress: (Float) -> Unit = {}): Boolean =
        s3BackupManager.clearCloud(onProgress)

    suspend fun restoreForWebdav(): List<DavData> = withIO {
        val dataList = syncManager.listAllFile(getAppName() + "/")
            .filterNotNull()
            .filter { it.name.endsWith(".zip") }
            .sortedByDescending { it.name }
        dataList
    }

    suspend fun downloadFileByPath(davData: DavData): String? = withIO {
        val fileName = davData.name
        val destFile = File(App.instance.filesDir, "backup/$fileName")
        destFile.parentFile?.mkdirs()
        val result = syncManager.downloadFileByPath(
            davData.path.substringAfterLast("/dav/"),
            destFile.parentFile!!.absolutePath
        )
        if (result != null) destFile.absolutePath else null
    }


    suspend fun exportToWebdav(
        context: Context,
        notes: List<NoteShowBean>,
        onProgress: (Float) -> Unit = {}
    ): String = SyncGate.mutex.withLock {
        // 手动备份与同步引擎共用互斥，不并发写同一 WebDAV 目录；
        // 手动包用唯一文件名，不覆盖同小时的旧手动备份，
        // 且引擎探针只认 IdeaMemoSync- 同步包，手动包不会被当远端新数据拉回
        withIO {
            val file = generateZipFile(context, backUpFileName, notes) { p ->
                onProgress(p * 0.7f)
            }
            onProgress(0.8f)
            val resultStr = syncManager.uploadFile(
                generateBackupFileName(), getAppName(), file, overwrite = false,
            )
            onProgress(1f)
            if (resultStr.startsWith("Success")) {
                file.delete()
            }
            resultStr
        }
    }

    fun generateBackupFileName(): String {
        val dateFormatter =
            java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")
        val currentTime = java.time.LocalDateTime.now()
        val deviceShort = runCatching {
            SyncIdentityStore(App.instance).deviceId().take(8)
        }.getOrDefault("device")
        return "IdeaMemoHtml${dateFormatter.format(currentTime)}-$deviceShort.zip"
    }

    private suspend fun generateZipFile(
        context: Context,
        fileName: String,
        notes: List<NoteShowBean>,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, fileName)
        // 流式导出到私有目录（调用方已持 SyncGate，Uri 版会重复加锁）
        file.outputStream().use { output ->
            BackUp.exportHtmlZip(
                notes, output, includeAttachments = true, onProgress = onProgress,
            )
        }
        file
    }


    suspend fun fixTag(onProgress: (Float) -> Unit = {}) = withContext(Dispatchers.IO) {
        val dataList: List<Note> = tagNoteRepo.queryAllNoteList()
        // 一次性重建：按正文重建关联 + 统一重算计数，避免逐条重复 count（原实现会卡住）
        tagNoteRepo.fixTagAll(dataList, onProgress)
    }
}
