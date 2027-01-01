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
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * S3 对象存储增量同步：每条笔记一个 JSON 对象（含标签、附件信息），
 * 只上传新增或修改的笔记；附件按对象 key 增量上传（云端缺失或本地文件变更才传）；
 * sync/index.json 记录 UUID -> updateTime、附件指纹/哈希与删除墓碑。
 *
 * 身份：跨端主键是 UUID（[SyncIdentityStore] 本地映射 noteId<->UUID，
 * 不改 Room schema），云端 key 为 notes/{uuid}.json。旧远端
 * notes/{noteId}.json / 数字索引 key 仍可读，迁移时派生确定性 UUID 收敛，
 * 两台设备撞号的不同笔记不会再互相覆盖。
 *
 * 失败语义：任一步失败（索引/清单拉取、笔记或附件上传下载、本地附件缺失、
 * 云端附件缺失）都返回失败并带清单，绝不报成功推进同步基线；
 * 已成功的部分保留，失败项下次同步重试（导入按 UUID+updateTime 幂等）。
 *
 * 针对大数据量（1000+ 笔记、几百 MB 附件）的设计：
 * - 一次 ListObjectsV2 拿全量清单，绝不对单个附件发存在性探测请求
 * - 上传 / 下载全程 6 路并发 + 流式传输，不把整份附件/快照读进内存
 * - 索引里记录附件 lastModified + 内容哈希，未变更附件零读取跳过
 * - 恢复时附件下载独立于笔记粒度，按文件级并发，进度按阶段真实反映
 */
