package com.ldlywt.note.backup

import android.content.Context
import android.os.Environment
import android.util.Log
import com.ldlywt.note.R
import com.ldlywt.note.backup.api.S3Client
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * S3 对象存储增量同步：每条笔记一个 JSON 对象（含标签、附件信息），
 * 只上传新增或修改的笔记；附件按对象 key 增量上传（云端缺失或本地文件变更才传）；
 * sync/index.json 记录 noteId -> updateTime 与附件指纹，避免重复扫描几百 MB 文件。
 *
 * 针对大数据量（1000+ 笔记、几百 MB 附件）的设计：
 * - 一次 ListObjectsV2 拿全量清单，绝不对单个附件发存在性探测请求
 * - 上传 / 下载全程 6 路并发 + 流式传输，不把整份附件读进内存
 * - 索引里记录附件 lastModified + 云端 size 比对，未变更附件零读取跳过
 * - 恢复时附件下载独立于笔记粒度，按文件级并发，进度按阶段真实反映
 */
@Singleton
class S3BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tagNoteRepo: TagNoteRepo,
) {

    private val json = Json { ignoreUnknownKeys = true }

    data class S3SyncResult(
        val noteCount: Int,
        val attachmentCount: Int,
        val missingAttachmentCount: Int = 0,
    )

    data class S3CloudStats(val noteCount: Int, val attachmentCount: Int, val totalBytes: Long)

    private data class AttachmentTask(
        val key: String,
        val dest: File,
        val remoteSize: Long,
    )

    /** 进度上报节流：避免 1000+ 条任务每条都切主线程。 */
    private class ThrottledProgress(private val emit: (Float) -> Unit) {
        private val lastReportAt = AtomicLong(0L)
        private var lastValue = 0f

        suspend fun report(value: Float, force: Boolean = false) {
            val now = System.currentTimeMillis()
            val enoughDelta = value - lastValue >= 0.01f || value >= 1f
            if (!force && (!enoughDelta || now - lastReportAt.get() < 150L)) return
            synchronized(this) {
                if (value < lastValue) return
                lastValue = value
                lastReportAt.set(now)
            }
            withContext(Dispatchers.Main) { emit(value) }
        }
    }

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

    /** 在主线程回调当前阶段文案，供 loading 弹框展示。 */
    private suspend fun reportStage(onStage: (String) -> Unit, text: String) =
        withContext(Dispatchers.Main) { onStage(text) }

    // ---- 增量同步 ----

    /**
     * 增量同步：与云端索引比对，只上传新增或修改的笔记（含标签），
     * 附件扫描全部本地笔记以补传旧笔记漏传的文件，指纹一致则零读取跳过。
     */
    suspend fun syncIncremental(
        notes: List<NoteShowBean>? = null,
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
    ): Result<S3SyncResult> = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        reportStage(onStage, context.getString(R.string.s3_stage_preparing))
        val client = currentClient()
            ?: return@withContext Result.failure(IOException("S3 not configured"))
        val prefix = normalizedPrefix()
        val noteList = notes ?: tagNoteRepo.queryAllNoteShowBeanList()
        val progress = ThrottledProgress(onProgress)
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

            // 3. 附件增量：一次列目录拿云端清单，本地扫描并与指纹比对
            val includeAttachments = SharedPreferencesUtils.s3BackupAttachments.first()
            val pendingAttachments = mutableListOf<Pair<String, File>>()
            val attachmentFingerprints = remoteIndex.attachments.toMutableMap()
            var missingAttachments = 0
            var totalAttachments = 0
            if (includeAttachments) {
                val remoteSizes = runCatching {
                    client.listObjects("${prefix}attachments/file/").associate { it.key to it.size }
                }.getOrDefault(emptyMap())
                val collected = collectAttachmentEntries(noteList, prefix)
                missingAttachments = collected.second
                val entries = collected.first.distinctBy { it.first }
                totalAttachments = entries.size
                // 兼容旧版无附件指纹的索引：云端 size 与本地一致即视为已同步，不强制重传几百 MB
                val hasFingerprints = remoteIndex.attachments.isNotEmpty()
                entries.forEach { (key, file) ->
                    val remoteSize = remoteSizes[key]
                    val sameAsCloud = remoteSize != null && remoteSize == file.length()
                    val fingerprintMatches = !hasFingerprints ||
                        remoteIndex.attachments[key] == file.lastModified()
                    if (sameAsCloud && fingerprintMatches) {
                        attachmentFingerprints[key] = file.lastModified()
                    } else {
                        pendingAttachments.add(key to file)
                    }
                }
            }

            Log.i(TAG, "sync begin: notes=${noteList.size}, changedNotes=${changed.size}, " +
                "attachments=$totalAttachments, pendingAttachments=${pendingAttachments.size}, " +
                "missing=$missingAttachments, includeAttachments=$includeAttachments")

            val total = (changed.size + pendingAttachments.size).coerceAtLeast(1)
            val done = AtomicInteger(0)
            val gate = Semaphore(6)

            // 4. 并发上传变更笔记 JSON（含标签、附件信息）
            if (changed.isNotEmpty()) {
                reportStage(onStage, context.getString(R.string.s3_stage_uploading_notes))
            }
            val noteTasks = changed.map { bean ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val dto = bean.toDto()
                        client.putObject(
                            "${prefix}notes/${bean.note.noteId}.json",
                            json.encodeToString(S3NoteDto.serializer(), dto).toByteArray(Charsets.UTF_8),
                            "application/json",
                        )
                        progress.report(0.95f * done.incrementAndGet() / total)
                    }
                }
            }
            noteTasks.forEach { it.await() }

            // 5. 并发流式上传待传附件
            if (pendingAttachments.isNotEmpty()) {
                reportStage(onStage, context.getString(R.string.s3_stage_uploading_files))
            }
            val attachmentTasks = pendingAttachments.map { (key, file) ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        runCatching {
                            client.putObject(key, file)
                            attachmentFingerprints[key] = file.lastModified()
                        }.onFailure { e ->
                            Log.e(TAG, "upload attachment failed: $key", e)
                            throw e
                        }
                        progress.report(0.95f * done.incrementAndGet() / total)
                    }
                }
            }
            attachmentTasks.forEach { it.await() }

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
                    S3SyncIndex(
                        updatedAt = System.currentTimeMillis(),
                        notes = mergedNotes,
                        attachments = attachmentFingerprints,
                    )
                ).toByteArray(Charsets.UTF_8),
                "application/json",
            )
            // 全量笔记打包成 gzip 快照上传：恢复时只需 1 次请求即可拿到全部笔记，不再逐个拉上千个 JSON。
            // 仅当本地笔记已覆盖云端索引全部记录时才生成，避免恢复中途上传不完整快照。
            if (notes == null && noteList.isNotEmpty() && noteList.size >= mergedNotes.size) {
                runCatching {
                    val snap = json.encodeToString(
                        S3NoteSnapshot.serializer(),
                        S3NoteSnapshot(noteList.map { it.toDto() })
                    )
                    val buffer = ByteArrayOutputStream()
                    GZIPOutputStream(buffer).use { gz ->
                        gz.write(snap.toByteArray(Charsets.UTF_8))
                    }
                    client.putObject("${prefix}sync/snapshot.json.gz", buffer.toByteArray(), "application/gzip")
                }.onFailure { Log.w(TAG, "snapshot upload failed (ignored)", it) }
            }
            progress.report(1f, force = true)
            Log.i(TAG, "sync done: uploadedNotes=${changed.size}, uploadedAttachments=${pendingAttachments.size}, " +
                "skippedAttachments=${totalAttachments - pendingAttachments.size}, " +
                "missing=$missingAttachments, cost=${System.currentTimeMillis() - started}ms")
            Result.success(S3SyncResult(changed.size, pendingAttachments.size, missingAttachments))
        } catch (e: Exception) {
            Log.e(TAG, "sync failed", e)
            Result.failure(e)
        }
    }

    /** 收集笔记的附件：key 与恢复时的存放结构一致 attachments/file/{date}/{noteId}/{fileName}。 */
    private fun collectAttachmentEntries(
        notes: List<NoteShowBean>,
        prefix: String,
    ): Pair<List<Pair<String, File>>, Int> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val result = mutableListOf<Pair<String, File>>()
        var missing = 0
        notes.forEach { bean ->
            val dateDir = dateFmt.format(Date(bean.note.createTime))
            bean.note.attachments
                .filter { it.path.isNotBlank() }
                .forEach { attachment ->
                    val file = File(attachment.path)
                    if (file.exists() && file.isFile) {
                        result.add("${prefix}attachments/file/$dateDir/${bean.note.noteId}/${file.name}" to file)
                    } else {
                        missing++
                        Log.w(TAG, "attachment missing: noteId=${bean.note.noteId}, path=${attachment.path}")
                    }
                }
        }
        return result to missing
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
            .filter { it.path.isNotBlank() }
            .map { S3AttachmentDto(type = it.type.name, fileName = File(it.path).name, description = it.description) },
        tags = tagList.map { it.tag },
    )

    // ---- 恢复 ----

    /**
     * 从云端全量恢复：一次列目录拿到笔记与附件清单，分三阶段执行 ——
     * ① 6 路并发拉取需更新的笔记 JSON；② 文件级 6 路并发流式下载缺失附件（已存在且大小一致直接复用）；
     * ③ 按 updateTime 合并入库。避免逐条探测与串行下载导致的长时间等待。
     */
    suspend fun restoreIncremental(
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
    ): Result<Int> =
        withContext(Dispatchers.IO) {
            val started = System.currentTimeMillis()
            reportStage(onStage, context.getString(R.string.s3_stage_preparing))
            val client = currentClient()
                ?: return@withContext Result.failure(IOException("S3 not configured"))
            val prefix = normalizedPrefix()
            val progress = ThrottledProgress(onProgress)
            val gate = Semaphore(6)
            try {
                reportStage(onStage, context.getString(R.string.s3_stage_loading_notes))
                // 只列附件目录，避免把上千个 notes/*.json 也拉进清单；笔记靠 index 或打包快照获取
                val remoteAttachments = runCatching {
                    client.listObjects("${prefix}attachments/file/").associate { it.key to it.size }
                }.getOrDefault(emptyMap())
                val remoteIndex: S3SyncIndex? = runCatching {
                    json.decodeFromString<S3SyncIndex>(client.getObject("${prefix}sync/index.json").decodeToString())
                }.getOrNull()

                Log.i(TAG, "restore begin: remoteIndexNotes=${remoteIndex?.notes?.size}, remoteAttachments=${remoteAttachments.size}")

                // 本地已有 noteId -> updateTime 一次查出，先按索引预筛，只拉真正需要的笔记
                val localUpdateTimes = tagNoteRepo.queryAllNoteList().associate { it.noteId to it.updateTime }
                val pendingDtos: List<S3NoteDto>
                val indexMap = remoteIndex?.notes.orEmpty()
                val candidateIds = indexMap.mapNotNull { (idStr, remoteTime) ->
                    val id = idStr.toLongOrNull() ?: return@mapNotNull null
                    val localTime = localUpdateTimes[id]
                    if (localTime == null || localTime < remoteTime) id else null
                }

                pendingDtos = when {
                    // 索引可用且没有需要更新的笔记：直接结束，零下载
                    indexMap.isNotEmpty() && candidateIds.isEmpty() -> emptyList()

                    // 大批量缺失/新增：优先下载 gzip 打包快照（1 次请求），失败回退按候选 id 逐个拉
                    indexMap.isNotEmpty() && candidateIds.size > 60 -> {
                        reportStage(onStage, context.getString(R.string.s3_stage_downloading_bundle))
                        val snapTime = System.currentTimeMillis()
                        val fromBundle = runCatching {
                            val gzBytes = client.getObject("${prefix}sync/snapshot.json.gz")
                            GZIPInputStream(ByteArrayInputStream(gzBytes)).use { input ->
                                val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                json.decodeFromString(S3NoteSnapshot.serializer(), text).notes
                            }
                        }.onFailure { e ->
                            Log.w(TAG, "snapshot download unavailable, fallback to per-note GET: ${e.message}")
                        }.getOrNull()
                        Log.i(TAG, "snapshot attempt: ${fromBundle?.size ?: -1} notes, cost=${System.currentTimeMillis() - snapTime}ms")
                        if (fromBundle != null) {
                            val filtered = fromBundle.filter { dto ->
                                val localTime = localUpdateTimes[dto.noteId]
                                localTime == null || localTime < dto.updateTime
                            }
                            // 快照若缺个别候选笔记，单独补拉，保证一条不漏
                            val presentIds = filtered.map { it.noteId }.toHashSet()
                            val missingIds = candidateIds.filter { it !in presentIds }
                            if (missingIds.isNotEmpty()) {
                                Log.i(TAG, "snapshot missing ${missingIds.size} notes, fetching individually")
                                filtered + fetchNotesByIds(client, prefix, missingIds, progress)
                            } else {
                                filtered
                            }
                        } else {
                            fetchNotesByIds(client, prefix, candidateIds, progress)
                        }
                    }

                    // 少量变更：直接按候选 id 并发拉取
                    indexMap.isNotEmpty() -> {
                        fetchNotesByIds(client, prefix, candidateIds, progress)
                    }

                    // 无索引（旧版云端数据）：先尝试快照，否则列 notes/ 目录兜底
                    else -> {
                        reportStage(onStage, context.getString(R.string.s3_stage_downloading_bundle))
                        val fromBundle = runCatching {
                            val gzBytes = client.getObject("${prefix}sync/snapshot.json.gz")
                            GZIPInputStream(ByteArrayInputStream(gzBytes)).use { input ->
                                val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                json.decodeFromString(S3NoteSnapshot.serializer(), text).notes
                            }
                        }.getOrNull()
                        if (fromBundle != null) {
                            fromBundle.filter { dto ->
                                val localTime = localUpdateTimes[dto.noteId]
                                localTime == null || localTime < dto.updateTime
                            }
                        } else {
                            val noteObjects = client.listObjects("${prefix}notes/")
                                .filter { it.key.endsWith(".json") && it.size > 0 }
                            fetchNoteJsons(client, noteObjects.map { it.key }, progress)
                        }
                    }
                }
                Log.i(TAG, "restore notes fetched: ${pendingDtos.size}, cost=${System.currentTimeMillis() - started}ms")
                if (pendingDtos.isEmpty()) {
                    progress.report(1f, force = true)
                    Log.i(TAG, "restore done: nothing newer, cost=${System.currentTimeMillis() - started}ms")
                    return@withContext Result.success(0)
                }

                // 阶段 2：汇总附件下载任务，按 key 去重并与本地文件比对大小
                val tasksByKey = LinkedHashMap<String, AttachmentTask>()
                var reusedFiles = 0
                var missingFiles = 0
                pendingDtos.forEach { dto ->
                    val (_, stats) = resolveAttachments(dto, prefix, remoteAttachments, tasksByKey)
                    reusedFiles += stats.second
                    missingFiles += stats.third
                }
                val tasks = tasksByKey.values.toList()
                Log.i(TAG, "restore attachments: pending=${tasks.size}, reused=$reusedFiles, missing=$missingFiles")

                if (tasks.isNotEmpty()) {
                    reportStage(
                        onStage,
                        context.getString(R.string.s3_stage_downloading_files, tasks.size)
                    )
                }
                val downloadedKeys = ConcurrentHashMap.newKeySet<String>()
                val failedFiles = java.util.concurrent.atomic.AtomicInteger(0)
                val dlDone = AtomicInteger(0)
                if (tasks.isNotEmpty()) {
                    val dlTasks = tasks.map { task ->
                        async(Dispatchers.IO) {
                            gate.withPermit {
                                runCatching { client.downloadToFile(task.key, task.dest) }
                                    .onSuccess { downloadedKeys.add(task.key) }
                                    .onFailure { e ->
                                        Log.e(TAG, "download attachment failed: ${task.key}", e)
                                        failedFiles.incrementAndGet()
                                    }
                                progress.report(0.10f + 0.75f * dlDone.incrementAndGet() / tasks.size)
                            }
                        }
                    }
                    dlTasks.forEach { it.await() }
                }
                missingFiles += failedFiles.get()

                // 阶段 3：按下载结果组装 Note 并分批入库
                reportStage(onStage, context.getString(R.string.s3_stage_importing))
                val imported = AtomicInteger(0)
                pendingDtos.forEachIndexed { index, dto ->
                    val (note, _) = resolveAttachments(dto, prefix, remoteAttachments, null, downloadedKeys)
                    synchronized(this@S3BackupManager) {
                        tagNoteRepo.insertWithExplicitTags(
                            note,
                            dto.tags.filter { it.isNotBlank() }.map { Tag(tag = it.trim()) }
                        )
                    }
                    imported.incrementAndGet()
                    if (index % 25 == 0 || index == pendingDtos.lastIndex) {
                        progress.report(0.85f + 0.15f * (index + 1) / pendingDtos.size)
                    }
                }
                val downloadedFiles = downloadedKeys.size
                progress.report(1f, force = true)
                Log.i(TAG, "restore done: imported=$imported, downloadedFiles=$downloadedFiles, " +
                    "reusedFiles=$reusedFiles, missingFiles=$missingFiles, " +
                    "cost=${System.currentTimeMillis() - started}ms")
                Result.success(imported.get())
            } catch (e: Exception) {
                Log.e(TAG, "restore failed", e)
                Result.failure(e)
            }
        }

    /** 按候选 noteId 并发拉取对应 JSON（用于索引预筛后的小批量下载）。 */
    private suspend fun fetchNotesByIds(
        client: S3Client,
        prefix: String,
        ids: List<Long>,
        progress: ThrottledProgress,
    ): List<S3NoteDto> = fetchNoteJsons(client, ids.map { "${prefix}notes/$it.json" }, progress)

    /** 并发拉取指定 key 列表的笔记 JSON（8 路并发）。 */
    private suspend fun fetchNoteJsons(
        client: S3Client,
        keys: List<String>,
        progress: ThrottledProgress,
    ): List<S3NoteDto> = withContext(Dispatchers.IO) {
        val gate = Semaphore(8)
        val done = AtomicInteger(0)
        val total = keys.size.coerceAtLeast(1)
        val tasks = keys.map { key ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    val dto = runCatching {
                        json.decodeFromString<S3NoteDto>(client.getObject(key).decodeToString())
                    }.onFailure { e -> Log.e(TAG, "restore note json failed: $key", e) }.getOrNull()
                    progress.report(0.10f * done.incrementAndGet() / total)
                    dto
                }
            }
        }
        tasks.mapNotNull { it.await() }
    }

    /**
     * 解析单条笔记的附件：复用本地同大小文件、登记待下载任务或跳过缺失文件。
     * 返回 Pair(Note, Triple(待下载数, 复用数, 缺失数))；当 downloadTasks 为 null 时只组装 Note。
     */
    private fun resolveAttachments(
        dto: S3NoteDto,
        prefix: String,
        remoteAttachments: Map<String, Long>,
        downloadTasks: MutableMap<String, AttachmentTask>?,
        downloadedKeys: Set<String>? = null,
    ): Pair<Note, Triple<Int, Int, Int>> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val dateDir = dateFmt.format(Date(dto.createTime))
        val attachments = mutableListOf<Attachment>()
        var pending = 0
        var reused = 0
        var missing = 0
        dto.attachments.forEach { a ->
            val type = runCatching { Attachment.Type.valueOf(a.type) }
                .getOrDefault(Attachment.Type.GENERIC)
            val fileName = File(a.fileName).name
            val key = "${prefix}attachments/file/$dateDir/${dto.noteId}/$fileName"
            val remoteSize = remoteAttachments[key]
            if (remoteSize == null) {
                missing++
                Log.w(TAG, "remote attachment missing: $key")
                return@forEach
            }
            val dest = attachmentDestFile(type, dateDir, fileName)
            if (dest.exists() && dest.length() == remoteSize) {
                reused++
                attachments.add(
                    Attachment(
                        type = type,
                        path = dest.absolutePath,
                        fileName = dest.name,
                        description = a.description.ifBlank { dest.name },
                    )
                )
                return@forEach
            }
            val target = if (type == Attachment.Type.AUDIO && dest.exists()) {
                File(dest.parentFile, "${System.currentTimeMillis()}_${dest.name}")
            } else {
                dest
            }
            // 组装 Note 阶段：只保留已成功下载的附件
            if (downloadTasks == null && downloadedKeys != null && key !in downloadedKeys) {
                return@forEach
            }
            downloadTasks?.putIfAbsent(key, AttachmentTask(key, target, remoteSize))
            pending++
            attachments.add(
                Attachment(
                    type = type,
                    path = target.absolutePath,
                    fileName = target.name,
                    description = a.description.ifBlank { target.name },
                )
            )
        }
        val note = Note(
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
        return note to Triple(pending, reused, missing)
    }

    /** 附件落盘位置：图片/视频按 zip 导入惯例放 file/{date}/，录音放 recordings/，与本地生成路径一致。 */
    private fun attachmentDestFile(type: Attachment.Type, dateDir: String, fileName: String): File {
        return if (type == Attachment.Type.AUDIO) {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            val dir = File(base, "recordings").apply { mkdirs() }
            File(dir, fileName)
        } else {
            val base = context.getExternalFilesDir(null) ?: context.filesDir
            File(File(base, "file/$dateDir").apply { mkdirs() }, fileName)
        }
    }

    // ---- 云端数据管理 ----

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
        val progress = ThrottledProgress(onProgress)
        val done = AtomicInteger(0)
        val gate = Semaphore(6)
        val tasks = all.map { info ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    val ok = runCatching {
                        client.deleteObject(info.key)
                        true
                    }.getOrDefault(false)
                    progress.report(done.incrementAndGet().toFloat() / all.size)
                    ok
                }
            }
        }
        tasks.all { it.await() }.also { progress.report(1f, force = true) }
    }

    /** 远端同步版本：索引 updatedAt（远端版本时间戳）与云端笔记数。 */
    data class RemoteSyncVersion(val updatedAt: Long, val noteCount: Int)

    /**
     * 读取远端同步版本（只拉 sync/index.json 一个小对象），与桌面端同名方法一致。
     * 未配置或云端从未同步（无索引）返回 null；网络/凭据错误向上抛，
     * 由同步引擎区分「云端为空」与「连不上」，避免误判为首次推送覆盖。
     */
    suspend fun remoteSyncVersion(): RemoteSyncVersion? = withContext(Dispatchers.IO) {
        val client = currentClient() ?: return@withContext null
        val prefix = normalizedPrefix()
        try {
            val index = json.decodeFromString<S3SyncIndex>(
                client.getObject("${prefix}sync/index.json").decodeToString()
            )
            RemoteSyncVersion(updatedAt = index.updatedAt, noteCount = index.notes.size)
        } catch (e: Exception) {
            // 索引不存在（404/NoSuchKey）= 云端还没有同步数据；其余错误原样抛
            val message = e.message.orEmpty()
            if ("404" in message || "NoSuchKey" in message || "Not Found" in message) {
                null
            } else {
                throw e
            }
        }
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

    private companion object {
        const val TAG = "S3Backup"
    }
}
