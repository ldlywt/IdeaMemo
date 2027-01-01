package com.ldlywt.note.utils

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.util.Log
import androidx.annotation.Keep
import androidx.documentfile.provider.DocumentFile
import com.ldlywt.note.App
import com.ldlywt.note.AppEntryPoint
import com.ldlywt.note.backup.NoteSyncState
import com.ldlywt.note.backup.SyncGate
import com.ldlywt.note.backup.SyncHash
import com.ldlywt.note.backup.SyncIdentityStore
import com.ldlywt.note.backup.SyncMergeMode
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.Tag
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.OutputStreamWriter
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackUp {
    private const val MAX_ZIP_ENTRIES = 50_000
    private const val MAX_ZIP_TOTAL_BYTES = 4L * 1024 * 1024 * 1024

    private val EXPORT_CSS = """<style type="text/css">
          * { margin: 0; padding: 0; }
          body { background: #fafafa; }
          header .logo { text-align: center; border-bottom: 1px solid #efefef; }
          header .top { display: flex; justify-content: space-between; align-items: center; }
          header .logo, header .top .user { padding: 40px 0; }
          header .top .user .name { color: #454545; font-size: 16px; }
          header .top .user .date { font-size: 12px; color: #9d9d9d; }
          header .top .filter { display: none; justify-content: space-between; align-items: center; }
          header .top .filter button { padding: 9px 10px; background: #30cf79; border-radius: 3px; color: #fff; font-size: 14px; border: none; cursor: pointer; }
          header, .memos { width: 600px; margin: 0 auto; }
          .memos h1 { margin-top: 30px; }
          .memo { margin: 20px 0; background: #fff; padding: 20px; border-radius: 6px; word-wrap: break-word; }
          .memo:hover { box-shadow: 0px 2px 10px #dddddd; }
          .memo .time { color: #8d8d8d; font-size: 12px; }
          .memo .title { color: #454545; font-size: 16px; font-weight: 600; margin: 6px 0 2px; }
          .memo .content { color: #323232; font-size: 14px; }
          .memo .content p { line-height: 1.8; min-height: 20px; margin: 0; }
          .memo .content ul, .memo .content ol { padding-inline-start: 22px; margin: 0; }
          .memo .content li { line-height: 1.8; }
          .memo .files img { max-width: 100%; border: 1px solid #e6e6e6; border-radius: 4px; margin: 6px 0; }
          .memo .files audio { display: block; width: 100%; margin: 6px 0; }
          .custom-select { position: relative; font-size: 14px; color: #9d9d9d; background: #efefef; border-radius: 3px; border: none; margin-right: 10px; }
          .custom-select select { display: none; }
          .select-selected { background: #efefef; color: #9d9d9d; }
          .select-selected:after { position: absolute; content: ""; top: 14px; right: 10px; width: 0; height: 0; border: 6px solid transparent; border-color: #7d7d7d transparent transparent transparent; }
          .select-selected.select-arrow-active:after { border-color: transparent transparent #7d7d7d transparent; top: 7px; }
          .select-items div, .select-selected { color: rgba(157, 157, 157, 1); padding: 9px 12px; font-size: 14px; color: #9d9d9d; border: none; cursor: pointer; border-radius: 3px; border: none; width: 120px; user-select: none; }
          .select-items { position: absolute; background-color: white; top: 100%; left: 0; right: 0; z-index: 99; max-height: 200px; overflow-y: auto; overflow-x: hidden; box-shadow: 0px 4px 2px #dddddd; }
          .select-items::-webkit-scrollbar { width: 5px; }
          .select-items::-webkit-scrollbar-track { background: #f1f1f1; }
          .select-items::-webkit-scrollbar-thumb { background: #888; }
          .select-hide { display: none; }
          .select-items div:hover, .same-as-selected { background-color: rgba(0, 0, 0, 0.1); }
          </style>
"""

    private val EXPORT_SCRIPT = """<script>
          (function() {
            try {
              const filterEl = document.querySelector(".filter");
              if (filterEl) {
                filterEl.style.display = "flex";
              }
            } catch (e) {}
          })();
          
          const filterBtn = document.querySelector("button");
          filterBtn.addEventListener("click", () => {
            const dateVal = document.querySelector("#date").value;
            const tagVal = document.querySelector("#tag").value;
            const memos = document.querySelectorAll(".memo");
            
            memos.forEach((memo) => {
              const memoDate = memo.getAttribute("data-date") || "";
              const memoTags = memo.getAttribute("data-tags") || "";
              const contentText = memo.querySelector(".content").innerText;
              
              const isDateMatch = !dateVal || memoDate === dateVal;
              const isTagMatch = !tagVal || memoTags.includes(tagVal) || contentText.includes(tagVal);
              
              memo.style.display = (isDateMatch && isTagMatch) ? "block" : "none";
            });
          });
          
          var x, i, j, l, ll, selElmnt, a, b, c;
          x = document.getElementsByClassName("custom-select");
          l = x.length;
          for (i = 0; i < l; i++) {
            selElmnt = x[i].getElementsByTagName("select")[0];
            ll = selElmnt.length;
            a = document.createElement("DIV");
            a.setAttribute("class", "select-selected");
            a.innerHTML = selElmnt.options[selElmnt.selectedIndex].innerHTML;
            x[i].appendChild(a);
            b = document.createElement("DIV");
            b.setAttribute("class", "select-items select-hide");
            for (j = 0; j < ll; j++) {
              c = document.createElement("DIV");
              c.innerHTML = selElmnt.options[j].innerHTML;
              c.addEventListener("click", function (e) {
                var y, i, k, s, h, sl, yl;
                s = this.parentNode.parentNode.getElementsByTagName("select")[0];
                sl = s.length;
                h = this.parentNode.previousSibling;
                for (i = 0; i < sl; i++) {
                  if (s.options[i].innerHTML == this.innerHTML) {
                    s.selectedIndex = i;
                    h.innerHTML = this.innerHTML;
                    y = this.parentNode.getElementsByClassName("same-as-selected");
                    yl = y.length;
                    for (k = 0; k < yl; k++) {
                      y[k].removeAttribute("class");
                    }
                    this.setAttribute("class", "same-as-selected");
                    break;
                  }
                }
                h.click();
              });
              b.appendChild(c);
            }
            x[i].appendChild(b);
            a.addEventListener("click", function (e) {
              e.stopPropagation();
              closeAllSelect(this);
              this.nextSibling.classList.toggle("select-hide");
              this.classList.toggle("select-arrow-active");
            });
          }
          
          function closeAllSelect(elmnt) {
            var x, y, i, xl, yl, arrNo = [];
            x = document.getElementsByClassName("select-items");
            y = document.getElementsByClassName("select-selected");
            xl = x.length;
            yl = y.length;
            for (i = 0; i < yl; i++) {
              if (elmnt == y[i]) {
                arrNo.push(i);
              } else {
                y[i].classList.remove("select-arrow-active");
              }
            }
            for (i = 0; i < xl; i++) {
              if (arrNo.indexOf(i) === -1) {
                x[i].classList.add("select-hide");
              }
            }
          }
          document.addEventListener("click", closeAllSelect);
        </script>
"""

    suspend fun exportTXTFile(
        list: List<NoteShowBean>,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        val context = App.instance
        val root = DocumentFile.fromTreeUri(context, uri) ?: return@withContext
        val ideaMemoDir = root.findFile("IdeaMemo") ?: root.createDirectory("IdeaMemo") ?: root
        val total = list.size.coerceAtLeast(1)

        list.forEachIndexed { index, noteShowBean ->
            val title = noteShowBean.note.noteTitle
            val content = noteShowBean.note.content
            var fileName = if (!title.isNullOrBlank()) {
                title.trim().take(50)
            } else {
                val snippet = if (content.length > 20) content.take(20) else content
                snippet.trim().ifBlank { "note" }
            }
            fileName = fileName.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_")
            val finalFileName = "${fileName}_${noteShowBean.note.createTime}.txt"

            val file = ideaMemoDir.createFile("text/plain", finalFileName) ?: return@forEachIndexed
            context.contentResolver.openOutputStream(file.uri)?.use { stream ->
                val writer = BufferedWriter(OutputStreamWriter(stream))
                writer.append("${noteShowBean.note.createTime.toTime()}\n")
                if (!title.isNullOrBlank()) {
                    writer.append("Title: ${title.trim()}\n")
                }
                if (!noteShowBean.note.locationInfo.isNullOrEmpty()) {
                    writer.append(noteShowBean.note.locationInfo.plus("\n"))
                }
                writer.append(noteShowBean.note.content)
                writer.close()
            }

            // Export image attachments
            val attachments =
                noteShowBean.note.attachments.filter { it.type == Attachment.Type.IMAGE }
            if (attachments.isNotEmpty()) {
                val fileDir = ideaMemoDir.findFile("file") ?: ideaMemoDir.createDirectory("file")
                ?: ideaMemoDir
                val dateDirName = SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.ENGLISH
                ).format(Date(noteShowBean.note.createTime))
                val dateDir =
                    fileDir.findFile(dateDirName) ?: fileDir.createDirectory(dateDirName) ?: fileDir
                val noteDir = dateDir.findFile(noteShowBean.note.noteId.toString())
                    ?: dateDir.createDirectory(noteShowBean.note.noteId.toString()) ?: dateDir

                attachments.forEach { attachment ->
                    val sourceFile = File(attachment.path)
                    if (sourceFile.exists()) {
                        val destFile =
                            noteDir.createFile("image/*", sourceFile.name) ?: return@forEach
                        context.contentResolver.openOutputStream(destFile.uri)?.use { output ->
                            FileInputStream(sourceFile).use { input ->
                                input.copyTo(output)
                            }
                        }
                    }
                }
            }
            onProgress((index + 1).toFloat() / total)
        }
    }

    fun exportMarkDownFile(
        list: List<NoteShowBean>,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ) {
        val total = list.size.coerceAtLeast(1)
        App.instance.contentResolver.openOutputStream(uri)?.use { stream ->
            BufferedWriter(OutputStreamWriter(stream)).use { writer ->
                list.forEachIndexed { index, noteShowBean ->
                    val note = noteShowBean.note
                    writer.append("### ${note.createTime.toTime()}\n")
                    if (!note.noteTitle.isNullOrBlank()) {
                        writer.append("<!-- title: ${note.noteTitle!!.trim().replace("\n", " ")} -->\n")
                    }
                    if (!note.locationInfo.isNullOrEmpty()) {
                        writer.append(note.locationInfo.plus("\n"))
                    }
                    writer.append(note.content)
                    writer.append("\n\n")
                    onProgress((index + 1).toFloat() / total)
                }
            }
        }
    }

    suspend fun exportHtmlZip(
        list: List<NoteShowBean>,
        uri: Uri,
        includeAttachments: Boolean = true,
        onProgress: (Float) -> Unit = {}
    ) = SyncGate.mutex.withLock {
        withContext(Dispatchers.IO) {
            val context = App.instance
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                exportHtmlZip(list, stream, includeAttachments, onProgress)
            }
            Unit
        }
    }

    /**
     * 流式版整库导出（双端同步推送/冲突副本用，格式与 Uri 版一致：
     * IdeaMemo.html + file/{日期}/{noteId}/附件，桌面端可直接导入）。
     * HTML 带同步元数据（UUID/updateTime/收藏/位置/追记关系/墓碑），
     * 正文与属性全部转义，含 <div>/<script> 的笔记往返不损坏、不执行。
     * [failOnMissingAttachments] 为同步推送专用：本地附件缺失即抛错，
     * 不把不完整的包推上云端推进基线；手动导出保持尽量导出。
     * 调用方负责关闭 [output]；本方法只 finish ZIP 不关闭底层流。
     */
    suspend fun exportHtmlZip(
        list: List<NoteShowBean>,
        output: java.io.OutputStream,
        includeAttachments: Boolean = true,
        onProgress: (Float) -> Unit = {},
        failOnMissingAttachments: Boolean = false
    ) = withContext(Dispatchers.IO) {
        // 示例笔记（待询问清/留期间）不进任何导出/同步包，不污染其他设备
        val sampleIds = sampleNoteIds()
        @Suppress("NAME_SHADOWING")
        val list = list.filter { it.note.noteId !in sampleIds }
        if (includeAttachments && failOnMissingAttachments) {
            val missing = list.flatMap { bean ->
                bean.note.attachments
                    .filter { it.path.isNotBlank() && !File(it.path).isFile }
                    .map { "note ${bean.note.noteId} attachment ${it.path}" }
            }
            if (missing.isNotEmpty()) {
                throw IOException(
                    "Local attachments missing (${missing.size}): " +
                        missing.take(10).joinToString("; ")
                )
            }
        }
        val total = list.size.coerceAtLeast(1)
        val buffered = BufferedOutputStream(output)
        val zipOut = ZipOutputStream(buffered)
        try {
            // 1. 流式生成 HTML（不整份进内存）
            zipOut.putNextEntry(ZipEntry("IdeaMemo.html"))
            val writer = BufferedWriter(OutputStreamWriter(zipOut, Charsets.UTF_8))
            writeHtml(
                list, writer,
                includeSyncMetadata = true,
                tombstones = collectTombstones(),
            )
            writer.flush()
            zipOut.closeEntry()
            onProgress(0.15f)

            // 2. 导出全部类型附件（图片/录音/视频/文件），同笔记同名用哈希后缀区分
            val writtenEntries = mutableSetOf<String>()
            list.forEachIndexed { index, noteShowBean ->
                if (includeAttachments) {
                    val dateDirName = SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.ENGLISH
                    ).format(Date(noteShowBean.note.createTime))
                    val exportNames = exportAttachmentNames(noteShowBean)
                    noteShowBean.note.attachments
                        .filter { it.path.isNotBlank() }
                        .forEach { attachment ->
                            val file = File(attachment.path)
                            if (file.isFile) {
                                val entryPath = "file/$dateDirName/" +
                                    "${noteShowBean.note.noteId}/" +
                                    (exportNames[file.absolutePath] ?: file.name)
                                if (writtenEntries.add(entryPath)) {
                                    zipOut.putNextEntry(ZipEntry(entryPath))
                                    FileInputStream(file).use { input ->
                                        input.copyTo(zipOut, 64 * 1024)
                                    }
                                    zipOut.closeEntry()
                                }
                            }
                        }
                }
                onProgress(0.15f + 0.85f * (index + 1).toFloat() / total)
            }
        } finally {
            // 只 finish 不 close：底层流由调用方关闭，但缓冲层必须刷到底
            zipOut.finish()
            buffered.flush()
        }
    }

    /**
     * 导出用墓碑：身份库已有墓碑 + 回收站笔记（peek/派生 UUID，删除时间取
     * 笔记 updateTime），合并后写回身份库，WebDAV 拉取端据此不复活已删笔记。
     */
    private suspend fun collectTombstones(): Map<String, Long> {
        val identity = SyncIdentityStore(App.instance)
        val sampleIds = sampleNoteIds()
        val tombstones = identity.tombstones().toMutableMap()
        runCatching {
            val entryPoint =
                EntryPointAccessors.fromApplication(App.instance, AppEntryPoint::class.java)
            val repo = entryPoint.tagNoteRepo()
            val deletedBeans = repo.queryDeletedMemosFlow().first()
            deletedBeans.forEach { bean ->
                if (bean.note.noteId in sampleIds) return@forEach
                val uuid = identity.peekUuid(bean.note.noteId)
                    ?: SyncIdentityStore.legacyUuid(bean.note.noteId, bean.note.createTime)
                tombstones[uuid] = maxOf(tombstones[uuid] ?: 0L, bean.note.updateTime)
            }
            // 彻底删除检测（P1-1）：映射里有、活笔记与回收站都没有 = 已彻底
            // 删除（可能发生在墓碑钩子上线前或身份库恢复后），补记墓碑并解绑，
            // 手动备份包同样带墓碑，不再漏传播。示例笔记不记。
            val aliveIds = repo.queryAllNoteList().mapTo(HashSet()) { it.noteId } +
                deletedBeans.map { it.note.noteId }
            identity.allMappings().forEach { (noteId, uuid) ->
                if (noteId !in aliveIds && noteId !in sampleIds) {
                    val at = System.currentTimeMillis()
                    tombstones[uuid] = maxOf(tombstones[uuid] ?: 0L, at)
                    identity.addTombstone(uuid, at, unbindNoteId = noteId)
                }
            }
        }
        // 示例笔记的墓碑不外传
        val sampleUuids = sampleIds.mapNotNull { identity.peekUuid(it) }.toSet()
        val exportable = tombstones - sampleUuids
        identity.mergeTombstones(exportable)
        return exportable
    }

    /** 示例笔记 id：SettingsPreferences 标记为准，同步进身份库供各传输层共用。 */
    suspend fun sampleNoteIds(): Set<Long> {
        val fromPrefs = runCatching { SettingsPreferences.sampleNoteIds.first() }
            .getOrDefault(emptyList())
        val identity = SyncIdentityStore(App.instance)
        // 并集：用户选「清掉」后 prefs 标记清除，但示例（回收站中）仍应
        // 排除同步/墓碑传播，直到彻底删除时由仓库移除标记；
        // 用户选「保留」时 UI 会显式清身份库标记，示例转为普通笔记。
        val union = fromPrefs.toSet() + identity.sampleNoteIds()
        identity.setSampleNoteIds(union)
        return union
    }

    /** 本地笔记内容哈希（与 S3 DTO / WebDAV 解析共用 SyncHash 规范形）。 */
    fun beanHash(bean: NoteShowBean, mappings: Map<Long, String>): String {
        val note = bean.note
        return SyncHash.of(
            title = note.noteTitle,
            content = note.content,
            tags = bean.tagList.map { it.tag },
            isCollected = note.isCollected,
            locationInfo = note.locationInfo,
            weatherInfo = note.weatherInfo,
            city = note.city,
            parentUuid = note.parentNoteId?.let { mappings[it] },
            attachmentNames = note.attachments.filter { it.path.isNotBlank() }
                .map { File(it.path).name },
            pinnedTags = bean.tagList.filter { it.isCollected }.map { it.tag },
        )
    }

    /**
     * 入库前复查本地行是否在同步期间被改过（P1-17）：与计划时快照
     * 比 updateTime / 删除态 / 内容哈希，任一不同（含被彻底删除）
     * 都算已改，调用方跳过该条并隔离待下轮重试，不整行覆盖。
     */
    suspend fun localChangedSinceSnapshot(
        tagNoteRepo: com.ldlywt.note.db.repo.TagNoteRepo,
        snapshot: NoteShowBean,
        mappings: Map<Long, String>,
    ): Boolean {
        val fresh = tagNoteRepo.queryAnyNoteById(snapshot.note.noteId)
            ?: return true
        if (fresh.updateTime != snapshot.note.updateTime ||
            fresh.isDeleted != snapshot.note.isDeleted
        ) {
            return true
        }
        val freshTags = tagNoteRepo.getTagListByNoteId(fresh.noteId).first()
        return beanHash(NoteShowBean(fresh, freshTags), mappings) !=
            beanHash(snapshot, mappings)
    }

    /**
     * 冲突副本入库（P0-3）：同条双改时落败的本地版作为独立笔记真正入库，
     * 标题带「（冲突副本）」、打 #同步冲突副本 标签、附件与标签原样保留，
     * 新随机 UUID 不与原笔记抢身份；同一落败版重试不重复建副本。
     */
    fun createConflictCopy(
        tagNoteRepo: com.ldlywt.note.db.repo.TagNoteRepo,
        identity: SyncIdentityStore,
        local: NoteShowBean,
        originUuid: String,
        mappings: Map<Long, String>,
    ): Long {
        val loserHash = beanHash(local, mappings)
        identity.conflictCopyFor(originUuid, loserHash)?.let { copyUuid ->
            identity.noteIdFor(copyUuid)?.let { existingId ->
                if (tagNoteRepo.queryAllIncludingDeleted()
                        .any { it.noteId == existingId && !it.isDeleted }
                ) {
                    return existingId
                }
            }
        }
        val now = System.currentTimeMillis()
        val baseTitle = local.note.noteTitle?.takeIf { it.isNotBlank() }
            ?: local.note.content.lineSequence().firstOrNull { it.isNotBlank() }
                ?.trim()?.take(30)
            ?: "笔记"
        val copy = local.note.copy(
            noteId = 0L,
            noteTitle = "$baseTitle（冲突副本）",
            createTime = now,
            updateTime = now,
            isDeleted = false,
            parentNoteId = local.note.noteId,
            attachments = local.note.attachments.toList(),
        )
        val copyId = tagNoteRepo.insertWithExplicitTags(
            copy, local.tagList + Tag(tag = "同步冲突副本"),
        )
        val copyUuid = java.util.UUID.randomUUID().toString()
        identity.bind(copyId, copyUuid)
        identity.registerConflictCopy(originUuid, loserHash, copyUuid)
        return copyId
    }

    /** 同笔记同名附件的导出文件名：重名时加内容哈希后缀，避免 zip 内互相覆盖。 */
    internal fun exportAttachmentNames(bean: NoteShowBean): Map<String, String> {
        val attachments = bean.note.attachments.filter { it.path.isNotBlank() }
        val nameCounts = attachments.groupingBy { File(it.path).name }.eachCount()
        return attachments.associate { attachment ->
            val file = File(attachment.path)
            val exportName = if ((nameCounts[file.name] ?: 0) > 1 && file.isFile) {
                val hash = sha256Hex(file).take(8)
                val base = file.nameWithoutExtension
                val ext = file.extension
                if (ext.isBlank()) "$base-$hash" else "$base-$hash.$ext"
            } else {
                file.name
            }
            file.absolutePath to exportName
        }
    }

    fun generateHtml(list: List<NoteShowBean>): String {
        val writer = java.io.StringWriter()
        writeHtml(list, writer, includeSyncMetadata = false, tombstones = emptyMap())
        return writer.toString()
    }

    /**
     * 流式写导出 HTML。[includeSyncMetadata] 时每条 memo 带 data-uuid 等
     * 同步元数据并附墓碑节点；局域网分享（generateHtml）不带元数据。
     * 所有用户文本（正文/标题/标签/文件名/位置等）一律转义。
     */
    private fun writeHtml(
        list: List<NoteShowBean>,
        writer: java.io.Writer,
        includeSyncMetadata: Boolean,
        tombstones: Map<String, Long>,
    ) {
        val identity = if (includeSyncMetadata) SyncIdentityStore(App.instance) else null
        val mappings = identity?.allMappings()?.toMutableMap() ?: mutableMapOf()
        if (identity != null) {
            val newBindings = mutableMapOf<Long, String>()
            list.forEach { bean ->
                if (bean.note.noteId !in mappings) {
                    val uuid = SyncIdentityStore.legacyUuid(
                        bean.note.noteId, bean.note.createTime
                    )
                    mappings[bean.note.noteId] = uuid
                    newBindings[bean.note.noteId] = uuid
                }
            }
            identity.bindAll(newBindings)
        }
        val exportDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
        val dateOptions = list.map {
            SimpleDateFormat("yyyy-MM", Locale.ENGLISH).format(Date(it.note.createTime))
        }.distinct().sortedDescending()
        val tags = list.flatMap { it.tagList }.map { it.tag }.distinct().sorted()

        writer.append("<html>\n<head>\n")
        writer.append("<meta http-equiv=\"Content-Type\" content=\"text/html; charset=utf-8\">\n")
        writer.append("<title>IdeaMemo · 笔记导出</title>\n")
        writer.append(EXPORT_CSS)
        writer.append("</head>\n<body>\n<header>\n<div class=\"top\">\n")
        writer.append("<div class=\"user\"><div class=\"name\">@Lucky</div>")
        writer.append("<div class=\"date\">于 $exportDate 导出 ${list.size} 条 MEMO</div></div>\n")
        writer.append("<div class=\"filter\">\n")
        writer.append("<div class='custom-select'><select name=\"date\" id=\"date\">")
        writer.append("<option value=\"\">选择年月</option>")
        dateOptions.forEach {
            writer.append("<option value=\"${escapeHtml(it)}\">${escapeHtml(it)}</option>")
        }
        writer.append("</select></div>\n")
        writer.append("<div class='custom-select'><select name=\"tag\" id=\"tag\">")
        writer.append("<option value=\"\">选择标签</option>")
        tags.forEach {
            writer.append("<option value=\"${escapeHtml(it)}\">${escapeHtml(it)}</option>")
        }
        writer.append("</select></div>\n<button>筛选</button>\n</div>\n</div>\n</header>\n")
        writer.append("<div class=\"memos\">\n")

        list.forEach { noteShowBean ->
            val note = noteShowBean.note
            val timeStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH)
                .format(Date(note.createTime))
            val dateMonth = SimpleDateFormat("yyyy-MM", Locale.ENGLISH)
                .format(Date(note.createTime))
            val dateDirName = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                .format(Date(note.createTime))
            val tagListStr = noteShowBean.tagList
                .joinToString(" ") { TopicUtils.displayTag(it.tag) }
            writer.append("<div class=\"memo\" data-date=\"${escapeHtml(dateMonth)}\"")
            writer.append(" data-tags=\"${escapeHtml(tagListStr)}\"")
            if (identity != null) {
                writer.append(" data-sync-version=\"2\"")
                writer.append(" data-uuid=\"${escapeHtml(mappings[note.noteId].orEmpty())}\"")
                writer.append(
                    " data-hash=\"" + escapeHtml(beanHash(noteShowBean, mappings)) + "\""
                )
                writer.append(" data-create-time=\"${note.createTime}\"")
                writer.append(" data-update-time=\"${note.updateTime}\"")
                writer.append(" data-collected=\"${if (note.isCollected) 1 else 0}\"")
                val parentUuid = note.parentNoteId?.let { parentId ->
                    mappings[parentId] ?: identity.peekUuid(parentId)
                }
                if (!parentUuid.isNullOrBlank()) {
                    writer.append(" data-parent-uuid=\"${escapeHtml(parentUuid)}\"")
                }
                note.locationInfo?.takeIf { it.isNotBlank() }?.let {
                    writer.append(" data-location=\"${escapeHtml(it)}\"")
                }
                note.weatherInfo?.takeIf { it.isNotBlank() }?.let {
                    writer.append(" data-weather=\"${escapeHtml(it)}\"")
                }
                note.city?.takeIf { it.isNotBlank() }?.let {
                    writer.append(" data-city=\"${escapeHtml(it)}\"")
                }
                // 标签原样列表（分隔符 U+001F），含空格的标签也能往返
                val rawTags = noteShowBean.tagList.joinToString("\u001F") { it.tag }
                writer.append(" data-tags-list=\"${escapeHtml(rawTags)}\"")
                // 置顶标签（P1-7）：本笔记标签中被置顶的，恢复端据此
                // 设置置顶；属性恒写（可为空），旧包无此属性时不触碰
                val pinnedTags = noteShowBean.tagList
                    .filter { it.isCollected }
                    .joinToString("\u001F") { it.tag }
                writer.append(
                    " data-pinned-tags=\"${escapeHtml(pinnedTags)}\""
                )
            }
            writer.append(">\n")
            writer.append("<div class=\"time\">${escapeHtml(timeStr)}</div>\n")
            note.noteTitle?.takeIf { it.isNotBlank() }?.let { title ->
                writer.append("<div class=\"title\">${escapeHtml(title.trim())}</div>\n")
            }
            writer.append("<div class=\"content\">\n")
            note.content.split("\n").forEach { line ->
                writer.append("<p>${escapeHtml(line)}</p>\n")
            }
            writer.append("</div>\n<div class=\"files\">\n")
            val exportNames = exportAttachmentNames(noteShowBean)
            note.attachments.filter { it.path.isNotBlank() }.forEach { attachment ->
                val file = File(attachment.path)
                val exportName = exportNames[file.absolutePath] ?: file.name
                val src = "file/$dateDirName/${note.noteId}/$exportName"
                val attrs = "src=\"${escapeHtml(src)}\"" +
                    " data-attachment-type=\"${attachment.type.name}\"" +
                    " data-name=\"${escapeHtml(file.name)}\"" +
                    " data-desc=\"${escapeHtml(attachment.description)}\""
                when (attachment.type) {
                    Attachment.Type.IMAGE ->
                        writer.append("<img $attrs alt=\"memo image\" />\n")
                    Attachment.Type.AUDIO ->
                        writer.append("<audio controls preload=\"none\" $attrs></audio>\n")
                    Attachment.Type.VIDEO ->
                        writer.append("<video controls preload=\"none\" $attrs></video>\n")
                    else ->
                        writer.append(
                            "<a href=\"${escapeHtml(src)}\"" +
                                " data-attachment-type=\"${attachment.type.name}\"" +
                                " data-name=\"${escapeHtml(file.name)}\"" +
                                " data-desc=\"${escapeHtml(attachment.description)}\">" +
                                "${escapeHtml(file.name)}</a>\n"
                        )
                }
            }
            writer.append("</div>\n</div>\n")
        }

        // 删除墓碑（隐藏节点）：拉取端据此跳过/移入回收站，不复活已删笔记
        tombstones.forEach { (uuid, deletedAt) ->
            writer.append(
                "<div class=\"tombstone\" hidden data-uuid=\"${escapeHtml(uuid)}\"" +
                    " data-deleted-at=\"$deletedAt\"></div>\n"
            )
        }
        writer.append("</div>\n")
        writer.append(EXPORT_SCRIPT)
        writer.append("</body>\n</html>\n")
    }

    /** HTML 文本/属性转义：正文含 <div>/<script> 等只作纯文本往返，不执行。 */
    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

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

    /**
     * 还原备份中的录音文件。录音统一放在 Music/recordings 目录，
     * 与录音功能生成的文件位置保持一致。
     */
    private fun copyImportedAudio(context: Context, source: File): File {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        val recordDir = File(baseDir, "recordings").apply { mkdirs() }
        // 同名同内容复用、同名不同内容唯一名：恢复文件名确定，不再两阶段不一致
        return copyAttachmentUnique(source, recordDir)
    }


    /**
     * HTML 正文转 Markdown（flomo 导出与 IdeaMemo 自有 HTML 共用）。
     * 列表转 `- `/`1. `、<hr> 转带空行的 `---`（避免紧贴上文被当作 Setext 二级标题）、
     * 标题/引用/代码块/表格/行内强调链接一并保留；纯 <p> 逐行还原与旧行为一致。
     */
    private fun htmlContentToMarkdown(element: Element): String {
        val blocks = mutableListOf<String>()
        appendHtmlBlocks(element, blocks)
        if (blocks.isEmpty()) return element.text().trim()
        return normalizeImportedMarkdown(blocks.joinToString("\n").trim('\n'))
    }

    private fun appendHtmlBlocks(element: Element, blocks: MutableList<String>) {
        element.childNodes().forEach { node ->
            when {
                node is TextNode -> node.text().trim().takeIf { it.isNotEmpty() }?.let { blocks.add(it) }
                node is Element -> when (node.tagName().lowercase()) {
                    "p" -> blocks.add(htmlInlineToMarkdown(node).trim())
                    "hr" -> { blocks.add(""); blocks.add("---"); blocks.add("") }
                    "h1", "h2", "h3", "h4", "h5", "h6" -> {
                        val level = node.tagName().substring(1).toIntOrNull() ?: 1
                        blocks.add("#".repeat(level) + " " + htmlInlineToMarkdown(node).trim())
                    }
                    "ul", "ol" -> blocks.addAll(htmlListToMarkdown(node, 0))
                    "blockquote" -> {
                        val inner = mutableListOf<String>()
                        appendHtmlBlocks(node, inner)
                        if (inner.isEmpty()) inner.add(htmlInlineToMarkdown(node).trim())
                        inner.forEach { line -> blocks.add(if (line.isBlank()) ">" else "> $line") }
                    }
                    "pre" -> {
                        blocks.add("```")
                        blocks.addAll(node.wholeText().trim('\n').lines())
                        blocks.add("```")
                    }
                    "table" -> node.select("tr").forEach { row ->
                        val cells = row.children().map { htmlInlineToMarkdown(it).trim().replace("|", "\\|") }
                        if (cells.isNotEmpty()) blocks.add("| " + cells.joinToString(" | ") + " |")
                    }
                    "div", "section", "article", "main", "figure", "figcaption" ->
                        appendHtmlBlocks(node, blocks)
                    "br" -> blocks.add("")
                    else -> {
                        val text = htmlInlineToMarkdown(node).trim()
                        if (text.isNotEmpty()) blocks.add(text)
                    }
                }
            }
        }
    }

    private fun htmlListToMarkdown(list: Element, depth: Int): List<String> {
        val ordered = list.tagName().equals("ol", ignoreCase = true)
        var index = list.attr("start").toIntOrNull() ?: 1
        val lines = mutableListOf<String>()
        list.children().filter { it.tagName().equals("li", ignoreCase = true) }.forEach { item ->
            val nested = item.children().filter {
                it.tagName().equals("ul", true) || it.tagName().equals("ol", true)
            }
            val own = item.clone().apply { nested.forEach { select(it.tagName()).remove() } }
            val checkbox = item.selectFirst("input[type=checkbox]")
            val marker = when {
                checkbox != null -> if (checkbox.hasAttr("checked")) "- [x] " else "- [ ] "
                ordered -> "${index++}. "
                else -> "- "
            }
            val text = htmlInlineToMarkdown(own).trim().replace("\n", "\n" + "  ".repeat(depth + 1))
            lines.add("  ".repeat(depth) + marker + text)
            nested.forEach { lines.addAll(htmlListToMarkdown(it, depth + 1)) }
        }
        return lines
    }

    private fun htmlInlineToMarkdown(node: Node): String {
        val sb = StringBuilder()
        node.childNodes().forEach { child ->
            when {
                child is TextNode -> sb.append(child.wholeText)
                child is Element -> when (child.tagName().lowercase()) {
                    "br" -> sb.append("\n")
                    "strong", "b" -> sb.append("**").append(htmlInlineToMarkdown(child).trim()).append("**")
                    "em", "i" -> sb.append("*").append(htmlInlineToMarkdown(child).trim()).append("*")
                    "del", "s", "strike" -> sb.append("~~").append(htmlInlineToMarkdown(child).trim()).append("~~")
                    "code" -> sb.append("`").append(child.text()).append("`")
                    "a" -> {
                        val text = htmlInlineToMarkdown(child).trim()
                        val href = child.attr("href").trim()
                        if (href.isNotEmpty() && text.isNotEmpty() && text != href) {
                            sb.append("[").append(text).append("](").append(href).append(")")
                        } else sb.append(text.ifEmpty { href })
                    }
                    "input" -> Unit // 任务列表勾选框由列表标记表达
                    "ul", "ol" -> Unit // 嵌套列表单独成行
                    else -> sb.append(htmlInlineToMarkdown(child))
                }
            }
        }
        return sb.toString()
    }

    /**
     * 导入 Markdown 归一化：分割线（---/***/___）前补空行。
     * 否则「正文\n---」会被 Markdown 当作 Setext 二级标题，分割线以上整段变标题（issue #87）。
     */
    private fun normalizeImportedMarkdown(text: String): String {
        val thematicBreak = Regex("^\\s{0,3}([-*_])(\\s*\\1){2,}\\s*$")
        val out = mutableListOf<String>()
        text.replace("\r\n", "\n").lines().forEach { line ->
            if (thematicBreak.matches(line) && out.lastOrNull()?.isNotBlank() == true) {
                out.add("")
            }
            out.add(line)
        }
        return out.joinToString("\n")
    }

    /**
     * 同步去重用的正文规范形：导入侧会给分割线前补空行、逐行 trim，
     * 本地原笔记没有这些改动，两边都过同一规范化再比对，
     * 否则含 `---` 的笔记每次拉取都会被当成新笔记多出一份。
     * 连续空行压成一行、逐行去首尾空白，容忍导出/导入的换行重组。
     */
    private fun dedupeContentKey(content: String): String {
        val lines = normalizeImportedMarkdown(content.trim())
            .lines()
            .map { it.trim() }
        val out = mutableListOf<String>()
        for (line in lines) {
            if (line.isEmpty() && out.lastOrNull()?.isEmpty() == true) continue
            out.add(line)
        }
        return out.joinToString("\n").trim()
    }

    @Keep
    suspend fun importFromHtmlZip(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<Int> = SyncGate.mutex.withLock {
        val entryPoint =
            EntryPointAccessors.fromApplication(context, AppEntryPoint::class.java)
        val input = context.contentResolver.openInputStream(uri)
            ?: return@withLock Result.failure(Exception("Unable to open zip file"))
        input.use {
            importFromHtmlZip(context, it, entryPoint.tagNoteRepo(), onProgress)
        }
    }

    /**
     * 安全解压：流式逐条解压并校验 canonical path 必须在目标目录内
     * （Zip Slip 防护，不关闭 Android 的 ZipPathValidator），
     * 同时限制条目数与解压总量，防 zip 炸弹打爆存储/内存。
     */
    private fun extractZipSafely(input: java.io.InputStream, dir: File) {
        val root = dir.canonicalFile
        var entries = 0
        var totalBytes = 0L
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries++
                if (entries > MAX_ZIP_ENTRIES) {
                    throw IOException("Zip has too many entries: $entries")
                }
                val dest = File(root, entry.name).canonicalFile
                if (dest != root && !dest.path.startsWith(root.path + File.separator)) {
                    throw IOException("Zip entry escapes target dir: ${entry.name}")
                }
                if (entry.isDirectory) {
                    dest.mkdirs()
                } else {
                    dest.parentFile?.mkdirs()
                    dest.outputStream().buffered().use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = zip.read(buf)
                            if (n <= 0) break
                            totalBytes += n
                            if (totalBytes > MAX_ZIP_TOTAL_BYTES) {
                                throw IOException("Zip uncompressed size too large")
                            }
                            output.write(buf, 0, n)
                        }
                    }
                }
                zip.closeEntry()
            }
        }
    }

    /** 把 HTML 里的相对路径解析到解压目录内，逃逸（../、绝对路径）返回 null。 */
    private fun resolveInside(root: File, relative: String): File? {
        val rootCanonical = root.canonicalFile
        val candidates = listOf(relative, Uri.decode(relative)).distinct()
        for (candidate in candidates) {
            if (candidate.isBlank()) continue
            val file = File(rootCanonical, candidate).canonicalFile
            if (file.path.startsWith(rootCanonical.path + File.separator)) return file
        }
        return null
    }

    /**
     * 附件落盘（唯一名）：目标已存在且内容相同（大小+哈希）则复用，
     * 同名不同内容改带哈希后缀的确定性唯一名，绝不 overwrite 已有文件。
     */
    private fun copyAttachmentUnique(source: File, destDir: File): File {
        destDir.mkdirs()
        val dest = File(destDir, source.name)
        if (!dest.exists()) {
            source.copyTo(dest, overwrite = false)
            return dest
        }
        val sourceHash = sha256Hex(source)
        if (dest.length() == source.length() && sha256Hex(dest) == sourceHash) {
            return dest
        }
        val suffix = sourceHash.take(8)
        val base = dest.nameWithoutExtension
        val ext = dest.extension
        val unique = File(destDir, if (ext.isBlank()) "$base-$suffix" else "$base-$suffix.$ext")
        if (!unique.exists()) {
            source.copyTo(unique, overwrite = false)
        } else if (unique.length() != source.length() || sha256Hex(unique) != sourceHash) {
            // 哈希后缀仍撞（极罕见）：再退到序号名
            var index = 1
            var candidate: File
            do {
                candidate = File(
                    destDir,
                    if (ext.isBlank()) "$base-$suffix-$index" else "$base-$suffix-$index.$ext"
                )
                index++
            } while (candidate.exists())
            source.copyTo(candidate, overwrite = false)
            return candidate
        }
        return unique
    }

    private data class ParsedAttachmentRef(
        val type: Attachment.Type,
        val src: String,
        val name: String,
        val description: String,
    )

    private data class ParsedMemo(
        val uuid: String,
        val title: String?,
        val content: String,
        val createTime: Long,
        val updateTime: Long,
        val hasMetadata: Boolean,
        val isCollected: Boolean,
        val locationInfo: String?,
        val weatherInfo: String?,
        val city: String?,
        val parentUuid: String?,
        val tags: List<Tag>,
        val attachmentRefs: List<ParsedAttachmentRef>,
        /** 旧包附件路径 file/{date}/{noteId}/... 里的源端 noteId，派生身份用。 */
        val sourceNoteId: Long?,
        val hash: String = "",
        val syncVersion: Int = 1,
        /** 置顶标签；null 表示旧包未带此字段，恢复时不触碰本地置顶。 */
        val pinnedTags: List<String>? = null,
    )

    /**
     * 导入 HTML ZIP 备份（流式版，双端同步拉取用；手动导入走 Uri 版）。
     * [dedupeExisting] 为同步拉取专用：按 UUID 身份认领本地笔记更新而非
     * 产生副本（电脑端改旧笔记/只改标签都能同步回来），墓碑与回收站
     * 笔记不复活；旧包无元数据时以创建时间+标题+正文判重、单候选认领编辑版。
     * per-note 基线判定同条双改与异条各改：异条自动合并，同条双改按
     * [mode] 处理（两份都留时本地版落成冲突副本笔记）。坏条目隔离记录、
     * 缺附件降级入库，不堵死整批；成功条目的基线逐条推进。
     * 手动导入（dedupeExisting=false）是恢复动作：不合并墓碑、不抢占
     * 源 UUID、不清墓碑，每条都是新随机 UUID 的独立副本，无删除传播副作用。
     */
    suspend fun importFromHtmlZip(
        context: Context,
        input: java.io.InputStream,
        tagNoteRepo: com.ldlywt.note.db.repo.TagNoteRepo,
        onProgress: (Float) -> Unit = {},
        dedupeExisting: Boolean = false,
        mode: SyncMergeMode = SyncMergeMode.PULL_ONLY
    ): Result<Int> = withContext(Dispatchers.IO) {
            var tempDir: File? = null
            try {
                val dir = File(context.cacheDir, "html_import_${System.currentTimeMillis()}")
                tempDir = dir
                dir.mkdirs()
                extractZipSafely(input, dir)
                onProgress(0.1f)
                val htmlFile =
                    findFirstHtmlFileAndPrintAll(dir) ?: return@withContext Result.failure(
                        Exception("HTML file not found in zip")
                    )
                val document = Jsoup.parse(htmlFile, Charsets.UTF_8.name())
                val memoElements = document.select(".memo")
                val parseTotal = memoElements.size.coerceAtLeast(1)
                val failures = mutableListOf<String>()
                val identity = SyncIdentityStore(context)

                // 墓碑：先记录，同步拉取时把本地副本移入回收站
                val tombstones = document.select(".tombstone[data-uuid]").mapNotNull { el ->
                    val uuid = el.attr("data-uuid").trim()
                    val deletedAt = el.attr("data-deleted-at").toLongOrNull() ?: 0L
                    if (uuid.isBlank()) null else uuid to deletedAt
                }.toMap()
                // 手动导入不合并墓碑：导入旧包不能把另一端活笔记删掉（P1-2）
                if (dedupeExisting) identity.mergeTombstones(tombstones)
                val allTombstones =
                    if (dedupeExisting) identity.tombstones() else emptyMap()

                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH)
                val parsedMemos = mutableListOf<ParsedMemo>()
                memoElements.forEachIndexed { index, memoElement ->
                    try {
                        val timeStr = memoElement.select(".time").first()?.text() ?: ""
                        val contentElement = memoElement.select(".content").first()
                        val filesElement = memoElement.select(".files").first()
                        val contentText = contentElement?.let { htmlContentToMarkdown(it) } ?: ""
                        val legacyCreateTime = try {
                            dateFormat.parse(timeStr)?.time ?: System.currentTimeMillis()
                        } catch (e: Exception) {
                            System.currentTimeMillis()
                        }
                        val createTime = memoElement.attr("data-create-time")
                            .toLongOrNull() ?: legacyCreateTime
                        val updateTime = SyncIdentityStore.clampFuture(
                            memoElement.attr("data-update-time")
                                .toLongOrNull() ?: createTime
                        )
                        val hasMetadata = memoElement.hasAttr("data-uuid") ||
                            memoElement.hasAttr("data-update-time")
                        val tagsListAttr = memoElement.attr("data-tags-list")
                        val tagList = if (tagsListAttr.isNotEmpty()) {
                            tagsListAttr.split("\u001F")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .map { Tag(tag = it) }
                        } else {
                            memoElement.attr("data-tags").split(" ")
                                .filter { it.startsWith("#") }
                                .map { it.removePrefix("#") }
                                .filter { it.isNotBlank() }
                                .map { Tag(tag = it) }
                        }
                        val attachmentRefs = mutableListOf<ParsedAttachmentRef>()
                        filesElement?.select("img, audio, video, a[data-attachment-type]")
                            ?.forEach { el ->
                                val src = el.attr("src").ifBlank { el.attr("href") }
                                if (src.isBlank()) return@forEach
                                val type = runCatching {
                                    Attachment.Type.valueOf(el.attr("data-attachment-type"))
                                }.getOrElse {
                                    when (el.tagName().lowercase()) {
                                        "audio" -> Attachment.Type.AUDIO
                                        "video" -> Attachment.Type.VIDEO
                                        "img" -> Attachment.Type.IMAGE
                                        else -> Attachment.Type.GENERIC
                                    }
                                }
                                attachmentRefs.add(
                                    ParsedAttachmentRef(
                                        type = type,
                                        src = src,
                                        name = el.attr("data-name")
                                            .ifBlank { File(src).name },
                                        description = el.attr("data-desc"),
                                    )
                                )
                            }
                        val sourceNoteId = attachmentRefs.firstNotNullOfOrNull { ref ->
                            Regex("""file/[^/]+/(\d+)/""").find(ref.src)
                                ?.groupValues?.get(1)?.toLongOrNull()
                        }
                        val pinnedTags = if (
                            memoElement.hasAttr("data-pinned-tags")
                        ) {
                            memoElement.attr("data-pinned-tags")
                                .split("\u001F")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                        } else {
                            null
                        }
                        parsedMemos.add(
                            ParsedMemo(
                                uuid = memoElement.attr("data-uuid").trim(),
                                title = memoElement.select(".title").first()
                                    ?.text()?.trim()?.ifBlank { null },
                                content = contentText,
                                createTime = createTime,
                                updateTime = updateTime,
                                hasMetadata = hasMetadata,
                                isCollected = memoElement.attr("data-collected") == "1",
                                locationInfo = memoElement.attr("data-location")
                                    .ifBlank { null },
                                weatherInfo = memoElement.attr("data-weather")
                                    .ifBlank { null },
                                city = memoElement.attr("data-city").ifBlank { null },
                                parentUuid = memoElement.attr("data-parent-uuid")
                                    .trim().ifBlank { null },
                                tags = tagList,
                                attachmentRefs = attachmentRefs,
                                sourceNoteId = sourceNoteId,
                                hash = memoElement.attr("data-hash").trim().ifBlank {
                                    SyncHash.of(
                                        title = memoElement.select(".title").first()
                                            ?.text()?.trim()?.ifBlank { null },
                                        content = contentText,
                                        tags = tagList.map { it.tag },
                                        isCollected =
                                            memoElement.attr("data-collected") == "1",
                                        locationInfo = memoElement.attr("data-location")
                                            .ifBlank { null },
                                        weatherInfo = memoElement.attr("data-weather")
                                            .ifBlank { null },
                                        city = memoElement.attr("data-city")
                                            .ifBlank { null },
                                        parentUuid = memoElement
                                            .attr("data-parent-uuid").trim()
                                            .ifBlank { null },
                                        attachmentNames =
                                            attachmentRefs.map { it.name },
                                        pinnedTags = pinnedTags.orEmpty(),
                                    )
                                },
                                syncVersion = memoElement.attr("data-sync-version")
                                    .toIntOrNull() ?: 1,
                                pinnedTags = pinnedTags,
                            )
                        )
                    } catch (e: Exception) {
                        failures.add("parse memo #${index + 1}: ${e.message}")
                    }
                    onProgress(0.1f + 0.3f * (index + 1).toFloat() / parseTotal)
                }

                if (parsedMemos.any { it.syncVersion > 2 }) {
                    return@withContext Result.failure(
                        IOException(
                            "This backup was written by a newer IdeaMemo version " +
                                "(sync format v${parsedMemos.maxOf { it.syncVersion }}); " +
                                "please upgrade the app before importing or syncing."
                        )
                    )
                }

                // 本地状态与身份映射
                val liveBeans = tagNoteRepo.queryAllNoteShowBeanList()
                val deletedBeans = tagNoteRepo.queryDeletedMemosFlow().first()
                val liveById = liveBeans.associateBy { it.note.noteId }
                val deletedById = deletedBeans.associateBy { it.note.noteId }
                val mappings = identity.allMappings()
                val noteIdByUuid = mappings.entries.associate { (id, uuid) -> uuid to id }

                val baselines = identity.baselines()
                val baselineUpdates =
                    mutableMapOf<String, SyncIdentityStore.NoteBaseline>()
                val failureRecords = mutableMapOf<String, String>()
                if (dedupeExisting) {
                    tombstones.forEach { (uuid, rawDeletedAt) ->
                        val deletedAt = SyncIdentityStore.clampFuture(rawDeletedAt)
                        val localId = noteIdByUuid[uuid] ?: return@forEach
                        val bean = liveById[localId] ?: return@forEach
                        val baseline = baselines[uuid]
                        val localState = NoteSyncState(
                            uuid, bean.note.updateTime, beanHash(bean, mappings),
                        )
                        val localChanged = baseline == null ||
                            !localState.sameAsBaseline(baseline)
                        // 同条「本地编辑 vs 远端删除」：两份都留/用本地时保留编辑，
                        // 用远端/普通拉取（本地未改）才移入回收站
                        val keepLocalEdit = localChanged && baseline != null &&
                            (mode == SyncMergeMode.KEEP_BOTH ||
                                mode == SyncMergeMode.USE_LOCAL)
                        if (!keepLocalEdit &&
                            (bean.note.updateTime <= deletedAt ||
                                mode == SyncMergeMode.USE_REMOTE || !localChanged)
                        ) {
                            runCatching {
                                // 入库前复查：同步期间本地又编辑过则不移回收站（P1-17）
                                if (localChangedSinceSnapshot(
                                        tagNoteRepo, bean, mappings
                                    )
                                ) {
                                    throw IOException(
                                        "local changed during sync, will retry"
                                    )
                                }
                                tagNoteRepo.insertWithExplicitTags(
                                    bean.note.copy(
                                        isDeleted = true,
                                        updateTime = maxOf(deletedAt, bean.note.updateTime)
                                            .let { SyncIdentityStore.clampFuture(it) },
                                    ),
                                    bean.tagList,
                                )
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
                }

                fun dedupeKey(createTime: Long, title: String?, content: String) = Triple(
                    createTime / 1000,
                    title?.trim().orEmpty(),
                    dedupeContentKey(content),
                )
                val localByDedupeKey = (liveBeans + deletedBeans)
                    .groupBy { dedupeKey(it.note.createTime, it.note.noteTitle, it.note.content) }
                val claimedLocalIds = mutableSetOf<Long>()

                // 第一遍：UUID 认领或内容完全一致认领
                val matchedLocal = arrayOfNulls<NoteShowBean>(parsedMemos.size)
                if (dedupeExisting) {
                    parsedMemos.forEachIndexed { index, memo ->
                        val byUuid = memo.uuid.takeIf { it.isNotBlank() }
                            ?.let { noteIdByUuid[it] }
                            ?.let { liveById[it] ?: deletedById[it] }
                        val byContent = localByDedupeKey[
                            dedupeKey(memo.createTime, memo.title, memo.content)
                        ]?.firstOrNull { it.note.noteId !in claimedLocalIds }
                        val matched = byUuid ?: byContent
                        if (matched != null) {
                            matchedLocal[index] = matched
                            claimedLocalIds.add(matched.note.noteId)
                        }
                    }
                    // 第二遍：旧包无元数据、内容被编辑过的单候选认领
                    // （同创建时间秒+同标题且未被认领的本地笔记只有一个）
                    parsedMemos.forEachIndexed { index, memo ->
                        if (matchedLocal[index] != null || memo.hasMetadata) return@forEachIndexed
                        val candidates = (liveBeans + deletedBeans).filter { bean ->
                            bean.note.noteId !in claimedLocalIds &&
                                bean.note.createTime / 1000 == memo.createTime / 1000 &&
                                bean.note.noteTitle?.trim().orEmpty() ==
                                memo.title?.trim().orEmpty()
                        }
                        if (candidates.size == 1) {
                            matchedLocal[index] = candidates.first()
                            claimedLocalIds.add(candidates.first().note.noteId)
                        }
                    }
                }

                var importedCount = 0
                val parentFixes = mutableListOf<Triple<String, String, List<Tag>>>()
                val importTotal = parsedMemos.size.coerceAtLeast(1)
                parsedMemos.forEachIndexed { index, memo ->
                    try {
                        val local = matchedLocal[index]
                        // 手动导入：每条都是新身份的独立副本，不认领源 UUID
                        val effectiveUuid = if (!dedupeExisting) {
                            java.util.UUID.randomUUID().toString()
                        } else {
                            memo.uuid.ifBlank {
                                memo.sourceNoteId?.let {
                                    SyncIdentityStore.legacyUuid(it, memo.createTime)
                                } ?: local?.let {
                                    mappings[it.note.noteId]
                                        ?: SyncIdentityStore.legacyUuid(
                                            it.note.noteId, it.note.createTime
                                        )
                                } ?: ""
                            }
                        }
                        if (dedupeExisting) {
                            val baseline = baselines[effectiveUuid]
                            val memoState = NoteSyncState(
                                effectiveUuid, memo.updateTime, memo.hash,
                            )
                            val localState = local?.let {
                                NoteSyncState(
                                    effectiveUuid, it.note.updateTime,
                                    beanHash(it, mappings), deleted = it.note.isDeleted,
                                )
                            }
                            val remoteChanged = baseline == null ||
                                !memoState.sameAsBaseline(baseline)
                            val localChanged = localState != null &&
                                (baseline == null ||
                                    !localState.sameAsBaseline(baseline))
                            val bothChanged = localChanged && remoteChanged &&
                                localState?.sameContentAs(memoState) != true
                            val deletedAt = allTombstones[effectiveUuid] ?: 0L
                            when {
                                // 墓碑压制：远端旧副本不复活；同条双改且选
                                // 两份都留/用远端时，远端编辑胜过本地删除
                                deletedAt > 0L && deletedAt >= memo.updateTime &&
                                    local == null &&
                                    !(remoteChanged && baseline != null &&
                                        !baseline.deleted &&
                                        (mode == SyncMergeMode.KEEP_BOTH ||
                                            mode == SyncMergeMode.USE_REMOTE)) -> {
                                    return@forEachIndexed
                                }
                                local != null && local.note.isDeleted -> {
                                    // 本地已删：远端没改不复活；双改按模式，
                                    // 普通拉取保留删除，两份都留/用远端复活编辑版
                                    val resurrect = remoteChanged &&
                                        (!localChanged ||
                                            mode == SyncMergeMode.KEEP_BOTH ||
                                            mode == SyncMergeMode.USE_REMOTE)
                                    if (!resurrect) return@forEachIndexed
                                }
                                local != null && bothChanged -> {
                                    when (mode) {
                                        SyncMergeMode.PULL_ONLY,
                                        SyncMergeMode.USE_LOCAL -> {
                                            // 同条双改不自动覆盖，留待冲突处理/推送收敛
                                            return@forEachIndexed
                                        }
                                        SyncMergeMode.KEEP_BOTH -> {
                                            createConflictCopy(
                                                tagNoteRepo, identity, local,
                                                effectiveUuid, mappings,
                                            )
                                        }
                                        SyncMergeMode.USE_REMOTE -> Unit
                                    }
                                }
                                local != null && localChanged && !remoteChanged -> {
                                    // 异条各改：远端这条没动，保留本地修改待推送，
                                    // 不被远端旧版冲掉（与时间先后无关，防时钟偏斜）
                                    if (effectiveUuid.isNotBlank()) {
                                        identity.bind(local.note.noteId, effectiveUuid)
                                    }
                                    return@forEachIndexed
                                }
                                local != null && !remoteChanged && baseline != null -> {
                                    if (effectiveUuid.isNotBlank()) {
                                        identity.bind(local.note.noteId, effectiveUuid)
                                        baselineUpdates[effectiveUuid] =
                                            memoState.toBaseline()
                                        identity.clearFailures(listOf(effectiveUuid))
                                    }
                                    return@forEachIndexed
                                }
                                local != null && !memo.hasMetadata &&
                                    dedupeKey(memo.createTime, memo.title, memo.content) ==
                                    dedupeKey(
                                        local.note.createTime, local.note.noteTitle,
                                        local.note.content
                                    ) && !parsedDiffersFromLocal(memo, local) -> {
                                    if (effectiveUuid.isNotBlank()) {
                                        identity.bind(local.note.noteId, effectiveUuid)
                                    }
                                    return@forEachIndexed
                                }
                            }
                        }

                        // 附件：路径逃逸/包内缺失降级为缺附件入库并隔离记录，
                        // 不再整条堵死；本地已有同名附件则复用本地文件
                        val attachments = mutableListOf<Attachment>()
                        var degraded = false
                        memo.attachmentRefs.forEach { ref ->
                            val source = resolveInside(
                                htmlFile.parentFile ?: dir, ref.src
                            )
                            if (source == null || !source.isFile) {
                                val localAttachment = local?.note?.attachments
                                    ?.firstOrNull { File(it.path).name == ref.name }
                                if (localAttachment != null) {
                                    attachments.add(localAttachment)
                                } else {
                                    degraded = true
                                    val message =
                                        "attachment missing in zip: ${ref.src}"
                                    failures.add(message)
                                    if (effectiveUuid.isNotBlank()) {
                                        failureRecords[effectiveUuid] = message
                                    }
                                }
                                return@forEach
                            }
                            val dest = if (ref.type == Attachment.Type.AUDIO) {
                                copyImportedAudio(context, source)
                            } else {
                                val destDir = File(
                                    context.getExternalFilesDir(null)
                                        ?: context.filesDir,
                                    "file/${SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                                        .format(Date(memo.createTime))}"
                                )
                                copyAttachmentUnique(source, destDir)
                            }
                            attachments.add(
                                Attachment(
                                    type = ref.type,
                                    path = dest.absolutePath,
                                    fileName = dest.name,
                                    description = ref.description.ifBlank { dest.name },
                                )
                            )
                        }
                        // 更新已有笔记但包里没带附件时保留本地附件，不摘引用
                        val finalAttachments =
                            if (memo.attachmentRefs.isEmpty() && local != null) {
                                local.note.attachments
                            } else {
                                attachments
                            }

                        val note = Note(
                            noteId = local?.note?.noteId ?: 0L,
                            noteTitle = memo.title,
                            content = memo.content,
                            locationInfo = memo.locationInfo ?: local?.note?.locationInfo,
                            weatherInfo = memo.weatherInfo ?: local?.note?.weatherInfo,
                            city = memo.city ?: local?.note?.city,
                            createTime = memo.createTime,
                            updateTime = if (memo.hasMetadata) {
                                memo.updateTime
                            } else if (local != null) {
                                System.currentTimeMillis()
                            } else {
                                memo.createTime
                            },
                            isCollected = if (memo.hasMetadata) {
                                memo.isCollected
                            } else {
                                local?.note?.isCollected ?: false
                            },
                            isDeleted = false,
                            parentNoteId = memo.parentUuid
                                ?.let { identity.noteIdFor(it) }
                                ?: local?.note?.parentNoteId,
                            attachments = finalAttachments,
                        )
                        // 入库前复查本地行（P1-17）：下载/解析期间本地
                        // 编辑或删除过这条，跳过并隔离待下轮，不覆盖
                        if (dedupeExisting && local != null &&
                            localChangedSinceSnapshot(tagNoteRepo, local, mappings)
                        ) {
                            failures.add(
                                "import memo #${index + 1}: " +
                                    "local changed during sync, will retry"
                            )
                            if (effectiveUuid.isNotBlank()) {
                                failureRecords[effectiveUuid] =
                                    "local changed during sync, will retry"
                            }
                            return@forEachIndexed
                        }
                        val savedId = tagNoteRepo.insertWithExplicitTags(note, memo.tags)
                        // 应用远端置顶状态（旧包无此字段时不触碰，P1-7）
                        memo.pinnedTags?.let { pinned ->
                            tagNoteRepo.applyPinnedTags(
                                memo.tags.map { it.tag }, pinned,
                            )
                        }
                        if (effectiveUuid.isNotBlank() && savedId > 0L) {
                            identity.bind(savedId, effectiveUuid)
                            if (dedupeExisting) {
                                identity.clearTombstone(effectiveUuid)
                                if (!degraded) {
                                    baselineUpdates[effectiveUuid] = NoteSyncState(
                                        effectiveUuid, note.updateTime, memo.hash,
                                    ).toBaseline()
                                    identity.clearFailures(listOf(effectiveUuid))
                                    identity.clearDirty(listOf(effectiveUuid))
                                }
                            }
                            if (memo.parentUuid != null &&
                                identity.noteIdFor(memo.parentUuid) == null
                            ) {
                                parentFixes.add(
                                    Triple(effectiveUuid, memo.parentUuid, memo.tags)
                                )
                            }
                        }
                        importedCount++
                    } catch (e: Exception) {
                        failures.add("import memo #${index + 1}: ${e.message}")
                        val key = memo.uuid.ifBlank { "memo-${index + 1}" }
                        failureRecords[key] = "import: ${e.message}"
                    }
                    onProgress(0.4f + 0.6f * (index + 1).toFloat() / importTotal)
                }
                if (baselineUpdates.isNotEmpty()) {
                    identity.mergeBaselines(baselineUpdates)
                }
                if (dedupeExisting && failureRecords.isNotEmpty()) {
                    identity.recordFailures(failureRecords)
                }

                // 追记父笔记同批导入时第二遍补 parentNoteId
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

                if (failures.isNotEmpty()) {
                    Result.failure(
                        IOException(
                            "HTML zip import failed (${failures.size}): " +
                                failures.take(10).joinToString("; ") +
                                if (failures.size > 10) "; ..." else ""
                        )
                    )
                } else {
                    Result.success(importedCount)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Result.failure(e)
            } finally {
                runCatching { tempDir?.deleteRecursively() }
            }
        }

    /** 同版本时比对字段/标签/附件名，只改标签等变化也要同步回来。 */
    private fun parsedDiffersFromLocal(memo: ParsedMemo, local: NoteShowBean): Boolean {
        val note = local.note
        if (note.noteTitle?.trim().orEmpty() != memo.title?.trim().orEmpty() ||
            dedupeContentKey(note.content) != dedupeContentKey(memo.content)
        ) {
            return true
        }
        if (memo.hasMetadata && (note.isCollected != memo.isCollected ||
                note.locationInfo != memo.locationInfo ||
                note.weatherInfo != memo.weatherInfo || note.city != memo.city)
        ) {
            return true
        }
        val localTags = local.tagList.map { it.tag.trim().trimStart('#') }.toSet()
        val remoteTags = memo.tags.map { it.tag.trim().trimStart('#') }.toSet()
        if (localTags != remoteTags) return true
        val localFiles = note.attachments.map { File(it.path).name }.sorted()
        val remoteFiles = memo.attachmentRefs.map { it.name }.sorted()
        return localFiles != remoteFiles
    }

    /**
     * Imports a SnapNote (闪念笔记) markdown export zip.
     * Each note lives in its own folder with a same-named .md file that has a
     * YAML front matter (created_at / updated_at / tags) and Markdown body.
     * Images referenced as ![](assets/images/xxx.png) are copied into app
     * storage and attached to the note.
     */
    @Keep
    suspend fun importFromSnapNoteZip(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<Int> = withContext(Dispatchers.IO) {
            var tempDir: File? = null
            try {
                val dir = File(context.cacheDir, "snapnote_import_${System.currentTimeMillis()}")
                tempDir = dir
                dir.mkdirs()
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    extractZipSafely(inputStream, dir)
                } ?: return@withContext Result.failure(Exception("Unable to open zip file"))
                onProgress(0.1f)

                val mdFiles = mutableListOf<File>()
                fun collectMd(current: File) {
                    if (current.isFile) {
                        if (current.extension.equals("md", true)) mdFiles.add(current)
                    } else if (current.isDirectory) {
                        current.listFiles()?.forEach(::collectMd)
                    }
                }
                collectMd(dir)
                if (mdFiles.isEmpty()) {
                    return@withContext Result.failure(Exception("Markdown files not found in zip"))
                }

                val entryPoint =
                    EntryPointAccessors.fromApplication(context, AppEntryPoint::class.java)
                val tagNoteRepo = entryPoint.tagNoteRepo()

                var importedCount = 0
                val failures = mutableListOf<String>()
                val total = mdFiles.size.coerceAtLeast(1)
                mdFiles.forEachIndexed { index, mdFile ->
                    try {
                        val parsed = parseSnapNoteFile(context, mdFile, dir, failures)
                            ?: return@forEachIndexed
                        val savedId = tagNoteRepo.insertWithExplicitTags(
                            parsed.first, parsed.second
                        )
                        // 手动导入绑新随机 UUID 且无基线（P1-7）：updateTime
                        // 在过去的旧笔记下次同步也会被当本地新增推送，
                        // 不靠整库时间戳、也不与源端身份抢占
                        if (savedId > 0L) {
                            SyncIdentityStore(context).bind(
                                savedId, java.util.UUID.randomUUID().toString()
                            )
                        }
                        importedCount++
                    } catch (e: Exception) {
                        failures.add("${mdFile.name}: ${e.message}")
                    }
                    onProgress(0.1f + 0.9f * (index + 1).toFloat() / total)
                }
                if (failures.isNotEmpty()) {
                    Result.failure(
                        java.io.IOException(
                            "SnapNote import failed (${failures.size}): " +
                                failures.take(10).joinToString("; ")
                        )
                    )
                } else {
                    Result.success(importedCount)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Result.failure(e)
            } finally {
                runCatching { tempDir?.deleteRecursively() }
            }
        }

    private val snapNoteImageRegex = Regex("""!\[([^\]]*)\]\(([^)]+)\)""")
    private val snapNoteInternalLinkRegex = Regex("""\[([^\]]+)\]\(snapnote://[^)]*\)""")
    private val snapNoteCommentRegex = Regex("""<!--\s*-->""")
    private val snapNoteHeadingRegex = Regex("^#\\s+.+")

    private fun parseSnapNoteTime(raw: String): Long? = runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH).parse(raw)?.time
    }.getOrNull()

    private fun parseSnapNoteFile(
        context: Context,
        mdFile: File,
        importRoot: File,
        failures: MutableList<String>,
    ): Pair<Note, List<Tag>>? {
        val lines = mdFile.readText(Charsets.UTF_8).lines()
        var frontEnd = -1
        if (lines.firstOrNull()?.trim() == "---") {
            for (i in 1 until lines.size) {
                if (lines[i].trim() == "---") {
                    frontEnd = i
                    break
                }
            }
        }

        var createdTime = System.currentTimeMillis()
        var updatedTime = createdTime
        val explicitTags = mutableListOf<Tag>()
        if (frontEnd > 0) {
            for (i in 1 until frontEnd) {
                val line = lines[i]
                val sep = line.indexOf(':')
                if (sep <= 0) continue
                val key = line.substring(0, sep).trim()
                val value = line.substring(sep + 1).trim().trim('\'', '"')
                when (key) {
                    "created_at" -> parseSnapNoteTime(value)?.let { createdTime = it }
                    "updated_at" -> parseSnapNoteTime(value)?.let { updatedTime = it }
                    "tags" -> {
                        value.trim().removePrefix("[").removeSuffix("]")
                            .split(',')
                            .map { it.trim().trim('\'', '"') }
                            .filter { it.isNotBlank() }
                            .forEach { explicitTags.add(Tag(tag = it)) }
                    }
                }
            }
        }

        var bodyLines = if (frontEnd > 0) {
            lines.subList(frontEnd + 1, lines.size).toMutableList()
        } else {
            lines.toMutableList()
        }

        var title: String? = null
        val titleIndex = bodyLines.indexOfFirst { it.matches(snapNoteHeadingRegex) }
        if (titleIndex >= 0) {
            title = bodyLines[titleIndex].substringAfter("#").trim().ifBlank { null }
            bodyLines.removeAt(titleIndex)
        }

        val attachments = mutableListOf<Attachment>()
        val dateDirName = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date(createdTime))
        bodyLines.forEachIndexed { index, line ->
            bodyLines[index] = snapNoteImageRegex.replace(line) { match ->
                val imageFile = resolveInside(
                    importRoot,
                    File(mdFile.parentFile, match.groupValues[2]).path
                        .removePrefix(importRoot.path).trimStart('/'),
                )
                if (imageFile == null) {
                    failures.add("image path escapes zip: ${match.groupValues[2]}")
                } else if (!imageFile.isFile) {
                    failures.add("image missing in zip: ${match.groupValues[2]}")
                } else {
                    runCatching {
                        val destDir = File(
                            context.getExternalFilesDir(null) ?: context.filesDir,
                            "file/$dateDirName"
                        )
                        val destFile = copyAttachmentUnique(imageFile, destDir)
                        attachments.add(
                            Attachment(
                                type = Attachment.Type.IMAGE,
                                path = destFile.absolutePath,
                                fileName = destFile.name,
                                description = destFile.name,
                            )
                        )
                    }.onFailure { e ->
                        failures.add("copy image ${imageFile.name}: ${e.message}")
                    }
                }
                ""
            }
        }

        var content = bodyLines.joinToString("\n")
        content = snapNoteInternalLinkRegex.replace(content) { it.groupValues[1] }
        content = snapNoteCommentRegex.replace(content, "")
        content = normalizeImportedMarkdown(content.trim('\n').trim())
        if (content.isBlank() && title.isNullOrBlank()) return null

        return Note(
            noteTitle = title,
            content = content,
            createTime = createdTime,
            updateTime = updatedTime,
            attachments = attachments,
        ) to explicitTags
    }

    /**
     * Imports a single Markdown or plain text file. Markdown files exported by
     * IdeaMemo contain one `### yyyy/MM/dd HH:mm` header per note; other files
     * are imported as a single note.
     */
    @Keep
    suspend fun importFromMarkdownOrText(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<Int> = withContext(Dispatchers.IO) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } ?: return@withContext Result.failure(Exception("Unable to read file"))

                val fileName = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty()
                val isMarkdown = fileName.endsWith(".md", true) ||
                        fileName.endsWith(".markdown", true)

                val notes = parseImportedNotes(text, isMarkdown)
                if (notes.isEmpty()) {
                    return@withContext Result.failure(Exception("No notes found"))
                }

                val entryPoint =
                    EntryPointAccessors.fromApplication(context, AppEntryPoint::class.java)
                val tagNoteRepo = entryPoint.tagNoteRepo()

                var importedCount = 0
                val failures = mutableListOf<String>()
                val total = notes.size.coerceAtLeast(1)
                notes.forEachIndexed { index, (note, tagList) ->
                    try {
                        val savedId = tagNoteRepo.insertWithExplicitTags(note, tagList)
                        // 同 SnapNote 导入：新随机 UUID、无基线，旧笔记可推送
                        if (savedId > 0L) {
                            SyncIdentityStore(context).bind(
                                savedId, java.util.UUID.randomUUID().toString()
                            )
                        }
                        importedCount++
                    } catch (e: Exception) {
                        failures.add("note #${index + 1}: ${e.message}")
                    }
                    onProgress((index + 1).toFloat() / total)
                }
                if (failures.isNotEmpty()) {
                    Result.failure(
                        java.io.IOException(
                            "Markdown import failed (${failures.size}): " +
                                failures.take(10).joinToString("; ")
                        )
                    )
                } else {
                    Result.success(importedCount)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Result.failure(e)
            }
        }

    private val markdownHeaderRegex =
        Regex("(?m)^###\\s+(\\d{4}[/-]\\d{2}[/-]\\d{2} \\d{2}:\\d{2}(?::\\d{2})?)\\s*$")

    private val markdownTitleRegex =
        Regex("(?m)^<!--\\s*title:\\s*(.*?)\\s*-->\\s*\\n?")

    private fun parseImportedNotes(text: String, isMarkdown: Boolean): List<Pair<Note, List<Tag>>> {
        val headers = markdownHeaderRegex.findAll(text).toList()
        if (headers.isEmpty()) {
            return listOf(parseSingleNote(text, isMarkdown))
        }

        val result = mutableListOf<Pair<Note, List<Tag>>>()
        headers.forEachIndexed { index, header ->
            val bodyStart = header.range.last + 1
            val bodyEnd = if (index + 1 < headers.size) headers[index + 1].range.first else text.length
            val body = text.substring(bodyStart, bodyEnd).trim('\n')
            val createTime = parseImportedTime(header.groupValues[1]) ?: System.currentTimeMillis()

            var title: String? = null
            var content = body
            markdownTitleRegex.find(body)?.let { match ->
                title = match.groupValues[1].trim().ifBlank { null }
                content = body.removeRange(match.range).trim('\n')
            }
            if (content.isBlank() && title == null) return@forEachIndexed

            result.add(
                Note(
                    noteTitle = title,
                    content = normalizeImportedMarkdown(content),
                    createTime = createTime,
                    updateTime = createTime
                ) to TopicUtils.getTopicListByString(content)
            )
        }
        return result
    }

    private fun parseSingleNote(text: String, isMarkdown: Boolean): Pair<Note, List<Tag>> {
        val lines = text.trim('\n').lines().toMutableList()
        var createTime = System.currentTimeMillis()
        var title: String? = null

        if (lines.isNotEmpty()) {
            parseImportedTime(lines.first().trim())?.let {
                createTime = it
                lines.removeAt(0)
            }
        }
        if (lines.isNotEmpty() && lines.first().startsWith("Title: ")) {
            title = lines.first().removePrefix("Title: ").trim().ifBlank { null }
            lines.removeAt(0)
        }
        if (title == null && isMarkdown && lines.firstOrNull()?.startsWith("# ") == true) {
            title = lines.first().removePrefix("# ").trim().ifBlank { null }
            lines.removeAt(0)
        }

        val content = normalizeImportedMarkdown(lines.joinToString("\n").trim('\n'))
        return Note(
            noteTitle = title,
            content = content,
            createTime = createTime,
            updateTime = createTime
        ) to TopicUtils.getTopicListByString(content)
    }

    private fun parseImportedTime(raw: String): Long? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        val patterns = listOf(
            "yyyy/MM/dd HH:mm",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd HH:mm:ss"
        )
        patterns.forEach { pattern ->
            runCatching {
                val format = SimpleDateFormat(pattern, Locale.ENGLISH)
                format.isLenient = false
                val parsed = format.parse(value)
                if (parsed != null && format.format(parsed) == value) {
                    return parsed.time
                }
            }
        }
        return null
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }


    fun findFirstHtmlFileAndPrintAll(dir: File): File? {
        if (!dir.exists() || !dir.isDirectory) {
            Log.i("BackUp","目录不存在或不是文件夹: ${dir.absolutePath}")
            return null
        }

        var result: File? = null

        fun dfs(current: File) {
            // 如果已经找到，就停止递归
            if (result != null) return

            Log.i("BackUp","访问: ${current.absolutePath}")

            if (current.isFile) {
                if (current.name.endsWith(".html", ignoreCase = true)) {
                    result = current
                    return
                }
            } else if (current.isDirectory) {
                current.listFiles()?.forEach { file ->
                    dfs(file)
                    if (result != null) return
                }
            }
        }

        dfs(dir)

        if (result != null) {
            Log.i("BackUp","找到HTML文件: ${result!!.absolutePath}")
        } else {
            Log.i("BackUp","未找到HTML文件")
        }

        return result
    }
}
