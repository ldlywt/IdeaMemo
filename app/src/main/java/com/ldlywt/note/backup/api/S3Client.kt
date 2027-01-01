package com.ldlywt.note.backup.api

import okhttp3.ConnectionPool
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 轻量 S3 兼容客户端（AWS Signature V4 + OkHttp）。
 * 兼容 AWS S3、Cloudflare R2、MinIO、阿里云 OSS、腾讯云 COS、七牛云等 S3 协议服务。
 * 仅实现备份所需操作：PutObject / GetObject / ListObjectsV2 / DeleteObject。
 *
 * 支持并发调用：日期格式化与签名状态均局部化，连接池允许并发请求。
 */
class S3Client(
    private val endpoint: String,
    private val region: String,
    private val bucket: String,
    private val accessKey: String,
    private val secretKey: String,
    /** true 时使用路径风格寻址（endpoint/bucket/key），MinIO 等自建服务通常需要开启。 */
    private val pathStyle: Boolean,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(300, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
        .dispatcher(okhttp3.Dispatcher().apply { maxRequests = 16; maxRequestsPerHost = 12 })
        .build()

    private val resolvedRegion = region.trim().ifBlank { "us-east-1" }

    /** AWS RFC3986 Uri 编码：仅字母数字与 -._~ 保留原样，其余转 %XX。 */
    private fun awsUriEncode(raw: String): String {
        val sb = StringBuilder()
        for (b in raw.toByteArray(Charsets.UTF_8)) {
            val c = b.toChar()
            when {
                c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '-' || c == '.' || c == '_' || c == '~' -> sb.append(c)
                else -> sb.append("%%%02X".format(b.toInt() and 0xFF))
            }
        }
        return sb.toString()
    }

    /**
     * 构建请求 URL。key 传对象键（可含 `/`），query 为已解码的参数对。
     * 全部编码由本类完成，OkHttp 只做透传。
     */
    private fun buildUrl(key: String, query: List<Pair<String, String>> = emptyList()): HttpUrl {
        val base = endpoint.trim().removeSuffix("/")
        val httpBase = if (base.startsWith("http")) base else "https://$base"
        val builder = httpBase.toHttpUrl().newBuilder()
        if (pathStyle) {
            builder.addEncodedPathSegment(awsUriEncode(bucket))
        } else {
            // 虚拟主机风格：bucket.endpoint/key
            builder.host("$bucket.${builder.build().host}")
        }
        if (key.isNotBlank()) {
            key.split('/').filter { it.isNotEmpty() }
                .forEach { builder.addEncodedPathSegment(awsUriEncode(it)) }
        }
        if (query.isNotEmpty()) {
            // AWS SigV4 要求 canonical query 按参数名（再按参数值）字典序排序
            builder.encodedQuery(
                query.sortedWith(compareBy({ it.first }, { it.second }))
                    .joinToString("&") { (k, v) -> "${awsUriEncode(k)}=${awsUriEncode(v)}" }
            )
        }
        return builder.build()
    }

    // ---- AWS SigV4 ----

    private fun hmacSha256(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(Charsets.UTF_8))
    }

    private fun sha256Hex(data: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

    /** 流式计算文件 SHA-256，避免把大附件整份读进内存。 */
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

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    /** 每次调用创建 formatter，避免 SimpleDateFormat 在并发请求下串时间导致签名失败。 */
    private fun amzDateNow(): Pair<String, String> {
        val utc = TimeZone.getTimeZone("UTC")
        val now = Date()
        val amzDate = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply { timeZone = utc }.format(now)
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = utc }.format(now)
        return amzDate to dateStamp
    }

    private fun signedRequest(
        method: String,
        url: HttpUrl,
        payloadHash: String,
        body: RequestBody? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): Request {
        val (amzDate, dateStamp) = amzDateNow()

        // 规范请求：按头名排序，host 一定要参与签名
        val hostHeader = url.host + if (url.port != 80 && url.port != 443) ":${url.port}" else ""
        val headers = sortedMapOf(
            "host" to hostHeader,
            "x-amz-content-sha256" to payloadHash,
            "x-amz-date" to amzDate,
        )
        extraHeaders.forEach { (name, value) -> headers[name.lowercase()] = value }
        val signedHeaderNames = headers.keys.joinToString(";")
        val canonicalHeaders = headers.entries.joinToString("") { "${it.key}:${it.value}\n" }

        val canonicalUri = url.encodedPath
        val canonicalQuery = url.encodedQuery.orEmpty()

        val canonicalRequest = listOf(
            method, canonicalUri, canonicalQuery, canonicalHeaders, signedHeaderNames, payloadHash
        ).joinToString("\n")

        val scope = "$dateStamp/$resolvedRegion/s3/aws4_request"
        val stringToSign = listOf(
            "AWS4-HMAC-SHA256", amzDate, scope, sha256Hex(canonicalRequest.toByteArray(Charsets.UTF_8))
        ).joinToString("\n")

        val kDate = hmacSha256("AWS4$secretKey".toByteArray(Charsets.UTF_8), dateStamp)
        val kRegion = hmacSha256(kDate, resolvedRegion)
        val kService = hmacSha256(kRegion, "s3")
        val kSigning = hmacSha256(kService, "aws4_request")
        val signature = hex(hmacSha256(kSigning, stringToSign))

        val builder = Request.Builder()
            .url(url)
            .method(method, body)
            .header("x-amz-date", amzDate)
            .header("x-amz-content-sha256", payloadHash)
            .header(
                "Authorization",
                "AWS4-HMAC-SHA256 Credential=$accessKey/$scope, SignedHeaders=$signedHeaderNames, Signature=$signature"
            )
        extraHeaders.forEach { (name, value) -> builder.header(name, value) }
        return builder.build()
    }

    private fun emptyPayloadRequest(method: String, url: HttpUrl): Request =
        signedRequest(method, url, sha256Hex(ByteArray(0)), null)

    private fun execute(request: Request): okhttp3.Response {
        val resp = client.newCall(request).execute()
        if (!resp.isSuccessful) {
            val body = try { resp.body?.string().orEmpty().take(300) } catch (_: Exception) { "" }
            val code = resp.code
            resp.close()
            throw IOException("HTTP $code: $body")
        }
        return resp
    }

    /** 根据扩展名推断 Content-Type，便于云端直接预览图片 / 播放语音。 */
    private fun contentTypeOf(name: String): String = when (
        name.substringAfterLast('.', "").lowercase(Locale.US)
    ) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "heic", "heif" -> "image/heic"
        "m4a" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "aac" -> "audio/aac"
        "ogg" -> "audio/ogg"
        "amr" -> "audio/amr"
        "mp4", "m4v" -> "video/mp4"
        "mov" -> "video/quicktime"
        "3gp" -> "video/3gpp"
        "json" -> "application/json"
        "txt", "md" -> "text/plain"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        else -> "application/octet-stream"
    }

    /** 上传对象，失败抛 IOException。 */
    fun putObject(key: String, data: ByteArray, contentType: String = "application/octet-stream") {
        val url = buildUrl(key)
        val body = data.toRequestBody(contentType.toMediaType())
        execute(signedRequest("PUT", url, sha256Hex(data), body)).close()
    }

    /** 上传本地文件：流式计算签名哈希 + 流式上传，避免大附件 OOM。 */
    fun putObject(key: String, file: File, contentType: String? = null) {
        val url = buildUrl(key)
        val body = RequestBody.create((contentType ?: contentTypeOf(file.name)).toMediaType(), file)
        execute(signedRequest("PUT", url, sha256Hex(file), body)).close()
    }

    /** 下载对象内容，失败抛 IOException。 */
    fun getObject(key: String): ByteArray {
        val url = buildUrl(key)
        return execute(emptyPayloadRequest("GET", url)).use { resp ->
            resp.body?.bytes() ?: ByteArray(0)
        }
    }

    data class S3ObjectData(val bytes: ByteArray, val etag: String?)

    /** 下载对象并带回 ETag，供条件写（If-Match）做并发保护。 */
    fun getObjectWithEtag(key: String): S3ObjectData {
        val url = buildUrl(key)
        return execute(emptyPayloadRequest("GET", url)).use { resp ->
            S3ObjectData(resp.body?.bytes() ?: ByteArray(0), resp.header("ETag"))
        }
    }

    /**
     * 条件写：[ifMatch] 非空时仅当远端 ETag 仍为该值才写入，
     * [ifNoneMatchStar] 为 true 时仅当对象不存在才写入。
     * 前置条件不满足（412/409）返回 false 由调用方重读合并重试；
     * 服务端不支持条件写（501/400 NotImplemented 等）抛
     * [ConditionalWriteUnsupported]，调用方回退分片索引合并。
     */
    fun putObjectConditional(
        key: String,
        data: ByteArray,
        contentType: String = "application/json",
        ifMatch: String? = null,
        ifNoneMatchStar: Boolean = false,
    ): Boolean {
        val extra = mutableMapOf<String, String>()
        if (!ifMatch.isNullOrBlank()) extra["If-Match"] = ifMatch
        if (ifNoneMatchStar) extra["If-None-Match"] = "*"
        val url = buildUrl(key)
        val body = data.toRequestBody(contentType.toMediaType())
        val request = signedRequest("PUT", url, sha256Hex(data), body, extra)
        val resp = client.newCall(request).execute()
        resp.use {
            when {
                it.isSuccessful -> return true
                it.code == 412 || it.code == 409 -> return false
                it.code == 501 || it.code == 400 -> {
                    val text = runCatching { it.body?.string().orEmpty() }.getOrDefault("")
                    if ("NotImplemented" in text || "not implemented" in text.lowercase() ||
                        "InvalidArgument" in text
                    ) {
                        throw ConditionalWriteUnsupported("HTTP ${it.code}: ${text.take(200)}")
                    }
                    throw IOException("HTTP ${it.code}: ${text.take(300)}")
                }
                else -> {
                    val text = runCatching { it.body?.string().orEmpty() }.getOrDefault("")
                    throw IOException("HTTP ${it.code}: ${text.take(300)}")
                }
            }
        }
    }

    class ConditionalWriteUnsupported(message: String) : IOException(message)

    /** 流式下载对象到目标文件（先写 .part 再原子重命名），失败自动清理临时文件。 */
    fun downloadToFile(key: String, dest: File) {
        val url = buildUrl(key)
        val tmp = File(dest.parentFile, "${dest.name}.part")
        try {
            execute(emptyPayloadRequest("GET", url)).use { resp ->
                val body = resp.body ?: throw IOException("Empty response body: $key")
                dest.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
                }
            }
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    data class S3ObjectInfo(val key: String, val size: Long)

    /** ListObjectsV2，自动翻页，最多返回 5 万条（满足 1000+ 笔记及大量附件）。 */
    fun listObjects(prefix: String, maxKeys: Int = 1000): List<S3ObjectInfo> {
        val objects = mutableListOf<S3ObjectInfo>()
        var continuation: String? = null
        do {
            val query = mutableListOf(
                "list-type" to "2",
                "prefix" to prefix,
                "max-keys" to maxKeys.toString(),
            )
            if (!continuation.isNullOrBlank()) query.add("continuation-token" to continuation)
            val url = buildUrl("", query)
            var token: String? = null
            execute(emptyPayloadRequest("GET", url)).use { resp ->
                val xml = resp.body?.string().orEmpty()
                // 按 <Contents> 分块解析，不依赖 <Key> 与 <Size> 的先后顺序；正则预编译避免大列表重复开销
                CONTENTS_REGEX.findAll(xml).forEach { block ->
                    val content = block.groupValues[1]
                    val key = KEY_REGEX.find(content)?.groupValues?.get(1)?.let(::xmlUnescape) ?: return@forEach
                    val size = SIZE_REGEX.find(content)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                    objects.add(S3ObjectInfo(key, size))
                }
                token = TOKEN_REGEX.find(xml)?.groupValues?.get(1)?.let(::xmlUnescape)
            }
            continuation = token
        } while (!continuation.isNullOrBlank() && objects.size < 50000)
        if (!continuation.isNullOrBlank()) {
            // 清单被截断时绝不假装完整：清空/统计/附件判定都会因此出错
            throw IOException("S3 list truncated at ${objects.size} objects under prefix: $prefix")
        }
        return objects
    }

    private companion object {
        val CONTENTS_REGEX = Regex("<Contents>(.*?)</Contents>", RegexOption.DOT_MATCHES_ALL)
        val KEY_REGEX = Regex("<Key>(.*?)</Key>", RegexOption.DOT_MATCHES_ALL)
        val SIZE_REGEX = Regex("<Size>(\\d+)</Size>")
        val TOKEN_REGEX = Regex("<NextContinuationToken>(.*?)</NextContinuationToken>")
    }

    private fun xmlUnescape(raw: String): String = raw
        .replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")

    /** 删除对象，失败抛 IOException。 */
    fun deleteObject(key: String) {
        execute(emptyPayloadRequest("DELETE", buildUrl(key))).close()
    }

    /** 连接测试：对 bucket 执行一次 ListObjectsV2（max-keys=1），能正常返回即配置有效。 */
    fun testConnection() {
        val query = listOf("list-type" to "2", "max-keys" to "1")
        execute(emptyPayloadRequest("GET", buildUrl("", query))).close()
    }
}
