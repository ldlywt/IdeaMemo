package com.ldlywt.note.ui.page.data

import androidx.lifecycle.ViewModel
import com.ldlywt.note.platform.PlatformDirs
import com.ldlywt.note.backup.S3BackupManager
import com.ldlywt.note.backup.SyncManager
import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.backUpFileName
import com.ldlywt.note.utils.withIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File


class DataManagerViewModel constructor(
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
        val dataList = syncManager.listAllFile("IdeaMemo/")
            .filterNotNull()
            .filter { it.name.endsWith(".zip") }
            .sortedByDescending { it.name }
        dataList
    }

    suspend fun downloadFileByPath(davData: DavData): String? = withIO {
        val fileName = davData.name
        val destFile = File(PlatformDirs.importCacheDir(), "backup/$fileName")
        destFile.parentFile?.mkdirs()
        val result = syncManager.downloadFileByPath(
            davData.path.substringAfterLast("/dav/"),
            destFile.parentFile!!.absolutePath
        )
        if (result != null) destFile.absolutePath else null
    }


    suspend fun exportToWebdav(
        notes: List<NoteShowBean>,
        onProgress: (Float) -> Unit = {}
    ): String = withIO {
        val file = generateZipFile(backUpFileName, notes) { p ->
            onProgress(p * 0.7f)
        }
        onProgress(0.8f)
        // 2. 上传到 WebDAV
        val resultStr = syncManager.uploadFile(generateBackupFileName(), "IdeaMemo", file)
        onProgress(1f)
        // 3. 上传成功或失败后，可以根据需要决定是否删除私有目录文件
        // 这里的逻辑是保留在私有目录，或者你可以选择删除
        if (resultStr.startsWith("Success")) {
            file.delete()
        }
        resultStr
    }

    fun generateBackupFileName(): String {
        val dateFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHH")
        val currentTime = java.time.LocalDateTime.now()
        return "IdeaMemoHtml${dateFormatter.format(currentTime)}.zip"
    }

    private suspend fun generateZipFile(
        fileName: String,
        notes: List<NoteShowBean>,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        val file = File(PlatformDirs.importCacheDir(), fileName)
        // 1. 先导出到私有目录（两端共用流签名，格式不变）
        BackUp.exportHtmlZip(notes, file.outputStream(), includeAttachments = true, onProgress = onProgress)
        file
    }


    suspend fun fixTag(onProgress: (Float) -> Unit = {}) = withContext(Dispatchers.IO) {
        val dataList: List<Note> = tagNoteRepo.queryAllNoteList()
        // 一次性重建：按正文重建关联 + 统一重算计数，避免逐条重复 count（原实现会卡住）
        tagNoteRepo.fixTagAll(dataList, onProgress)
    }

    /** 清空本地数据库（桌面端「清除数据库」）：删除全部笔记/标签/评论/提醒与附件文件。 */
    suspend fun clearDatabase() = withContext(Dispatchers.IO) {
        tagNoteRepo.clearDatabase()
    }
}
