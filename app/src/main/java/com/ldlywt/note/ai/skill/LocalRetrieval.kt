package com.ldlywt.note.ai.skill

import com.ldlywt.note.bean.NoteShowBean
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * 本地混合检索（语义找一找 / 相关笔记 / 主题脉络共用）：
 * 全文词元（中文二元组 + 英文词）TF-IDF 式打分 + 标签命中加权 + 时间衰减。
 * 纯本地计算，不下载大模型；智谱向量仅在用户单独开启时做候选重排。
 */
object LocalRetrieval {

    private val stopWords = setOf(
        "的", "了", "是", "我", "在", "和", "就", "都", "而", "及", "与", "着", "或",
        "一个", "没有", "我们", "你们", "他们", "这个", "那个", "什么", "怎么", "为什么",
        "the", "a", "an", "is", "are", "to", "of", "and", "in", "on", "for", "with",
    )

    /** 分词：中文连续串取二元组（单字保留），英文/数字取整词，小写化。 */
    fun tokenize(text: String): Set<String> {
        val tokens = mutableSetOf<String>()
        val lower = text.lowercase()
        var i = 0
        while (i < lower.length) {
            val c = lower[i]
            when {
                c in '\u4e00'..'\u9fa5' -> {
                    var j = i
                    while (j < lower.length && lower[j] in '\u4e00'..'\u9fa5') j++
                    val run = lower.substring(i, j)
                    if (run.length == 1) {
                        tokens.add(run)
                    } else {
                        for (k in 0 until run.length - 1) tokens.add(run.substring(k, k + 2))
                    }
                    i = j
                }
                c.isLetterOrDigit() -> {
                    var j = i
                    while (j < lower.length && lower[j].isLetterOrDigit()) j++
                    val word = lower.substring(i, j)
                    if (word.length >= 2) tokens.add(word)
                    i = j
                }
                else -> i++
            }
        }
        return tokens - stopWords
    }

    fun noteText(bean: NoteShowBean, ocrText: String? = null): String = buildString {
        bean.note.noteTitle?.let { append(it).append('\n') }
        append(bean.note.content)
        bean.tagList.forEach { append('\n').append(displaySkillTag(it.tag)) }
        if (!ocrText.isNullOrBlank()) append('\n').append(ocrText)
    }

    data class Scored(val bean: NoteShowBean, val score: Double, val sharedTags: List<String>)

    /**
     * 按查询召回：全文 + 标签 + 时间混合打分。
     * [ocrTexts] 让截图 OCR 全文也能被搜到（识卡后进索引）。
     */
    fun search(
        query: String,
        notes: List<NoteShowBean>,
        ocrTexts: Map<Long, String> = emptyMap(),
        limit: Int = 12,
        excludeIds: Set<Long> = emptySet(),
    ): List<Scored> {
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty() || notes.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        // 文档频率（IDF）
        val docTokens = notes.map { bean -> tokenize(noteText(bean, ocrTexts[bean.note.noteId])) }
        val df = mutableMapOf<String, Int>()
        docTokens.forEach { tokens -> tokens.forEach { df[it] = (df[it] ?: 0) + 1 } }
        val total = notes.size.coerceAtLeast(1).toDouble()

        return notes.mapIndexedNotNull { index, bean ->
            if (bean.note.noteId in excludeIds || bean.note.isDeleted) return@mapIndexedNotNull null
            val tokens = docTokens[index]
            var score = 0.0
            queryTokens.forEach { token ->
                if (token in tokens) {
                    val idf = ln(1.0 + total / (1.0 + (df[token] ?: 0)))
                    score += 1.0 + idf
                }
            }
            // 原词整串命中（用户记得原词时排最前）
            val text = noteText(bean, ocrTexts[bean.note.noteId])
            if (query.trim().length >= 2 && text.contains(query.trim(), ignoreCase = true)) {
                score += 4.0
            }
            // 标签命中加权
            val sharedTags = bean.tagList.map { normalizeTagBase(it.tag) }
                .filter { base -> base.isNotBlank() && (base in query || tokenize(base).intersect(queryTokens).isNotEmpty()) }
            score += sharedTags.size * 2.5
            if (score <= 0.0) return@mapIndexedNotNull null
            // 时间衰减：越新略靠前，但不压过相关性（最多 +15%）
            val ageDays = ((now - bean.note.createTime).coerceAtLeast(0L)) / 86_400_000.0
            score *= 1.0 + 0.15 / (1.0 + ageDays / 90.0)
            Scored(bean, score, sharedTags)
        }.sortedByDescending { it.score }.take(limit)
    }

    /** 与目标卡相似的旧卡（相关笔记 / 分诊查重共用）。 */
    fun similarTo(
        target: NoteShowBean,
        notes: List<NoteShowBean>,
        ocrTexts: Map<Long, String> = emptyMap(),
        limit: Int = 5,
        excludePairs: Set<String> = emptySet(),
    ): List<Scored> {
        val query = noteText(target, ocrTexts[target.note.noteId])
        val targetTags = target.tagList.map { normalizeTagBase(it.tag) }.filter { it.isNotBlank() }.toSet()
        return search(query, notes, ocrTexts, limit = limit * 3, excludeIds = setOf(target.note.noteId))
            .filter { scored ->
                "${target.note.noteId}:${scored.bean.note.noteId}" !in excludePairs
            }
            .map { scored ->
                val shared = scored.bean.tagList.map { normalizeTagBase(it.tag) }
                    .filter { it in targetTags }
                // 同标签是强信号，额外加权；无共同词也可能因同标签入选由调用方阈值控制
                scored.copy(score = scored.score + shared.size * 3.0, sharedTags = shared)
            }
            .sortedByDescending { it.score }
            .take(limit)
    }

    fun cosine(a: List<Float>, b: List<Float>): Double {
        if (a.isEmpty() || b.isEmpty() || a.size != b.size) return 0.0
        var dot = 0.0; var na = 0.0; var nb = 0.0
        for (i in a.indices) {
            dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i]
        }
        if (na <= 0.0 || nb <= 0.0) return 0.0
        return dot / (sqrt(na) * sqrt(nb))
    }
}
