package com.ldlywt.note.backup

import android.content.Context
import android.os.Environment
import com.ldlywt.note.backup.api.S3Client
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * S3 对象存储增量同步：每条笔记一个 JSON 对象（含标签、附件信息），
 * 只上传新增或修改的笔记；附件按 attachments/file/ 增量上传；
 * sync/index.json 记录 noteId -> updateTime 用于增量判断。
 * 另提供云端全量恢复、统计与清空。旧的 zip 备份对象不受影响，仍可本地导入恢复。
 */
@Singleton
class S3BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tagNoteRepo: TagNoteRepo,
) {

    private val json = Json { ignoreUnknownKeys = true }

    // ---- 客户端 ----

    /** 从偏好读取配置并构建客户端；配置不全返回 null。 */
    suspend fun currentClient(): S3Client? {
        val endpoint = SharedPreferencesUtils.s3Endpoint.first().trim()
        val bucket = SharedPreferencesUtils.s3Bucket.first().trim()
        val accessKey = SharedPreferencesUtils.s3AccessKey.first().trim()
        val secretKey = SharedPreferencesUtils.s3SecretKey.first().trim()
        if (endpoint.isBlank() || bucket.isBlank() || accessKey.isBlank() || secretKey.isBlank()) return null
        return S3Client(
            endpoint = endpoint,
            region = SharedPreferencesUtils.s3Region.first().trim(),
            bucket = bucket,
            accessKey = accessKey,
            secretKey = secretKey,
            pathStyle = SharedPreferencesUtils.s3PathStyle.first(),
        )
    }

    /** 仅测试连通性，不写入配置。 */
    suspend fun test(
        endpoint: String, region: String, bucket: String,
        accessKey: String, secretKey: String, pathStyle: Boolean,
    ) = withContext(Dispatchers.IO) {
        S3Client(endpoint.trim(), region.trim(), bucket.trim(),
            accessKey.trim(), secretKey.trim(), pathStyle)
            .testConnection()
    }

    suspend fun testAndSave(
        endpoint: String, region: String, bucket: String, prefix: String,
        accessKey: String, secretKey: String, pathStyle: Boolean,
    ) = withContext(Dispatchers.IO) {
        val client = S3Client(endpoint.trim(), region.trim(), bucket.trim(),
            accessKey.trim(), secretKey.trim(), pathStyle)
        client.testConnection()
        SharedPreferencesUtils.updateS3Config(
            endpoint.trim(), region.trim(), bucket.trim(), prefix.trim(),
            accessKey.trim(), secretKey.trim(), pathStyle
        )
    }

    /** 规范化路径前缀：去掉首尾 /，非空时补一个尾部 /。 */
    private suspend fun normalizedPrefix(): String =
        SharedPreferencesUtils.s3Prefix.first().trim().trim('/').let { if (it.isBlank()) "" else "$it/" }

    // ---- 增量同步 ----

    /**
     * 增量同步：与云端索引比对，只上传新增或修改的笔记（含标签），
     * 附件按文件名增量上传（只传桶里没有的）。返回本次上传的笔记数。
     */
    suspend fun syncIncremental(
        notes: List<NoteShowBean>? = null,
        onProgress: (Float) -> Unit = {},
    ): Result<Int> = withContext(Dispatchers.IO) {
        val client = currentClient()
            ?: return@withContext Result.failure(IOException("S3 not configured"))
        val prefix = normalizedPrefix()
        val noteList = notes ?: tagNoteRepo.queryAllNoteShowBeanList()
        try {
            // 1. 读取云端索引（不存在视为空）
            val indexKey = "${prefix}sync/index.json"
            val remoteIndex: S3SyncIndex = runCatching {
                json.decodeFromString<S3SyncIndex>(client.getObject(indexKey).decodeToString())
            }.getOrDefault(S3SyncIndex())

            // 2. 找出新增或修改的笔记（本地 updateTime 比云端索引新）
            val changed = noteList.filter { bean ->
                (remoteIndex.notes[bean.note.noteId.toString()] ?: 0L) < bean.note.updateTime
            }

            // 3. 附件增量：先取桶里已有附件 key，再收集待传附件
            val includeAttachments = SharedPreferencesUtils.s3BackupAttachments.first()
            val existingAttachments = if (includeAttachments) {
                runCatching {
                    client.listObjects("${prefix}attachments/file/").map { it.key }.toSet()
                }.getOrDefault(emptySet())
            } else {
                emptySet()
            }
            val attachmentEntries = if (includeAttachments) {
                collectAttachmentEntries(changed, prefix)
            } else {
                emptyList()
            }

            val total = (changed.size + attachmentEntries.size).coerceAtLeast(1)
            var done = 0

            // 4. 上传变更笔记 JSON（含标签、附件信息）
            changed.forEach { bean ->
                val dto = bean.toDto()
                client.putObject(
                    "${prefix}notes/${bean.note.noteId}.json",
                    json.encodeToString(S3NoteDto.serializer(), dto).toByteArray(Charsets.UTF_8)
                )
                done++
                onProgress(0.95f * done / total)
            }

            // 5. 上传缺失的附件文件
            attachmentEntries.forEach { (key, file) ->
                if (key !in existingAttachments) {
                    client.putObject(key, file)
                }
                done++
                onProgress(0.95f * done / total)
            }

            // 6. 合并并上传索引（本地较新才覆盖，保留远端更新的记录）
            val mergedNotes = remoteIndex.notes.toMutableMap()
            noteList.forEach { bean ->
                val id = bean.note.noteId.toString()
                if (bean.note.updateTime > (mergedNotes[id] ?: 0L)) {
                    mergedNotes[id] = bean.note.updateTime
                }
            }
            client.putObject(
                indexKey,
                json.encodeToString(
                    S3SyncIndex.serializer(),
                    S3SyncIndex(updatedAt = System.currentTimeMillis(), notes = mergedNotes)
                ).toByteArray(Charsets.UTF_8)
            )
            onProgress(1f)
            Result.success(changed.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** 收集笔记的附件：key 与恢复时的存放结构一致 attachments/file/{date}/{noteId}/{fileName}。 */
    private fun collectAttachmentEntries(
        notes: List<NoteShowBean>,
        prefix: String,
    ): List<Pair<String, File>> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val result = mutableListOf<Pair<String, File>>()
        notes.forEach { bean ->
            val dateDir = dateFmt.format(Date(bean.note.createTime))
            bean.note.attachments
                .filter { it.type == Attachment.Type.IMAGE || it.type == Attachment.Type.AUDIO }
                .forEach { attachment ->
                    val file = File(attachment.path)
                    if (file.exists()) {
                        result.add("${prefix}attachments/file/$dateDir/${bean.note.noteId}/${file.name}" to file)
                    }
                }
        }
        return result
    }

    private fun NoteShowBean.toDto(): S3NoteDto = S3NoteDto(
        noteId = note.noteId,
        title = note.noteTitle,
        content = note.content,
        locationInfo = note.locationInfo,
        weatherInfo = note.weatherInfo,
        city = note.city,
        createTime = note.createTime,
        updateTime = note.updateTime,
        isCollected = note.isCollected,
        parentNoteId = note.parentNoteId,
        attachments = note.attachments
            .filter { it.type == Attachment.Type.IMAGE || it.type == Attachment.Type.AUDIO }
            .map { S3AttachmentDto(type = it.type.name, fileName = File(it.path).name, description = it.description) },
        tags = tagList.map { it.tag },
    )

    // ---- 恢复 ----

    /**
     * 从云端全量恢复：逐条下载 notes 目录下的 JSON 快照，与本地按 updateTime 合并 ——
     * 本地不存在或远端较新时覆盖入库；本地较新的不动。返回导入条数（0 表示云端无数据）。
     */
    suspend fun restoreIncremental(onProgress: (Float) -> Unit = {}): Result<Int> =
        withContext(Dispatchers.IO) {
            val client = currentClient()
                ?: return@withContext Result.failure(IOException("S3 not configured"))
            val prefix = normalizedPrefix()
            try {
                val noteObjects = client.listObjects("${prefix}notes/")
                    .filter { it.key.endsWith(".json") && it.size > 0 }
                if (noteObjects.isEmpty()) return@withContext Result.success(0)

                val total = noteObjects.size
                var imported = 0
                noteObjects.forEachIndexed { index, info ->
                    try {
                        val dto = json.decodeFromString<S3NoteDto>(
                            client.getObject(info.key).decodeToString()
                        )
                        val local = tagNoteRepo.getNoteShowBeanById(dto.noteId)
                        if (local == null || local.note.updateTime < dto.updateTime) {
                            val note = downloadNoteAttachments(dto, prefix, client)
                            tagNoteRepo.insertWithExplicitTags(
                                note,
                                dto.tags.filter { it.isNotBlank() }.map { Tag(tag = it.trim()) }
                            )
                            imported++
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    onProgress((index + 1f) / total)
                }
                Result.success(imported)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** 下载该笔记的全部附件并落到本地标准位置，返回可直接入库的 Note。 */
    private fun downloadNoteAttachments(dto: S3NoteDto, prefix: String, client: S3Client): Note {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val dateDir = dateFmt.format(Date(dto.createTime))
        val attachments = mutableListOf<Attachment>()
        dto.attachments.forEach { a ->
            val type = runCatching { Attachment.Type.valueOf(a.type) }
                .getOrDefault(Attachment.Type.GENERIC)
            val key = "${prefix}attachments/file/$dateDir/${dto.noteId}/${a.fileName}"
            val bytes = runCatching { client.getObject(key) }.getOrNull() ?: return@forEach
            val dest = attachmentDestFile(type, dateDir, a.fileName)
            dest.parentFile?.mkdirs()
            dest.writeBytes(bytes)
            attachments.add(
                Attachment(
                    type = type,
                    path = dest.absolutePath,
                    fileName = dest.name,
                    description = a.description.ifBlank { dest.name },
                )
            )
        }
        return Note(
            noteId = dto.noteId,
            noteTitle = dto.title,
            content = dto.content,
            locationInfo = dto.locationInfo,
            weatherInfo = dto.weatherInfo,
            city = dto.city,
            createTime = dto.createTime,
            updateTime = dto.updateTime,
            isCollected = dto.isCollected,
            parentNoteId = dto.parentNoteId,
            attachments = attachments,
        )
    }

    /** 附件落盘位置：图片/视频按 zip 导入惯例放 file/{date}/，录音放 recordings/，与本地生成路径一致。 */
    private fun attachmentDestFile(type: Attachment.Type, dateDir: String, fileName: String): File {
        return if (type == Attachment.Type.AUDIO) {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            val dir = File(base, "recordings").apply { mkdirs() }
            var dest = File(dir, fileName)
            if (dest.exists()) {
                dest = File(dir, "${System.currentTimeMillis()}_$fileName")
            }
            dest
        } else {
            val base = context.getExternalFilesDir(null) ?: context.filesDir
            File(File(base, "file/$dateDir").apply { mkdirs() }, fileName)
        }
    }

    // ---- 云端数据管理 ----

    data class S3CloudStats(val noteCount: Int, val attachmentCount: Int, val totalBytes: Long)

    /** 云端数据统计：笔记数、附件数、占用空间。未配置或查询失败返回 null。 */
    suspend fun cloudStats(): S3CloudStats? = withContext(Dispatchers.IO) {
        val client = currentClient() ?: return@withContext null
        val prefix = normalizedPrefix()
        val all = runCatching { client.listObjects(prefix) }.getOrDefault(emptyList())
        S3CloudStats(
            noteCount = all.count { it.key.startsWith("${prefix}notes/") && it.key.endsWith(".json") },
            attachmentCount = all.count { it.key.startsWith("${prefix}attachments/") },
            totalBytes = all.sumOf { it.size },
        )
    }

    /** 清空云端全部数据（笔记、附件、索引及遗留的 zip）。本地数据不受影响。 */
    suspend fun clearCloud(onProgress: (Float) -> Unit = {}): Boolean = withContext(Dispatchers.IO) {
        val client = currentClient() ?: return@withContext false
        val prefix = normalizedPrefix()
        val all = runCatching { client.listObjects(prefix) }.getOrDefault(emptyList())
        if (all.isEmpty()) return@withContext true
        var ok = true
        all.forEachIndexed { index, info ->
            val deleted = runCatching {
                client.deleteObject(info.key)
                true
            }.getOrDefault(false)
            if (!deleted) ok = false
            onProgress((index + 1f) / all.size)
        }
        ok
    }

    // ---- 自动同步 ----

    /**
     * 退出时的自动同步入口：开关开启、配置有效且未达每日上限时执行一次增量同步。
     * notes 为空时自行从数据库查询。静默执行，失败不打扰用户。
     */
    suspend fun autoBackupOnExit(notes: List<NoteShowBean>? = null) = withContext(Dispatchers.IO) {
        runCatching {
            if (!SharedPreferencesUtils.s3AutoBackup.first()) return@withContext false
            val limit = SharedPreferencesUtils.s3DailyLimit.first()
            if (limit >= 0) {
                val used = SharedPreferencesUtils.s3AutoBackupCountToday()
                if (used >= limit) return@withContext false
            }
            val noteList = notes ?: tagNoteRepo.queryAllNoteShowBeanList()
            val result = syncIncremental(noteList)
            if (result.isSuccess) {
                SharedPreferencesUtils.recordS3AutoBackup()
            }
            result.isSuccess
        }.getOrDefault(false)
    }
}