@Singleton
class S3BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tagNoteRepo: TagNoteRepo,
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val identity = SyncIdentityStore(context)

    data class S3SyncResult(
        val noteCount: Int,
        val attachmentCount: Int,
        val missingAttachmentCount: Int = 0,
        /** 因远端墓碑（其他设备已删除）而跳过上传的本地笔记数。 */
        val skippedDeletedCount: Int = 0,
    )

    data class S3CloudStats(val noteCount: Int, val attachmentCount: Int, val totalBytes: Long)

    /** 一条待处理附件的完整计划：云端 key、本地文件/落盘位置只算一次，两阶段共用。 */
    private data class AttachmentPlan(
        val key: String,
        val file: File,
        val uuid: String,
        val cloudFileName: String,
        val noteId: Long,
        val dateDir: String,
        var sha256: String = "",
    )

    private data class RestoreAttachmentPlan(
        val dto: S3AttachmentDto,
        val type: Attachment.Type,
        val key: String,
        val dest: File,
        val remoteSize: Long,
        val needsDownload: Boolean,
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

    private fun isNotFound(e: Throwable): Boolean {
        val message = e.message.orEmpty()
        return "404" in message || "NoSuchKey" in message || "Not Found" in message
    }

    private data class FetchedIndex(
        val index: S3SyncIndex?,
        val etag: String?,
    )

    private fun checkIndexVersion(index: S3SyncIndex) {
        if (index.version > S3SyncIndex.MAX_SUPPORTED_INDEX_VERSION) {
            throw IOException(
                "Cloud sync index was written by a newer IdeaMemo version " +
                    "(index v${index.version}); please upgrade the app before syncing. " +
                    "Refusing to overwrite it."
            )
        }
    }

    /** 拉主索引：不存在（404）视为空；其他错误向上抛，绝不当空索引抹远端。 */
    private fun fetchIndex(client: S3Client, prefix: String): FetchedIndex =
        try {
            val data = client.getObjectWithEtag("${prefix}sync/index.json")
            val index = json.decodeFromString<S3SyncIndex>(data.bytes.decodeToString())
            checkIndexVersion(index)
            FetchedIndex(index, data.etag)
        } catch (e: Exception) {
            if (isNotFound(e)) FetchedIndex(null, null) else throw e
        }

    /**
     * 合并主索引与各设备分片索引（sync/index-<deviceId>.json）。
     * 并发推送时即使主索引被后写者覆盖，先写者的分片仍保留其条目，
     * 合并后笔记不丢、不成孤儿（P0-5）。逐条按 updateTime 取新，
     * 墓碑取最晚，附件指纹/哈希并集。
     */
    private fun fetchMergedIndex(client: S3Client, prefix: String): FetchedIndex {
        val main = fetchIndex(client, prefix)
        val shardKeys = runCatching {
            client.listObjects("${prefix}sync/")
                .map { it.key }
                .filter { key ->
                    val name = key.removePrefix("${prefix}sync/")
                    name.startsWith("index-") && name.endsWith(".json")
                }
        }.getOrDefault(emptyList())
        if (shardKeys.isEmpty()) return main
        var merged = main.index ?: S3SyncIndex()
        shardKeys.forEach { key ->
            val shard = runCatching {
                json.decodeFromString<S3SyncIndex>(
                    client.getObject(key).decodeToString()
                ).also { checkIndexVersion(it) }
            }.getOrNull() ?: return@forEach
            merged = mergeIndexes(merged, shard)
        }
        return FetchedIndex(merged, main.etag)
    }

    private fun mergeIndexes(a: S3SyncIndex, b: S3SyncIndex): S3SyncIndex {
        val notes = a.notes.toMutableMap()
        val hashes = a.attachmentHashes.toMutableMap()
        val noteHashes = a.noteHashes.toMutableMap()
        b.notes.forEach { (uuid, time) ->
            val existing = notes[uuid]
            if (existing == null || time > existing) {
                notes[uuid] = time
                b.noteHashes[uuid]?.let { noteHashes[uuid] = it }
            }
        }
        a.noteHashes.forEach { (uuid, hash) ->
            if (uuid !in noteHashes) noteHashes[uuid] = hash
        }
        hashes.putAll(b.attachmentHashes)
        val deleted = (a.deleted.keys + b.deleted.keys).associateWith { uuid ->
            maxOf(a.deleted[uuid] ?: 0L, b.deleted[uuid] ?: 0L)
        }
        return S3SyncIndex(
            version = maxOf(a.version, b.version),
            updatedAt = maxOf(a.updatedAt, b.updatedAt),
            notes = notes,
            attachments = a.attachments + b.attachments,
            attachmentHashes = hashes,
            deleted = deleted,
            libraryId = a.libraryId.ifBlank { b.libraryId },
            deviceId = a.deviceId.ifBlank { b.deviceId },
            noteHashes = noteHashes,
        )
    }

    private fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** 失败清单异常：带条数与前若干项，供 UI/历史展示，基线不推进。 */
    private fun failureList(what: String, failures: List<String>): IOException =
        IOException(
            "$what failed (${failures.size}): " +
                failures.take(10).joinToString("; ") +
                if (failures.size > 10) "; ..." else ""
        )

    /**
     * 给一批本地笔记分配/确认 UUID：已有映射用映射，没有的用确定性
     * legacyUuid 派生（同条旧笔记两端收敛、撞号不同笔记不撞 UUID）。
     */
    private fun ensureUuids(beans: List<NoteShowBean>): Map<Long, String> {
        val mappings = identity.allMappings().toMutableMap()
        val newBindings = mutableMapOf<Long, String>()
        beans.forEach { bean ->
            val id = bean.note.noteId
            if (id !in mappings) {
                val uuid = SyncIdentityStore.legacyUuid(id, bean.note.createTime)
                mappings[id] = uuid
                newBindings[id] = uuid
            }
        }
        identity.bindAll(newBindings)
        return mappings
    }

    // ---- 增量同步（推送） ----

    /**
     * 增量同步：与云端索引比对，只上传新增或修改的笔记（含标签），
     * 附件扫描全部本地笔记以补传旧笔记漏传的文件，指纹/哈希一致则零读取跳过。
     * 回收站与彻底删除的笔记记墓碑并从云端索引移除，防止其他设备复活。
     */
    /**
     * 推送入口：与引擎同步/手动恢复共用 SyncGate，手动备份不再与自动
     * 同步并发写同一索引。[forceUuids] 为 USE_LOCAL 收敛时强制覆盖的
     * 同条双改笔记（本地版为准，与时间先后无关）。
     */
    suspend fun syncIncremental(
        notes: List<NoteShowBean>? = null,
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
        forceUuids: Set<String> = emptySet(),
        lockedByEngine: Boolean = false,
    ): Result<S3SyncResult> =
        if (lockedByEngine) {
            syncIncrementalInternal(notes, onProgress, onStage, forceUuids)
        } else {
            SyncGate.mutex.withLock {
                syncIncrementalInternal(notes, onProgress, onStage, forceUuids)
            }
        }

    private suspend fun syncIncrementalInternal(
        notes: List<NoteShowBean>? = null,
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
        forceUuids: Set<String> = emptySet(),
    ): Result<S3SyncResult> = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        reportStage(onStage, context.getString(R.string.s3_stage_preparing))
        val client = currentClient()
            ?: return@withContext Result.failure(IOException("S3 not configured"))
        val prefix = normalizedPrefix()
        val fullScan = notes == null
        // 示例笔记不推云、不参与冲突判定
        val sampleIds = BackUp.sampleNoteIds()
        val noteList = (notes ?: tagNoteRepo.queryAllNoteShowBeanList())
            .filter { it.note.noteId !in sampleIds }
        val progress = ThrottledProgress(onProgress)
        try {
            // 1. 读取云端索引（404 视为空，其余失败中止，绝不当空索引抹远端）
            val indexKey = "${prefix}sync/index.json"
            val fetched = fetchMergedIndex(client, prefix)
            val remoteIndex = fetched.index ?: S3SyncIndex()
            if (remoteIndex.libraryId.isNotBlank() &&
                identity.peekLibraryId().isBlank()
            ) {
                identity.adoptLibraryId(remoteIndex.libraryId)
            }

            // 2. 身份与墓碑
            val uuidByNoteId = ensureUuids(noteList)
            val deletedBeans = tagNoteRepo.queryDeletedMemosFlow().first()
                .filter { it.note.noteId !in sampleIds }
            val localTombstones = mutableMapOf<String, Long>()
            deletedBeans.forEach { bean ->
                val uuid = identity.peekUuid(bean.note.noteId)
                    ?: SyncIdentityStore.legacyUuid(bean.note.noteId, bean.note.createTime)
                localTombstones[uuid] =
                    maxOf(localTombstones[uuid] ?: 0L, bean.note.updateTime)
            }
            run {
                // 彻底删除检测不依赖 fullScan：手动备份/退出自动备份传了
                // 笔记列表时同样以仓库全量为准，回收站未同步就清空也记墓碑
                val aliveIds = tagNoteRepo.queryAllNoteList()
                    .mapTo(HashSet()) { it.noteId } +
                    deletedBeans.map { it.note.noteId } + sampleIds
                identity.allMappings().forEach { (noteId, uuid) ->
                    if (noteId !in aliveIds) {
                        val at = System.currentTimeMillis()
                        localTombstones[uuid] = maxOf(localTombstones[uuid] ?: 0L, at)
                        identity.addTombstone(uuid, at, unbindNoteId = noteId)
                    }
                }
            }
            identity.mergeTombstones(localTombstones + remoteIndex.deleted)
            val storedTombstones = identity.tombstones()
            val mergedDeleted = (remoteIndex.deleted.keys + localTombstones.keys +
                storedTombstones.keys).associateWith { uuid ->
                maxOf(
                    remoteIndex.deleted[uuid] ?: 0L,
                    localTombstones[uuid] ?: 0L,
                    storedTombstones[uuid] ?: 0L,
                )
            }.toMutableMap()
            // 本地仍存活且晚于墓碑被编辑过 = 已恢复/复活，清墓碑正常上传；
            // 存活但未晚于墓碑 = 其他设备删的，本次跳过上传不复活它。
            val skippedDeleted = mutableSetOf<String>()
            noteList.forEach { bean ->
                val uuid = uuidByNoteId.getValue(bean.note.noteId)
                val deletedAt = mergedDeleted[uuid] ?: return@forEach
                if (bean.note.updateTime > deletedAt || uuid in forceUuids) {
                    mergedDeleted.remove(uuid)
                    identity.clearTombstone(uuid)
                } else {
                    skippedDeleted.add(uuid)
                }
            }
            // 索引墓碑 GC：超过一年的墓碑从索引移除（与身份库保留期一致）
            val tombstoneCutoff =
                System.currentTimeMillis() - 365L * 24 * 3600 * 1000
            mergedDeleted.entries.removeAll { it.value < tombstoneCutoff }
            val liveNotes = noteList.filter {
                uuidByNoteId.getValue(it.note.noteId) !in skippedDeleted
            }

            // 3. 找出新增或修改的笔记：时间变新、哈希不同、强制覆盖、
            // 或上轮隔离失败待重试，任一成立即上传（只改标签等哈希可发现）
            val quarantined = identity.failures().keys
            val dirty = identity.dirtyUuids()
            val changed = liveNotes.filter { bean ->
                val uuid = uuidByNoteId.getValue(bean.note.noteId)
                val remoteTime = remoteIndex.notes[uuid]
                val remoteHash = remoteIndex.noteHashes[uuid]
                uuid in forceUuids || uuid in quarantined || uuid in dirty ||
                    remoteTime == null || remoteTime < bean.note.updateTime ||
                    (remoteHash != null &&
                        remoteHash != BackUp.beanHash(bean, uuidByNoteId))
            }
            val changedUuids = changed.mapTo(HashSet()) { uuidByNoteId.getValue(it.note.noteId) }

            // 4. 附件增量：一次列目录拿云端清单（失败中止），本地扫描并比对
            val includeAttachments = SharedPreferencesUtils.s3BackupAttachments.first()
            val pendingAttachments = mutableListOf<AttachmentPlan>()
            val attachmentFingerprints =
                ConcurrentHashMap(remoteIndex.attachments)
            val attachmentHashes =
                ConcurrentHashMap(remoteIndex.attachmentHashes)
            val failureRecords = ConcurrentHashMap<String, String>()
            var missingAttachmentCount = 0
            val plansByUuid = mutableMapOf<String, List<AttachmentPlan>>()
            var totalAttachments = 0
            if (includeAttachments) {
                val remoteSizes = client.listObjects("${prefix}attachments/file/")
                    .associate { it.key to it.size }
                val (entries, missing) = collectAttachmentEntries(liveNotes, prefix, uuidByNoteId)
                if (missing.isNotEmpty()) {
                    // 本地附件缺失降级：笔记照常上传、缺失项隔离记录待重试，
                    // 不再一条坏附件堵死整批同步（毒丸）
                    missingAttachmentCount = missing.size
                    missing.forEach { entry ->
                        val uuid = entry.removePrefix("note ")
                            .substringBefore(' ')
                        failureRecords[uuid] = entry
                    }
                    Log.w(TAG, "local attachments missing, degraded: $missing")
                }
                totalAttachments = entries.size
                entries.groupBy { it.uuid }.forEach { (uuid, plans) ->
                    plansByUuid[uuid] = plans
                }
                entries.forEach { plan ->
                    val file = plan.file
                    // 旧格式附件 key（按 noteId 存）同大小且指纹/哈希吻合时视为已传，
                    // 迁移期不重传几百 MB；恢复端会回退读旧 key。
                    val legacyKey = legacyAttachmentKey(prefix, plan)
                    val candidateKeys = listOf(plan.key, legacyKey).distinct()
                    val reusable = candidateKeys.any { key ->
                        val remoteSize = remoteSizes[key] ?: return@any false
                        if (remoteSize != file.length()) return@any false
                        val fingerprint = remoteIndex.attachments[key]
                        if (fingerprint == file.lastModified()) return@any true
                        val recordedHash = remoteIndex.attachmentHashes[key]
                        if (recordedHash != null) {
                            if (plan.sha256.isBlank()) plan.sha256 = sha256Hex(file)
                            return@any recordedHash == plan.sha256
                        }
                        // 指纹对不上又无哈希记录：只比大小不可靠，宁可重传
                        false
                    }
                    if (reusable) {
                        attachmentFingerprints[plan.key] = file.lastModified()
                        if (plan.sha256.isNotBlank()) attachmentHashes[plan.key] = plan.sha256
                    } else {
                        pendingAttachments.add(plan)
                    }
                }
                // 变更笔记的附件补哈希进 DTO，恢复端复用本地文件时可校验内容
                changedUuids.forEach { uuid ->
                    plansByUuid[uuid]?.forEach { plan ->
                        if (plan.sha256.isBlank()) plan.sha256 = sha256Hex(plan.file)
                        attachmentHashes[plan.key] = plan.sha256
                    }
                }
            } else {
                // 不传附件时仍要生成 DTO 附件描述（cloudFileName 规则一致）
                val (entries, _) = collectAttachmentEntries(liveNotes, prefix, uuidByNoteId)
                entries.groupBy { it.uuid }.forEach { (uuid, plans) -> plansByUuid[uuid] = plans }
            }

            Log.i(TAG, "sync begin: notes=${noteList.size}, changedNotes=${changed.size}, " +
                "attachments=$totalAttachments, pendingAttachments=${pendingAttachments.size}, " +
                "skippedDeleted=${skippedDeleted.size}, includeAttachments=$includeAttachments")

            val total = (changed.size + pendingAttachments.size).coerceAtLeast(1)
            val done = AtomicInteger(0)
            val gate = Semaphore(6)
            val failures = ConcurrentHashMap.newKeySet<String>()
            val failedUuids = ConcurrentHashMap.newKeySet<String>()

            // 5. 并发上传变更笔记 JSON（key=UUID）；单条失败隔离，不堵整批
            if (changed.isNotEmpty()) {
                reportStage(onStage, context.getString(R.string.s3_stage_uploading_notes))
            }
            val noteTasks = changed.map { bean ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val uuid = uuidByNoteId.getValue(bean.note.noteId)
                        runCatching {
                            val dto = bean.toDto(uuid, uuidByNoteId, plansByUuid[uuid].orEmpty())
                            client.putObject(
                                "${prefix}notes/$uuid.json",
                                json.encodeToString(S3NoteDto.serializer(), dto)
                                    .toByteArray(Charsets.UTF_8),
                                "application/json",
                            )
                        }.onFailure { e ->
                            Log.e(TAG, "upload note failed: $uuid", e)
                            failures.add("note $uuid: ${e.message}")
                            failedUuids.add(uuid)
                            failureRecords[uuid] = "upload note: ${e.message}"
                        }
                        progress.report(0.95f * done.incrementAndGet() / total)
                    }
                }
            }
            noteTasks.forEach { it.await() }

            // 6. 并发流式上传待传附件
            if (pendingAttachments.isNotEmpty()) {
                reportStage(onStage, context.getString(R.string.s3_stage_uploading_files))
            }
            val attachmentTasks = pendingAttachments.map { plan ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        runCatching {
                            client.putObject(plan.key, plan.file)
                            attachmentFingerprints[plan.key] = plan.file.lastModified()
                            if (plan.sha256.isNotBlank()) {
                                attachmentHashes[plan.key] = plan.sha256
                            }
                        }.onFailure { e ->
                            Log.e(TAG, "upload attachment failed: ${plan.key}", e)
                            failures.add("attachment ${plan.key}: ${e.message}")
                            failedUuids.add(plan.uuid)
                            failureRecords[plan.uuid] =
                                "upload attachment: ${e.message}"
                        }
                        progress.report(0.95f * done.incrementAndGet() / total)
                    }
                }
            }
            attachmentTasks.forEach { it.await() }

            // 7. 墓碑 GC：删云端笔记对象 + 其附件对象，云端不再只增不减。
            // 删除失败隔离记录，下轮推送凭墓碑重试，不堵其他笔记。
            val tombstoneNoteKeys = mergedDeleted.keys
                .filter { it in remoteIndex.notes }
                .map { "${prefix}notes/$it.json" }
            val attachmentKeysToDelete = runCatching {
                client.listObjects("${prefix}attachments/file/")
                    .map { it.key }
                    .filter { key ->
                        mergedDeleted.keys.any { uuid -> "/$uuid/" in key }
                    }
            }.getOrDefault(emptyList())
            val deleteKeys = tombstoneNoteKeys + attachmentKeysToDelete
            if (deleteKeys.isNotEmpty()) {
                val deleteTasks = deleteKeys.map { key ->
                    async(Dispatchers.IO) {
                        gate.withPermit {
                            runCatching { client.deleteObject(key) }
                                .onFailure { e ->
                                    failures.add("delete $key: ${e.message}")
                                    val uuid = mergedDeleted.keys
                                        .firstOrNull { "/$it/" in key || it in key }
                                    if (uuid != null) {
                                        failureRecords[uuid] =
                                            "delete tombstoned: ${e.message}"
                                    }
                                }
                        }
                    }
                }
                deleteTasks.forEach { it.await() }
                attachmentKeysToDelete.forEach { key ->
                    attachmentFingerprints.remove(key)
                    attachmentHashes.remove(key)
                }
            }

            // 8. 索引写入：先写本设备分片，再条件写合并主索引（重试合并）。
            // 本机 authored 条目 = 成功上传/已一致的活笔记 + 墓碑；
            // 失败条目不进索引、不推进基线，下轮凭隔离记录重试。
            val authoredNotes = mutableMapOf<String, Long>()
            val authoredHashes = mutableMapOf<String, String>()
            liveNotes.forEach { bean ->
                val uuid = uuidByNoteId.getValue(bean.note.noteId)
                if (uuid in failedUuids) return@forEach
                authoredNotes[uuid] = bean.note.updateTime
                authoredHashes[uuid] = BackUp.beanHash(bean, uuidByNoteId)
            }
            val libraryId = remoteIndex.libraryId.ifBlank { identity.libraryId() }
            val deviceId = identity.deviceId()
            val now = System.currentTimeMillis()
            val shardIndex = S3SyncIndex(
                updatedAt = now,
                notes = authoredNotes,
                attachments = attachmentFingerprints.filterKeys { key ->
                    authoredNotes.keys.any { uuid -> "/$uuid/" in key }
                },
                attachmentHashes = attachmentHashes.filterKeys { key ->
                    authoredNotes.keys.any { uuid -> "/$uuid/" in key }
                },
                deleted = mergedDeleted,
                libraryId = libraryId,
                deviceId = deviceId,
                noteHashes = authoredHashes,
            )
            runCatching {
                client.putObject(
                    "${prefix}sync/index-$deviceId.json",
                    json.encodeToString(S3SyncIndex.serializer(), shardIndex)
                        .toByteArray(Charsets.UTF_8),
                    "application/json",
                )
            }.onFailure { e ->
                Log.w(TAG, "shard index write failed: ${e.message}")
            }
            var indexWritten = false
            var attempt = 0
            while (!indexWritten && attempt < 4) {
                attempt++
                val latest = if (attempt == 1) fetched else fetchMergedIndex(client, prefix)
                val base = latest.index ?: S3SyncIndex()
                val mergedNotes = base.notes.toMutableMap()
                val mergedHashes = base.noteHashes.toMutableMap()
                mergedDeleted.keys.forEach { uuid ->
                    val noteTime = mergedNotes[uuid]
                    if (noteTime == null || (mergedDeleted[uuid] ?: 0L) >= noteTime) {
                        mergedNotes.remove(uuid)
                        mergedHashes.remove(uuid)
                    }
                }
                authoredNotes.forEach { (uuid, time) ->
                    val existing = mergedNotes[uuid]
                    if (uuid in forceUuids || existing == null || time >= existing) {
                        mergedNotes[uuid] = time
                        authoredHashes[uuid]?.let { mergedHashes[uuid] = it }
                    }
                }
                liveNotes.forEach { bean ->
                    mergedNotes.remove(bean.note.noteId.toString())
                    mergedHashes.remove(bean.note.noteId.toString())
                }
                skippedDeleted.forEach {
                    mergedNotes.remove(it)
                    mergedHashes.remove(it)
                }
                val mergedIndex = S3SyncIndex(
                    updatedAt = System.currentTimeMillis(),
                    notes = mergedNotes,
                    attachments = attachmentFingerprints,
                    attachmentHashes = attachmentHashes,
                    deleted = mergedDeleted,
                    libraryId = base.libraryId.ifBlank { libraryId },
                    deviceId = deviceId,
                    noteHashes = mergedHashes,
                )
                val payload = json.encodeToString(
                    S3SyncIndex.serializer(), mergedIndex,
                ).toByteArray(Charsets.UTF_8)
                indexWritten = try {
                    client.putObjectConditional(
                        indexKey, payload,
                        ifMatch = latest.etag,
                        ifNoneMatchStar = latest.index == null,
                    )
                } catch (e: S3Client.ConditionalWriteUnsupported) {
                    // 服务端不支持条件写：分片索引已保底，主索引无条件合并写
                    Log.w(TAG, "conditional write unsupported, shard fallback: ${e.message}")
                    client.putObject(indexKey, payload, "application/json")
                    true
                }
                if (!indexWritten) {
                    Log.w(TAG, "index conditional write conflict, retry $attempt")
                }
            }
            if (!indexWritten) {
                throw IOException(
                    "S3 index kept changing during push (concurrent device?); " +
                        "shard index saved, please retry sync."
                )
            }

            // 9. per-note 基线：成功条目推进，失败/缺附件条目隔离待重试
            val baselineUpdates = mutableMapOf<String, SyncIdentityStore.NoteBaseline>()
            liveNotes.forEach { bean ->
                val uuid = uuidByNoteId.getValue(bean.note.noteId)
                if (uuid !in failedUuids && !failureRecords.containsKey(uuid)) {
                    baselineUpdates[uuid] = NoteSyncState(
                        uuid, bean.note.updateTime,
                        BackUp.beanHash(bean, uuidByNoteId),
                    ).toBaseline()
                }
            }
            mergedDeleted.forEach { (uuid, deletedAt) ->
                if (!failureRecords.containsKey(uuid)) {
                    baselineUpdates[uuid] = NoteSyncState(
                        uuid, deletedAt, deleted = true,
                    ).toBaseline()
                }
            }
            identity.mergeBaselines(baselineUpdates)
            identity.clearFailures(baselineUpdates.keys)
            identity.clearDirty(baselineUpdates.keys)
            if (failureRecords.isNotEmpty()) {
                identity.recordFailures(failureRecords)
            }
            identity.gc()

            // 10. 全量打包快照（缓存，失败降级不堵同步；恢复端缺条目逐个补拉）
            if (fullScan) {
                runCatching {
                    uploadSnapshot(
                        client, prefix,
                        liveNotes.filter {
                            uuidByNoteId.getValue(it.note.noteId) !in failedUuids
                        }.map { bean ->
                            bean.toDto(
                                uuidByNoteId.getValue(bean.note.noteId),
                                uuidByNoteId,
                                plansByUuid[uuidByNoteId.getValue(bean.note.noteId)]
                                    .orEmpty(),
                            )
                        },
                        libraryId,
                    )
                }.onFailure { e ->
                    Log.w(TAG, "snapshot upload degraded: ${e.message}")
                }
            }
            progress.report(1f, force = true)
            Log.i(TAG, "sync done: uploadedNotes=${changed.size}, " +
                "uploadedAttachments=${pendingAttachments.size}, " +
                "failures=${failures.size}, missingAttachments=$missingAttachmentCount, " +
                "cost=${System.currentTimeMillis() - started}ms")
            if (failures.isNotEmpty() || missingAttachmentCount > 0) {
                Result.failure(
                    failureList(
                        "S3 upload (isolated, will retry next sync)",
                        failures.toList() +
                            if (missingAttachmentCount > 0) {
                                listOf("$missingAttachmentCount local attachment(s) missing")
                            } else {
                                emptyList()
                            },
                    )
                )
            } else {
                Result.success(
                    S3SyncResult(
                        noteCount = changed.size,
                        attachmentCount = pendingAttachments.size,
                        missingAttachmentCount = 0,
                        skippedDeletedCount = skippedDeleted.size,
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "sync failed", e)
            Result.failure(e)
        }
    }

    /** 旧格式附件 key（attachments/file/{date}/{noteId}/{fileName}），供迁移期复用判定。 */
    private fun legacyAttachmentKey(prefix: String, plan: AttachmentPlan): String =
        "${prefix}attachments/file/${plan.dateDir}/${plan.noteId}/${plan.file.name}"

    /**
     * 收集笔记附件计划：key 为 attachments/file/{date}/{uuid}/{cloudFileName}。
     * 同笔记同名附件（不同路径）用内容哈希后缀区分 cloudFileName，不再互相覆盖。
     * 返回 (计划列表, 本地缺失文件清单)。
     */
    private fun collectAttachmentEntries(
        notes: List<NoteShowBean>,
        prefix: String,
        uuidByNoteId: Map<Long, String>,
    ): Pair<List<AttachmentPlan>, List<String>> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val result = mutableListOf<AttachmentPlan>()
        val missing = mutableListOf<String>()
        notes.forEach { bean ->
            val uuid = uuidByNoteId.getValue(bean.note.noteId)
            val dateDir = dateFmt.format(Date(bean.note.createTime))
            val attachments = bean.note.attachments.filter { it.path.isNotBlank() }
            val nameCounts = attachments.groupingBy { File(it.path).name }.eachCount()
            attachments.forEach { attachment ->
                val file = File(attachment.path)
                if (!file.exists() || !file.isFile) {
                    missing.add("note $uuid attachment ${attachment.path}")
                    return@forEach
                }
                val cloudFileName = if ((nameCounts[file.name] ?: 0) > 1) {
                    val hash = sha256Hex(file).take(8)
                    val base = file.nameWithoutExtension
                    val ext = file.extension
                    if (ext.isBlank()) "$base-$hash" else "$base-$hash.$ext"
                } else {
                    file.name
                }
                result.add(
                    AttachmentPlan(
                        key = "${prefix}attachments/file/$dateDir/$uuid/$cloudFileName",
                        file = file,
                        uuid = uuid,
                        cloudFileName = cloudFileName,
                        noteId = bean.note.noteId,
                        dateDir = dateDir,
                    )
                )
            }
        }
        return result to missing
    }

    private fun NoteShowBean.toDto(
        uuid: String,
        uuidByNoteId: Map<Long, String>,
        plans: List<AttachmentPlan>,
    ): S3NoteDto {
        val planByPath = plans.associateBy { it.file.absolutePath }
        return S3NoteDto(
            uuid = uuid,
            noteId = note.noteId,
            title = note.noteTitle,
            content = note.content,
            locationInfo = note.locationInfo,
            weatherInfo = note.weatherInfo,
            city = note.city,
            createTime = note.createTime,
            updateTime = note.updateTime,
            isCollected = note.isCollected,
            parentUuid = note.parentNoteId?.let { parentId ->
                uuidByNoteId[parentId] ?: identity.peekUuid(parentId)
            },
            parentNoteId = note.parentNoteId,
            attachments = note.attachments
                .filter { it.path.isNotBlank() }
                .map { attachment ->
                    val file = File(attachment.path)
                    val plan = planByPath[file.absolutePath]
                    S3AttachmentDto(
                        type = attachment.type.name,
                        fileName = file.name,
                        description = attachment.description,
                        cloudFileName = plan?.cloudFileName ?: file.name,
                        size = if (file.exists()) file.length() else 0L,
                        sha256 = plan?.sha256.orEmpty(),
                    )
                },
            tags = tagList.map { it.tag },
            pinnedTags = tagList.filter { it.isCollected }.map { it.tag },
            hash = BackUp.beanHash(this, uuidByNoteId),
        )
    }

    /** 流式上传 gzip 快照：JSON 直接编码进 gzip 临时文件，避免三份全量拷贝。 */
    @OptIn(ExperimentalSerializationApi::class)
    private fun uploadSnapshot(
        client: S3Client, prefix: String, dtos: List<S3NoteDto>,
        libraryId: String = "",
    ) {
        val tmp = File(context.cacheDir, "s3-snapshot-${System.currentTimeMillis()}.json.gz")
        try {
            GZIPOutputStream(tmp.outputStream().buffered()).use { gz ->
                json.encodeToStream(
                    S3NoteSnapshot.serializer(),
                    S3NoteSnapshot(
                        notes = dtos, libraryId = libraryId,
                        updatedAt = System.currentTimeMillis(),
                    ),
                    gz,
                )
            }
            client.putObject("${prefix}sync/snapshot.json.gz", tmp, "application/gzip")
        } finally {
            tmp.delete()
        }
    }

    /** 流式下载并解码 gzip 快照；失败抛异常由调用方决定回退或中止。 */
    @OptIn(ExperimentalSerializationApi::class)
    private fun downloadSnapshot(client: S3Client, prefix: String): List<S3NoteDto> {
        val tmp = File(context.cacheDir, "s3-snapshot-dl-${System.currentTimeMillis()}.json.gz")
        try {
            client.downloadToFile("${prefix}sync/snapshot.json.gz", tmp)
            return GZIPInputStream(tmp.inputStream().buffered()).use { input ->
                val snapshot = json.decodeFromStream(S3NoteSnapshot.serializer(), input)
                if (snapshot.version > 2) {
                    throw IOException(
                        "Cloud snapshot was written by a newer IdeaMemo version; " +
                            "please upgrade the app before syncing."
                    )
                }
                snapshot.notes
            }
        } finally {
            tmp.delete()
        }
    }

    // ---- 恢复（拉取） ----

    /**
     * 从云端恢复：按 UUID 身份合并（本地映射落回 noteId，查不到新建，
     * 绝不用远端 noteId 直接入库覆盖撞号笔记）；墓碑/回收站笔记不复活，
     * 远端墓碑把本地副本移入回收站。per-note 基线区分同条双改与异条
     * 各改，同条双改按 [mode] 处理（两份都留时本地版落冲突副本）。
     * 坏条目/缺附件隔离降级，不堵整批；成功条目逐条推进基线。
     */
    suspend fun restoreIncremental(
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
        mode: SyncMergeMode = SyncMergeMode.PULL_ONLY,
        lockedByEngine: Boolean = false,
    ): Result<Int> =
        if (lockedByEngine) {
            restoreIncrementalInternal(onProgress, onStage, mode)
        } else {
            SyncGate.mutex.withLock {
                restoreIncrementalInternal(onProgress, onStage, mode)
            }
        }

    private suspend fun restoreIncrementalInternal(
        onProgress: (Float) -> Unit = {},
        onStage: (String) -> Unit = {},
        mode: SyncMergeMode = SyncMergeMode.PULL_ONLY,
    ): Result<Int> =
        withContext(Dispatchers.IO) {
            val started = System.currentTimeMillis()
            reportStage(onStage, context.getString(R.string.s3_stage_preparing))
            val client = currentClient()
                ?: return@withContext Result.failure(IOException("S3 not configured"))
            val prefix = normalizedPrefix()
            val progress = ThrottledProgress(onProgress)
            val gate = Semaphore(6)
            val failures = ConcurrentHashMap.newKeySet<String>()
            try {
                reportStage(onStage, context.getString(R.string.s3_stage_loading_notes))
                // 清单/索引拉取失败即中止（404 索引除外，走旧格式兜底）
                val remoteAttachments = client.listObjects("${prefix}attachments/file/")
                    .associate { it.key to it.size }
                val remoteIndex = fetchMergedIndex(client, prefix).index
                val indexMap = remoteIndex?.notes.orEmpty()
                val indexHashes = remoteIndex?.noteHashes.orEmpty()
                val remoteDeleted = remoteIndex?.deleted.orEmpty()
                if (!remoteIndex?.libraryId.isNullOrBlank() &&
                    identity.peekLibraryId().isBlank()
                ) {
                    identity.adoptLibraryId(remoteIndex!!.libraryId)
                }
                identity.mergeTombstones(remoteDeleted)
                val tombstones = identity.tombstones()
                val baselines = identity.baselines()
                val baselineUpdates =
                    mutableMapOf<String, SyncIdentityStore.NoteBaseline>()
                val failureRecords = mutableMapOf<String, String>()

                val sampleIds = BackUp.sampleNoteIds()
                val liveBeans = tagNoteRepo.queryAllNoteShowBeanList()
                    .filter { it.note.noteId !in sampleIds }
                val deletedBeans = tagNoteRepo.queryDeletedMemosFlow().first()
                    .filter { it.note.noteId !in sampleIds }
                val liveById = liveBeans.associateBy { it.note.noteId }
                val deletedById = deletedBeans.associateBy { it.note.noteId }
                val mappings = identity.allMappings()
                val noteIdByUuid = mappings.entries.associate { (id, uuid) -> uuid to id }

                Log.i(TAG, "restore begin: remoteIndexNotes=${indexMap.size}, " +
                    "remoteAttachments=${remoteAttachments.size}, tombstones=${tombstones.size}")

                // 远端墓碑传播：本地仍存活且未晚于删除时间被编辑 -> 移入回收站
                var trashed = 0
                remoteDeleted.forEach { (uuid, rawDeletedAt) ->
                    val deletedAt = SyncIdentityStore.clampFuture(rawDeletedAt)
                    val localId = noteIdByUuid[uuid] ?: return@forEach
                    val bean = liveById[localId] ?: return@forEach
                    val baseline = baselines[uuid]
                    val localState = NoteSyncState(
                        uuid, bean.note.updateTime, BackUp.beanHash(bean, mappings),
                    )
                    val localChanged = baseline == null ||
                        !localState.sameAsBaseline(baseline)
                    val keepLocalEdit = localChanged && baseline != null &&
                        (mode == SyncMergeMode.KEEP_BOTH ||
                            mode == SyncMergeMode.USE_LOCAL)
                    if (!keepLocalEdit &&
                        (bean.note.updateTime <= deletedAt ||
                            mode == SyncMergeMode.USE_REMOTE || !localChanged)
                    ) {
                        runCatching {
                            // 入库前复查：同步期间本地又编辑过则不移回收站（P1-17）
                            if (BackUp.localChangedSinceSnapshot(
                                    tagNoteRepo, bean, mappings
                                )
                            ) {
                                throw IOException(
                                    "local changed during sync, will retry"
                                )
                            }
                            synchronized(this@S3BackupManager) {
                                tagNoteRepo.insertWithExplicitTags(
                                    bean.note.copy(
                                        isDeleted = true,
                                        updateTime = SyncIdentityStore.clampFuture(
                                            maxOf(deletedAt, bean.note.updateTime)
                                        ),
                                    ),
                                    bean.tagList,
                                )
                            }
                            trashed++
                            baselineUpdates[uuid] = NoteSyncState(
                                uuid, deletedAt, localState.hash, deleted = true,
                            ).toBaseline()
                            identity.clearDirty(listOf(uuid))
                        }.onFailure { e ->
                            failures.add("trash $uuid: ${e.message}")
                            failureRecords[uuid] = "trash: ${e.message}"
                        }
                    }
                }

                // 候选：UUID key 按映射比 updateTime；旧数字 key 需拉 DTO 才能认领
                val candidateUuids = mutableListOf<String>()
                val candidateLegacyIds = mutableListOf<Long>()
                indexMap.forEach { (key, remoteTime) ->
                    if (SyncIdentityStore.isUuid(key)) {
                        val deletedAt = tombstones[key] ?: 0L
                        if (deletedAt >= remoteTime) return@forEach
                        val localId = noteIdByUuid[key]
                        val localBean = localId?.let { liveById[it] ?: deletedById[it] }
                        val remoteHash = indexHashes[key]
                        val needsPull = when {
                            localBean == null -> true
                            key in identity.failures() -> true
                            remoteHash != null ->
                                remoteHash != BackUp.beanHash(localBean, mappings) ||
                                    localBean.note.isDeleted
                            else -> localBean.note.updateTime < remoteTime ||
                                localBean.note.isDeleted
                        }
                        if (needsPull) candidateUuids.add(key)
                    } else {
                        val legacyId = key.toLongOrNull() ?: return@forEach
                        val local = liveById[legacyId]?.note ?: deletedById[legacyId]?.note
                        // 本地已有映射且版本不旧于远端 = 已迁移认领，不必再拉
                        if (local != null && mappings.containsKey(legacyId) &&
                            local.updateTime >= remoteTime
                        ) {
                            return@forEach
                        }
                        candidateLegacyIds.add(legacyId)
                    }
                }

                val candidateKeys = candidateUuids.map { "${prefix}notes/$it.json" } +
                    candidateLegacyIds.map { "${prefix}notes/$it.json" }
                val pendingDtos: List<S3NoteDto> = when {
                    indexMap.isNotEmpty() && candidateKeys.isEmpty() -> emptyList()

                    // 大批量：优先快照（1 次请求流式解码），缺的逐个补拉；
                    // 快照失败回退逐个拉，不把失败当空
                    indexMap.isNotEmpty() && candidateKeys.size > 60 -> {
                        reportStage(onStage, context.getString(R.string.s3_stage_downloading_bundle))
                        val fromBundle = runCatching { downloadSnapshot(client, prefix) }
                            .onFailure { e ->
                                Log.w(TAG, "snapshot unavailable, fallback per-note: ${e.message}")
                            }.getOrNull()
                        if (fromBundle != null) {
                            val wantedUuids = candidateUuids.toHashSet()
                            val wantedLegacy = candidateLegacyIds.toHashSet()
                            val filtered = fromBundle.filter { dto ->
                                dto.effectiveUuid in wantedUuids ||
                                    (dto.uuid.isBlank() && dto.noteId in wantedLegacy)
                            }
                            val presentUuids = filtered.mapTo(HashSet()) { it.effectiveUuid }
                            val presentLegacy = filtered.filter { it.uuid.isBlank() }
                                .mapTo(HashSet()) { it.noteId }
                            val missingKeys = candidateUuids.filter { it !in presentUuids }
                                .map { "${prefix}notes/$it.json" } +
                                candidateLegacyIds.filter { it !in presentLegacy }
                                    .map { "${prefix}notes/$it.json" }
                            filtered + fetchNoteJsons(client, missingKeys, progress, failures)
                        } else {
                            fetchNoteJsons(client, candidateKeys, progress, failures)
                        }
                    }

                    indexMap.isNotEmpty() ->
                        fetchNoteJsons(client, candidateKeys, progress, failures)

                    // 无索引（旧版云端）：快照优先，否则列 notes/ 目录兜底；
                    // 两者都失败才算失败，不当空库报成功
                    else -> {
                        reportStage(onStage, context.getString(R.string.s3_stage_downloading_bundle))
                        val fromBundle = runCatching { downloadSnapshot(client, prefix) }
                            .getOrNull()
                        if (fromBundle != null) {
                            fromBundle
                        } else {
                            val noteObjects = client.listObjects("${prefix}notes/")
                                .filter { it.key.endsWith(".json") && it.size > 0 }
                            fetchNoteJsons(
                                client, noteObjects.map { it.key }, progress, failures,
                            )
                        }
                    }
                }
                Log.i(TAG, "restore notes fetched: ${pendingDtos.size}, " +
                    "cost=${System.currentTimeMillis() - started}ms")

                // 身份认领/匹配：UUID 映射 > 旧格式同 id 同 createTime >
                // 内容完全一致的未映射本地笔记（身份文件丢失时防重复导入）
                val unmappedByContent = liveBeans
                    .filter { it.note.noteId !in mappings }
                    .groupBy { Triple(it.note.createTime, it.note.noteTitle, it.note.content) }
                    .mapValues { it.value.first().note }
                data class PlannedNote(
                    val dto: S3NoteDto,
                    val uuid: String,
                    val localNote: Note?,
                    /** 计划时本地快照，入库前复查同步期间编辑用（P1-17）。 */
                    val localBean: NoteShowBean? = null,
                    val attachments: List<RestoreAttachmentPlan>,
                    val degraded: Boolean = false,
                    val dtoHash: String = "",
                    val effectiveUpdateTime: Long = 0L,
                )
                val planned = mutableListOf<PlannedNote>()
                val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                pendingDtos.forEach { dto ->
                    val uuid = dto.effectiveUuid
                    val deletedAt = tombstones[uuid] ?: 0L
                    if (deletedAt >= dto.updateTime && deletedAt > 0L &&
                        mode != SyncMergeMode.USE_REMOTE &&
                        mode != SyncMergeMode.KEEP_BOTH
                    ) {
                        return@forEach
                    }
                    val mappedId = noteIdByUuid[uuid]
                    val localNote = when {
                        mappedId != null ->
                            liveById[mappedId]?.note ?: deletedById[mappedId]?.note
                        dto.uuid.isBlank() -> {
                            val sameId = liveById[dto.noteId]?.note
                                ?: deletedById[dto.noteId]?.note
                            if (sameId != null && sameId.createTime == dto.createTime) {
                                sameId
                            } else {
                                unmappedByContent[
                                    Triple(dto.createTime, dto.title, dto.content)
                                ]
                            }
                        }
                        else -> unmappedByContent[
                            Triple(dto.createTime, dto.title, dto.content)
                        ]
                    }
                    val localBean = localNote?.let {
                        liveById[it.noteId] ?: deletedById[it.noteId]
                    }
                    val effectiveUpdateTime =
                        SyncIdentityStore.clampFuture(dto.updateTime)
                    val dtoHash = dto.hash.ifBlank {
                        SyncHash.of(
                            title = dto.title, content = dto.content,
                            tags = dto.tags, isCollected = dto.isCollected,
                            locationInfo = dto.locationInfo,
                            weatherInfo = dto.weatherInfo, city = dto.city,
                            parentUuid = dto.parentUuid,
                            attachmentNames = dto.attachments.map {
                                File(it.fileName).name
                            },
                            pinnedTags = dto.pinnedTags.orEmpty(),
                        )
                    }
                    if (dto.schemaVersion > 2) {
                        failures.add("note $uuid written by newer app version, skipped")
                        failureRecords[uuid] =
                            "newer schema v${dto.schemaVersion}, upgrade app"
                        return@forEach
                    }
                    val baseline = baselines[uuid]
                    val remoteState = NoteSyncState(uuid, effectiveUpdateTime, dtoHash)
                    val localState = localBean?.let {
                        NoteSyncState(
                            uuid, it.note.updateTime,
                            BackUp.beanHash(it, mappings),
                            deleted = it.note.isDeleted,
                        )
                    }
                    val remoteChanged = baseline == null ||
                        !remoteState.sameAsBaseline(baseline)
                    val localChanged = localState != null &&
                        (baseline == null || !localState.sameAsBaseline(baseline))
                    val bothChanged = localChanged && remoteChanged &&
                        localState?.sameContentAs(remoteState) != true
                    when {
                        localNote != null && localNote.isDeleted -> {
                            val resurrect = remoteChanged &&
                                (!localChanged ||
                                    mode == SyncMergeMode.KEEP_BOTH ||
                                    mode == SyncMergeMode.USE_REMOTE)
                            if (!resurrect) return@forEach
                        }
                        localBean != null && bothChanged -> {
                            when (mode) {
                                SyncMergeMode.PULL_ONLY,
                                SyncMergeMode.USE_LOCAL -> return@forEach
                                SyncMergeMode.KEEP_BOTH -> BackUp.createConflictCopy(
                                    tagNoteRepo, identity, localBean, uuid, mappings,
                                )
                                SyncMergeMode.USE_REMOTE -> Unit
                            }
                        }
                        localBean != null && localChanged && !remoteChanged -> {
                            identity.bind(localBean.note.noteId, uuid)
                            return@forEach
                        }
                        localBean != null && !remoteChanged && baseline != null -> {
                            identity.bind(localBean.note.noteId, uuid)
                            baselineUpdates[uuid] = remoteState.toBaseline()
                            identity.clearFailures(listOf(uuid))
                            return@forEach
                        }
                        localBean != null && baseline == null &&
                            localState?.sameContentAs(remoteState) == true -> {
                            identity.bind(localBean.note.noteId, uuid)
                            baselineUpdates[uuid] = remoteState.toBaseline()
                            return@forEach
                        }
                    }
                    // 附件计划：云端缺附件降级入库（正文先到、隔离待重试），
                    // 一端关附件上传时另一端不再永久失败
                    val dateDir = dateFmt.format(Date(dto.createTime))
                    val attachmentPlans = mutableListOf<RestoreAttachmentPlan>()
                    var degraded = false
                    dto.attachments.forEach { attachment ->
                        val type = runCatching { Attachment.Type.valueOf(attachment.type) }
                            .getOrDefault(Attachment.Type.GENERIC)
                        val fileName = File(attachment.fileName).name
                        val cloudFileName = File(
                            attachment.cloudFileName.ifBlank { attachment.fileName }
                        ).name
                        val keyCandidates = listOf(
                            "${prefix}attachments/file/$dateDir/$uuid/$cloudFileName",
                            "${prefix}attachments/file/$dateDir/${dto.noteId}/$cloudFileName",
                            "${prefix}attachments/file/$dateDir/${dto.noteId}/$fileName",
                        ).distinct()
                        val key = keyCandidates.firstOrNull { it in remoteAttachments }
                        if (key == null) {
                            val localHasIt = localBean?.note?.attachments
                                ?.any { File(it.path).name == fileName } == true
                            if (!localHasIt) {
                                degraded = true
                                val message =
                                    "remote attachment missing: ${keyCandidates.first()}"
                                failures.add(message)
                                failureRecords[uuid] = message
                            }
                            return@forEach
                        }
                        val remoteSize = remoteAttachments.getValue(key)
                        val dest = resolveRestoreDest(
                            type, dateDir, fileName, remoteSize, attachment.sha256,
                        )
                        attachmentPlans.add(
                            RestoreAttachmentPlan(
                                dto = attachment,
                                type = type,
                                key = key,
                                dest = dest.first,
                                remoteSize = remoteSize,
                                needsDownload = dest.second,
                            )
                        )
                    }
                    planned.add(
                        PlannedNote(
                            dto, uuid, localNote, localBean, attachmentPlans,
                            degraded = degraded, dtoHash = dtoHash,
                            effectiveUpdateTime = effectiveUpdateTime,
                        )
                    )
                }

                // 阶段 2：附件文件级并发下载（按 key+dest 去重）
                val downloadTasks = planned.flatMap { it.attachments }
                    .filter { it.needsDownload }
                    .distinctBy { it.key to it.dest.absolutePath }
                if (downloadTasks.isNotEmpty()) {
                    reportStage(
                        onStage,
                        context.getString(R.string.s3_stage_downloading_files, downloadTasks.size)
                    )
                }
                val failedKeys = ConcurrentHashMap.newKeySet<String>()
                val dlDone = AtomicInteger(0)
                val dlTasks = downloadTasks.map { task ->
                    async(Dispatchers.IO) {
                        gate.withPermit {
                            runCatching { client.downloadToFile(task.key, task.dest) }
                                .onFailure { e ->
                                    Log.e(TAG, "download attachment failed: ${task.key}", e)
                                    failedKeys.add(task.key)
                                    failures.add("download ${task.key}: ${e.message}")
                                }
                            if (downloadTasks.isNotEmpty()) {
                                progress.report(
                                    0.10f + 0.75f * dlDone.incrementAndGet() / downloadTasks.size
                                )
                            }
                        }
                    }
                }
                dlTasks.forEach { it.await() }

                // 阶段 3：入库。附件下载失败的条目降级入库（缺该附件），
                // 隔离记录待下轮重试，不再整条不入堵死同步
                reportStage(onStage, context.getString(R.string.s3_stage_importing))
                var imported = 0
                val parentFixes = mutableListOf<Triple<String, String, List<Tag>>>()
                planned.forEachIndexed { index, plan ->
                    val dto = plan.dto
                    val downloadDegraded =
                        plan.attachments.any { it.key in failedKeys }
                    val attachments = plan.attachments
                        .filter { it.key !in failedKeys }
                        .map { attachmentPlan ->
                            Attachment(
                                type = attachmentPlan.type,
                                path = attachmentPlan.dest.absolutePath,
                                fileName = attachmentPlan.dest.name,
                                description = attachmentPlan.dto.description
                                    .ifBlank { attachmentPlan.dest.name },
                            )
                        }
                    val note = Note(
                        noteId = plan.localNote?.noteId ?: 0L,
                        noteTitle = dto.title,
                        content = dto.content,
                        locationInfo = dto.locationInfo,
                        weatherInfo = dto.weatherInfo,
                        city = dto.city,
                        createTime = dto.createTime,
                        updateTime = plan.effectiveUpdateTime,
                        isCollected = dto.isCollected,
                        isDeleted = false,
                        parentNoteId = dto.parentUuid?.let { identity.noteIdFor(it) }
                            ?: dto.parentNoteId?.takeIf { dto.uuid.isBlank() }
                                ?.takeIf { liveById.containsKey(it) || deletedById.containsKey(it) },
                        attachments = attachments,
                    )
                    val tags = dto.tags.filter { it.isNotBlank() }
                        .map { Tag(tag = it.trim()) }
                    runCatching {
                        // 入库前复查本地行（P1-17）：附件下载期间本地
                        // 编辑/删除过这条，跳过并隔离待下轮，不整行覆盖
                        if (plan.localBean != null &&
                            BackUp.localChangedSinceSnapshot(
                                tagNoteRepo, plan.localBean, mappings
                            )
                        ) {
                            throw IOException(
                                "local changed during sync, will retry"
                            )
                        }
                        val savedId = synchronized(this@S3BackupManager) {
                            tagNoteRepo.insertWithExplicitTags(note, tags)
                        }
                        // 应用远端置顶状态（旧 DTO 无此字段时不触碰，P1-7）
                        dto.pinnedTags?.let { pinned ->
                            tagNoteRepo.applyPinnedTags(dto.tags, pinned)
                        }
                        if (savedId > 0L) identity.bind(savedId, plan.uuid)
                        identity.clearTombstone(plan.uuid)
                        imported++
                        if (!plan.degraded && !downloadDegraded) {
                            baselineUpdates[plan.uuid] = NoteSyncState(
                                plan.uuid, plan.effectiveUpdateTime, plan.dtoHash,
                            ).toBaseline()
                            identity.clearFailures(listOf(plan.uuid))
                            identity.clearDirty(listOf(plan.uuid))
                        } else if (downloadDegraded) {
                            failureRecords[plan.uuid] =
                                "attachment download failed, will retry"
                        }
                        if (dto.parentUuid != null &&
                            identity.noteIdFor(dto.parentUuid) == null
                        ) {
                            parentFixes.add(Triple(plan.uuid, dto.parentUuid!!, tags))
                        }
                    }.onFailure { e ->
                        Log.e(TAG, "import note failed: ${plan.uuid}", e)
                        failures.add("import ${plan.uuid}: ${e.message}")
                        failureRecords[plan.uuid] = "import: ${e.message}"
                    }
                    if (index % 25 == 0 || index == planned.lastIndex) {
                        progress.report(0.85f + 0.15f * (index + 1) / planned.size.coerceAtLeast(1))
                    }
                }
                // 追记父笔记可能同批导入，第二遍补 parentNoteId
                parentFixes.forEach { (uuid, parentUuid, tags) ->
                    val noteId = identity.noteIdFor(uuid) ?: return@forEach
                    val parentId = identity.noteIdFor(parentUuid) ?: return@forEach
                    val current = tagNoteRepo.queryAllNoteList()
                        .firstOrNull { it.noteId == noteId } ?: return@forEach
                    if (current.parentNoteId != parentId) {
                        runCatching {
                            if (!tagNoteRepo.setParentNoteIdGuarded(
                                    noteId, parentId, current.updateTime,
                                )
                            ) {
                                throw IOException(
                                    "local changed during sync, will retry"
                                )
                            }
                        }.onFailure { e -> failures.add("parent link $uuid: ${e.message}") }
                    }
                }

                if (baselineUpdates.isNotEmpty()) {
                    identity.mergeBaselines(baselineUpdates)
                }
                if (failureRecords.isNotEmpty()) {
                    identity.recordFailures(failureRecords)
                }
                identity.gc()
                progress.report(1f, force = true)
                Log.i(TAG, "restore done: imported=$imported, trashed=$trashed, " +
                    "failures=${failures.size}, cost=${System.currentTimeMillis() - started}ms")
                if (failures.isNotEmpty()) {
                    Result.failure(
                        failureList(
                            "S3 restore (isolated, will retry next sync)",
                            failures.toList(),
                        )
                    )
                } else {
                    Result.success(imported + trashed)
                }
            } catch (e: Exception) {
                Log.e(TAG, "restore failed", e)
                Result.failure(e)
            }
        }

    /** 同 updateTime 时比对字段/标签/附件名，只改标签等变化也要同步过来。 */
    private fun dtoDiffersFromLocal(dto: S3NoteDto, local: NoteShowBean?): Boolean {
        if (local == null) return true
        val note = local.note
        if (note.noteTitle != dto.title || note.content != dto.content ||
            note.isCollected != dto.isCollected ||
            note.locationInfo != dto.locationInfo ||
            note.weatherInfo != dto.weatherInfo || note.city != dto.city
        ) {
            return true
        }
        val localTags = local.tagList.map { it.tag.trimStart('#') }.toSet()
        val remoteTags = dto.tags.map { it.trim().trimStart('#') }.toSet()
        if (localTags != remoteTags) return true
        val localFiles = note.attachments.map { File(it.path).name }.sorted()
        val remoteFiles = dto.attachments.map { File(it.fileName).name }.sorted()
        return localFiles != remoteFiles
    }

    /**
     * 恢复附件落盘位置（确定性）：默认 file/{date}/{fileName}（录音 recordings/）；
     * 已存在且大小一致、哈希（有则）一致才复用；同名不同内容改带哈希/大小后缀的
     * 唯一名，绝不覆盖已有文件。返回 (目标文件, 是否需要下载)。
     */
    private fun resolveRestoreDest(
        type: Attachment.Type,
        dateDir: String,
        fileName: String,
        remoteSize: Long,
        sha256: String,
    ): Pair<File, Boolean> {
        val dir = if (type == Attachment.Type.AUDIO) {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                ?: context.filesDir
            File(base, "recordings").apply { mkdirs() }
        } else {
            val base = context.getExternalFilesDir(null) ?: context.filesDir
            File(base, "file/$dateDir").apply { mkdirs() }
        }
        fun reusable(file: File): Boolean =
            file.exists() && file.length() == remoteSize &&
                (sha256.isBlank() || sha256Hex(file) == sha256)
        val dest = File(dir, fileName)
        if (reusable(dest)) return dest to false
        if (!dest.exists()) return dest to true
        val suffix = sha256.take(8).ifBlank { remoteSize.toString() }
        val base = dest.nameWithoutExtension
        val ext = dest.extension
        val unique = File(dir, if (ext.isBlank()) "$base-$suffix" else "$base-$suffix.$ext")
        return unique to !reusable(unique)
    }

    /** 并发拉取指定 key 列表的笔记 JSON（8 路并发），失败记入清单不吞。 */
    private suspend fun fetchNoteJsons(
        client: S3Client,
        keys: List<String>,
        progress: ThrottledProgress,
        failures: MutableSet<String>,
    ): List<S3NoteDto> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext emptyList()
        val gate = Semaphore(8)
        val done = AtomicInteger(0)
        val tasks = keys.map { key ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    val dto = runCatching {
                        json.decodeFromString<S3NoteDto>(client.getObject(key).decodeToString())
                    }.onFailure { e ->
                        Log.e(TAG, "restore note json failed: $key", e)
                        failures.add("fetch $key: ${e.message}")
                    }.getOrNull()
                    progress.report(0.10f * done.incrementAndGet() / keys.size)
                    dto
                }
            }
        }
        tasks.mapNotNull { it.await() }
    }

    // ---- 云端数据管理 ----

    /** IdeaMemo 在云端占用的已知前缀；统计/清空只碰这些，绝不扫整个 bucket。 */
    private fun knownPrefixes(prefix: String): List<String> =
        listOf("${prefix}notes/", "${prefix}attachments/", "${prefix}sync/")

    private fun listKnownObjects(client: S3Client, prefix: String) =
        knownPrefixes(prefix).flatMap { client.listObjects(it) }

    /** 云端数据统计（只计已知前缀）。未配置或查询失败返回 null（不当空库）。 */
    suspend fun cloudStats(): S3CloudStats? = withContext(Dispatchers.IO) {
        val client = currentClient() ?: return@withContext null
        val prefix = normalizedPrefix()
        val all = runCatching { listKnownObjects(client, prefix) }.getOrNull()
            ?: return@withContext null
        S3CloudStats(
            noteCount = all.count {
                it.key.startsWith("${prefix}notes/") && it.key.endsWith(".json")
            },
            attachmentCount = all.count {
                it.key.startsWith("${prefix}attachments/")
            },
            totalBytes = all.sumOf { it.size },
        )
    }

    /**
     * 清空云端 IdeaMemo 数据：只删已知前缀 notes//attachments//sync/
     * 下的对象。prefix 为空（默认）时也绝不列删整个 bucket，共用 bucket
     * 里其他应用的数据不受影响（P0-1）。本地数据不受影响。
     */
    suspend fun clearCloud(onProgress: (Float) -> Unit = {}): Boolean =
        SyncGate.mutex.withLock {
            withContext(Dispatchers.IO) {
                val client = currentClient() ?: return@withContext false
                val prefix = normalizedPrefix()
                val all = runCatching { listKnownObjects(client, prefix) }
                    .getOrNull() ?: return@withContext false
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
                            progress.report(
                                done.incrementAndGet().toFloat() / all.size
                            )
                            ok
                        }
                    }
                }
                tasks.all { it.await() }.also { progress.report(1f, force = true) }
            }
        }

    /** 远端同步版本：合并索引的 updatedAt、笔记数、库 id 与 per-note 状态。 */
    data class RemoteSyncVersion(
        val updatedAt: Long,
        val noteCount: Int,
        val libraryId: String = "",
        val states: Map<String, NoteSyncState> = emptyMap(),
    )

    /**
     * 读取远端同步版本（主索引+分片合并）。未配置或云端从未同步返回 null；
     * 网络/凭据/版本过高错误向上抛，引擎据此区分空云端与连不上。
     */
    suspend fun remoteSyncVersion(): RemoteSyncVersion? = withContext(Dispatchers.IO) {
        val client = currentClient() ?: return@withContext null
        val prefix = normalizedPrefix()
        val index = fetchMergedIndex(client, prefix).index
            ?: return@withContext null
        val states = mutableMapOf<String, NoteSyncState>()
        index.notes.forEach { (uuid, time) ->
            if (SyncIdentityStore.isUuid(uuid)) {
                states[uuid] = NoteSyncState(
                    uuid, SyncIdentityStore.clampFuture(time),
                    index.noteHashes[uuid].orEmpty(),
                )
            }
        }
        index.deleted.forEach { (uuid, deletedAt) ->
            val existing = states[uuid]
            if (existing == null || deletedAt >= existing.updateTime) {
                states[uuid] = NoteSyncState(
                    uuid, SyncIdentityStore.clampFuture(deletedAt),
                    existing?.hash.orEmpty(), deleted = true,
                )
            }
        }
        RemoteSyncVersion(
            updatedAt = index.updatedAt,
            noteCount = index.notes.size,
            libraryId = index.libraryId,
            states = states,
        )
    }

    // ---- 自动同步 ----

    /**
     * 退出时的自动备份入口：开关开启、配置有效且未达每日上限时执行一次增量同步。
     * 若手机电脑同步引擎正以 S3 为通道（薪火开启+已选 S3+未断开），这里直接让路，
     * 由引擎的退出推送走冲突检测，绝不绕过冲突覆盖云端。
     * notes 为空时自行从数据库查询。静默执行，失败不打扰用户。
     */
    suspend fun autoBackupOnExit(notes: List<NoteShowBean>? = null) = withContext(Dispatchers.IO) {
        runCatching {
            if (!SharedPreferencesUtils.s3AutoBackup.first()) return@withContext false
            // 用户已断开同步：退出自动备份一并停跑，不再绕过断开上传含墓碑数据；
            // 手动备份不受影响。重新选择同步通道后恢复。
            if (SharedPreferencesUtils.syncDisconnected.first()) {
                return@withContext false
            }
            val selected = SharedPreferencesUtils.syncProvider.first()
            val engineOwnsS3 = SharedPreferencesUtils.proActivated.first() &&
                (selected == SyncProvider.S3.key ||
                    (selected.isBlank() &&
                        SharedPreferencesUtils.s3Configured.first() &&
                        !SharedPreferencesUtils.davLoginSuccess.first()))
            if (engineOwnsS3) return@withContext false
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
