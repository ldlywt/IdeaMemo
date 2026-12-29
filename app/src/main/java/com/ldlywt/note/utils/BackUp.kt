package com.ldlywt.note.utils

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.util.Log
import androidx.annotation.Keep
import androidx.documentfile.provider.DocumentFile
import com.ldlywt.note.App
import com.ldlywt.note.AppEntryPoint
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.Tag
import dagger.hilt.android.EntryPointAccessors
import dalvik.system.ZipPathValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.zeroturnaround.zip.ZipUtil
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object BackUp {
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
    ) = withContext(Dispatchers.IO) {
        val context = App.instance
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            exportHtmlZip(list, stream, includeAttachments, onProgress)
        }
        Unit
    }

    /**
     * 流式版整库导出（双端同步推送/冲突副本用，格式与 Uri 版完全一致：
     * IdeaMemo.html + file/{日期}/{noteId}/附件，桌面端可直接导入）。
     * 调用方负责关闭 [output]；本方法只 finish ZIP 不关闭底层流。
     */
    suspend fun exportHtmlZip(
        list: List<NoteShowBean>,
        output: java.io.OutputStream,
        includeAttachments: Boolean = true,
        onProgress: (Float) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        val total = list.size.coerceAtLeast(1)
        run {
            val buffered = BufferedOutputStream(output)
            val zipOut = ZipOutputStream(buffered)
            try {
                // 1. 生成 HTML 内容
                val htmlContent = generateHtml(list)
                val htmlEntry = ZipEntry("IdeaMemo.html")
                zipOut.putNextEntry(htmlEntry)
                zipOut.write(htmlContent.toByteArray())
                zipOut.closeEntry()
                onProgress(0.15f)

                // 2. 导出图片和录音附件
                list.forEachIndexed { index, noteShowBean ->
                    if (includeAttachments) {
                    val dateDirName = SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.ENGLISH
                    ).format(Date(noteShowBean.note.createTime))
                    noteShowBean.note.attachments
                        .filter { it.type == Attachment.Type.IMAGE || it.type == Attachment.Type.AUDIO }
                        .forEach { attachment ->
                            val file = File(attachment.path)
                            if (file.exists()) {
                                val entryPath =
                                    "file/$dateDirName/${noteShowBean.note.noteId}/${file.name}"
                                val entry = ZipEntry(entryPath)
                                zipOut.putNextEntry(entry)
                                FileInputStream(file).use { input ->
                                    input.copyTo(zipOut)
                                }
                                zipOut.closeEntry()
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
    }

    fun generateHtml(list: List<NoteShowBean>): String {
        val userName = "@Lucky"
        val exportDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
        val count = list.size

        val dateOptions = list.map {
            SimpleDateFormat(
                "yyyy-MM",
                Locale.ENGLISH
            ).format(Date(it.note.createTime))
        }
            .distinct()
            .sortedDescending()
            .joinToString("") {
                "<option value=\"$it\">$it</option>"
            }

        val tags = list.flatMap { it.tagList }.map { it.tag }.distinct().sorted().joinToString("") {
            "<option value=\"$it\">$it</option>"
        }

        val memosHtml = list.joinToString("") { noteShowBean ->
            val timeStr = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.ENGLISH
            ).format(Date(noteShowBean.note.createTime))
            val dateMonth = SimpleDateFormat(
                "yyyy-MM",
                Locale.ENGLISH
            ).format(Date(noteShowBean.note.createTime))
            val dateDirName = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.ENGLISH
            ).format(Date(noteShowBean.note.createTime))
            val contentHtml =
                noteShowBean.note.content.split("\n").joinToString("") { "<p>$it</p>" }
            val titleHtml = noteShowBean.note.noteTitle
                ?.takeIf { it.isNotBlank() }
                ?.let { "<div class=\"title\">${it.trim()}</div>" }
                ?: ""
            val tagListStr = noteShowBean.tagList.joinToString(" ") { TopicUtils.displayTag(it.tag) }
            val filesHtml =
                noteShowBean.note.attachments
                    .filter { it.type == Attachment.Type.IMAGE || it.type == Attachment.Type.AUDIO }
                    .joinToString("") { attachment ->
                        val fileName = File(attachment.path).name
                        val src = "file/$dateDirName/${noteShowBean.note.noteId}/$fileName"
                        when (attachment.type) {
                            Attachment.Type.IMAGE ->
                                "<img src=\"$src\" alt=\"memo image\" />"
                            Attachment.Type.AUDIO ->
                                "<audio controls preload=\"none\" src=\"$src\"></audio>"
                            else -> ""
                        }
                    }

            """
    <div class="memo" data-date="$dateMonth" data-tags="$tagListStr">
      <div class="time">$timeStr</div>
      $titleHtml
      <div class="content">
        $contentHtml
      </div>
      <div class="files">
        $filesHtml
      </div>
    </div>
            """.trimIndent()
        }

        return """
    <html>
      <head>
        <meta http-equiv="Content-Type" content="text/html; charset=utf-8">
        <title>IdeaMemo · 笔记导出</title>
        <style type="text/css">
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
      </head>
      <body>
        <header>
          <div class="top">
            <div class="user">
              <div class="name">$userName</div>
              <div class="date">于 $exportDate 导出 $count 条 MEMO</div>
            </div>
            <div class="filter">
              <div class='custom-select'>
                <select name="date" id="date">
                  <option value="">选择年月</option>
                  $dateOptions
                </select>
              </div>
              <div class='custom-select'>
                <select name="tag" id="tag">
                  <option value="">选择标签</option>
                  $tags
                </select>
              </div>
              <button>筛选</button>
            </div>
          </div>
        </header>
        <div class="memos">
          $memosHtml
        </div>
        <script>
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
      </body>
    </html>
        """.trimIndent()
    }

    /**
     * 还原备份中的录音文件。录音统一放在 Music/recordings 目录，
     * 与录音功能生成的文件位置保持一致。
     */
    private fun copyImportedAudio(context: Context, source: File): File {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        val recordDir = File(baseDir, "recordings").apply { mkdirs() }
        var destFile = File(recordDir, source.name)
        if (destFile.exists()) {
            destFile = File(recordDir, destFile.newName())
        }
        source.copyTo(destFile, overwrite = false)
        return destFile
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
                child is TextNode -> sb.append(child.wholeText())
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
    ): Result<Int> {
        val entryPoint =
            EntryPointAccessors.fromApplication(context, AppEntryPoint::class.java)
        val input = context.contentResolver.openInputStream(uri)
            ?: return Result.failure(Exception("Unable to open zip file"))
        return input.use {
            importFromHtmlZip(context, it, entryPoint.tagNoteRepo(), onProgress)
        }
    }

    /**
     * 导入 HTML ZIP 备份（流式版，双端同步拉取用；手动导入走 Uri 版）。
     * [dedupeExisting] 为同步拉取专用：跳过本地已存在的同款笔记
     * （创建时间秒级 + 标题 + 正文一致），整库备份式拉取可重复执行而不产生重复；
     * 同一笔记两端都改过时正文不同，两份都会保留（冲突两份都留）。
     * 手动导入保持默认 false，行为与旧版一致（照单全收）。
     */
    suspend fun importFromHtmlZip(
        context: Context,
        input: java.io.InputStream,
        tagNoteRepo: com.ldlywt.note.db.repo.TagNoteRepo,
        onProgress: (Float) -> Unit = {},
        dedupeExisting: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
            var tempDir: File? = null
            try {
                if (Build.VERSION.SDK_INT >= 34) {
                    runCatching { ZipPathValidator.clearCallback() }
                }
                val dir = File(context.cacheDir, "html_import_${System.currentTimeMillis()}")
                tempDir = dir
                dir.mkdirs()
                ZipUtil.unpack(input, dir)
                onProgress(0.1f)
                val htmlFile =
                    findFirstHtmlFileAndPrintAll(dir) ?: return@withContext Result.failure(
                        Exception("HTML file not found in zip")
                    )
                val htmlContent = htmlFile.readText()
                val document = Jsoup.parse(htmlContent)
                val memoElements = document.select(".memo")
                val parseTotal = memoElements.size.coerceAtLeast(1)

                val notes = mutableListOf<Pair<Note, List<Tag>>>()
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH)

                memoElements.forEachIndexed { index, memoElement ->
                    try {
                        val timeElement = memoElement.select(".time").first()
                        val titleElement = memoElement.select(".title").first()
                        val contentElement = memoElement.select(".content").first()
                        val filesElement = memoElement.select(".files").first()
                        val tagsAttr = memoElement.attr("data-tags")

                        val timeStr = timeElement?.text() ?: ""

                        // 处理内容中的换行：
                        // 导出时是用 <p> 标签包裹每一行，所以还原时需要将 <p> 标签转换回换行符
                        // flomo / IdeaMemo HTML 导入：递归转 Markdown，保留无序/有序列表、
                        // 分割线、标题、引用等结构（旧逻辑只取 <p> 文本，列表会被压平丢失）
                        val contentText = contentElement?.let { htmlContentToMarkdown(it) } ?: ""

                        val createTime = try {
                            dateFormat.parse(timeStr)?.time ?: System.currentTimeMillis()
                        } catch (e: Exception) {
                            System.currentTimeMillis()
                        }

                        val attachments = mutableListOf<Attachment>()
                        filesElement?.select("img")?.forEach { imgElement ->
                            val imgSrc = imgElement.attr("src")
                            // 使用相对于 HTML 文件的路径来寻找图片
                            val imgFile = File(htmlFile.parentFile, imgSrc)
                            if (imgFile.exists()) {
                                val destDir = File(
                                    context.getExternalFilesDir(null),
                                    "file/${
                                        SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(
                                            Date(createTime)
                                        )
                                    }"
                                )
                                destDir.mkdirs()
                                val destFile = File(destDir, imgFile.name)
                                imgFile.copyTo(destFile, overwrite = true)
                                attachments.add(
                                    Attachment(
                                        path = destFile.absolutePath,
                                        type = Attachment.Type.IMAGE
                                    )
                                )
                            }
                        }

                        // 还原录音附件
                        filesElement?.select("audio")?.forEach { audioElement ->
                            val audioSrc = audioElement.attr("src")
                            val audioFile = File(htmlFile.parentFile, audioSrc)
                            if (audioFile.exists()) {
                                val destFile = copyImportedAudio(context, audioFile)
                                attachments.add(
                                    Attachment(
                                        type = Attachment.Type.AUDIO,
                                        path = destFile.absolutePath,
                                        fileName = destFile.name,
                                        description = destFile.name,
                                    )
                                )
                            }
                        }

                        val tagList = tagsAttr.split(" ")
                            .filter { it.startsWith("#") }
                            .map { it.removePrefix("#") }
                            .filter { it.isNotBlank() }
                            .map { Tag(tag = it) }

                        val note = Note(
                            noteTitle = titleElement?.text()?.trim()?.ifBlank { null },
                            content = contentText,
                            createTime = createTime,
                            updateTime = createTime,
                            attachments = attachments
                        )

                        notes.add(note to tagList)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    onProgress(0.1f + 0.4f * (index + 1).toFloat() / parseTotal)
                }

                // 同步拉取去重键：HTML 里创建时间只到秒，本地原笔记带毫秒，
                // 统一截到秒比对；正文过 dedupeContentKey 规范形（分割线补空行等
                // 导入改动两边一致），标题去首尾空白。
                fun dedupeKey(note: Note): Triple<Long, String, String> = Triple(
                    note.createTime / 1000,
                    note.noteTitle?.trim().orEmpty(),
                    dedupeContentKey(note.content),
                )
                val existingKeys: MutableSet<Triple<Long, String, String>>? =
                    if (dedupeExisting) {
                        tagNoteRepo.queryAllNoteList().mapTo(mutableSetOf()) { dedupeKey(it) }
                    } else {
                        null
                    }

                var importedCount = 0
                val insertTotal = notes.size.coerceAtLeast(1)
                notes.forEachIndexed { index, (note, tagList) ->
                    try {
                        val key = dedupeKey(note)
                        if (existingKeys == null || existingKeys.add(key)) {
                            tagNoteRepo.insertWithExplicitTags(note, tagList)
                            importedCount++
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    onProgress(0.5f + 0.5f * (index + 1).toFloat() / insertTotal)
                }
                Result.success(importedCount)
            } catch (e: Exception) {
                e.printStackTrace()
                Result.failure(e)
            } finally {
                runCatching { tempDir?.deleteRecursively() }
            }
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
                if (Build.VERSION.SDK_INT >= 34) {
                    runCatching { ZipPathValidator.clearCallback() }
                }
                val dir = File(context.cacheDir, "snapnote_import_${System.currentTimeMillis()}")
                tempDir = dir
                dir.mkdirs()
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    ZipUtil.unpack(inputStream, dir)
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
                val total = mdFiles.size.coerceAtLeast(1)
                mdFiles.forEachIndexed { index, mdFile ->
                    try {
                        val parsed = parseSnapNoteFile(context, mdFile) ?: return@forEachIndexed
                        tagNoteRepo.insertWithExplicitTags(parsed.first, parsed.second)
                        importedCount++
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    onProgress(0.1f + 0.9f * (index + 1).toFloat() / total)
                }
                Result.success(importedCount)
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

    private fun parseSnapNoteFile(context: Context, mdFile: File): Pair<Note, List<Tag>>? {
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
                val imageFile = File(mdFile.parentFile, match.groupValues[2])
                if (imageFile.exists()) {
                    runCatching {
                        val destDir = File(context.getExternalFilesDir(null), "file/$dateDirName")
                        destDir.mkdirs()
                        val destFile = File(destDir, imageFile.name)
                        imageFile.copyTo(destFile, overwrite = true)
                        attachments.add(
                            Attachment(
                                type = Attachment.Type.IMAGE,
                                path = destFile.absolutePath,
                                fileName = destFile.name,
                                description = destFile.name,
                            )
                        )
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
                    stream.readBytes().toString(Charsets.UTF_8)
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
                val total = notes.size.coerceAtLeast(1)
                notes.forEachIndexed { index, (note, tagList) ->
                    try {
                        tagNoteRepo.insertWithExplicitTags(note, tagList)
                        importedCount++
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    onProgress((index + 1).toFloat() / total)
                }
                Result.success(importedCount)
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
