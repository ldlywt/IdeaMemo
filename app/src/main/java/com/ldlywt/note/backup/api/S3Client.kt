package com.ldlywt.note.backup.api

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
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
 * 兼容 AWS S3、Cloudflare R2、MinIO、阿里云 OSS、腾讯云 COS 等 S3 协议服务。
 * 仅实现备份所需操作：PutObject / GetObject / ListObjectsV2 / DeleteObject。
 *
 * 编码策略：路径段与查询串全部先用 AWS RFC3986 规则编码，
 * 再通过 OkHttp 的 encoded API 原样下发，保证签名与实际请求完全一致。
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
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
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
            // AWS SigV4 要求 canonical query 按参数名（再按参数值）字典序排序，
            // 服务端按排序后的规范请求验签，顺序不对会返回 SignatureDoesNotMatch。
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

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private val amzDateFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val dateStampFormat = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun signedRequest(
        method: String,
        url: HttpUrl,
        payload: ByteArray,
    ): Request {
        val now = Date()
        val amzDate = amzDateFormat.format(now)
        val dateStamp = dateStampFormat.format(now)
        val payloadHash = sha256Hex(payload)

        // 规范请求：按头名排序，host 一定要参与签名
        val hostHeader = url.host + if (url.port != 80 && url.port != 443) ":${url.port}" else ""
        val headers = sortedMapOf(
            "host" to hostHeader,
            "x-amz-content-sha256" to payloadHash,
            "x-amz-date" to amzDate,
        )
        val signedHeaderNames = headers.keys.joinToString(";")
        val canonicalHeaders = headers.entries.joinToString("") { "${it.key}:${it.value}\n" }

        val canonicalUri = url.encodedPath.let { if (it.endsWith("/") && it.length > 1) it else it }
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

        return Request.Builder()
            .url(url)
            .method(method, when (method) {
                "PUT", "POST" -> payload.toRequestBody("application/octet-stream".toMediaType())
                else -> null
            })
            .header("x-amz-date", amzDate)
            .header("x-amz-content-sha256", payloadHash)
            .header(
                "Authorization",
                "AWS4-HMAC-SHA256 Credential=$accessKey/$scope, SignedHeaders=$signedHeaderNames, Signature=$signature"
            )
            .build()
    }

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

    /** 上传对象，失败抛 IOException。 */
    fun putObject(key: String, data: ByteArray) {
        val url = buildUrl(key)
        execute(signedRequest("PUT", url, data)).close()
    }

    fun putObject(key: String, file: File) {
        putObject(key, file.readBytes())
    }

    /** 下载对象内容，失败抛 IOException。 */
    fun getObject(key: String): ByteArray {
        val url = buildUrl(key)
        return execute(signedRequest("GET", url, ByteArray(0))).use { resp ->
            resp.body?.bytes() ?: ByteArray(0)
        }
    }

    data class S3ObjectInfo(val key: String, val size: Long)

    /** ListObjectsV2，自动翻页，最多返回 1 万条。 */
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
            execute(signedRequest("GET", url, ByteArray(0))).use { resp ->
                val xml = resp.body?.string().orEmpty()
                val keyRegex = Regex("<Key>(.*?)</Key>.*?<Size>(\\d+)</Size>", RegexOption.DOT_MATCHES_ALL)
                keyRegex.findAll(xml).forEach { m ->
                    objects.add(S3ObjectInfo(xmlUnescape(m.groupValues[1]), m.groupValues[2].toLongOrNull() ?: 0L))
                }
                token = Regex("<NextContinuationToken>(.*?)</NextContinuationToken>")
                    .find(xml)?.groupValues?.get(1)?.let(::xmlUnescape)
            }
            continuation = token
        } while (!continuation.isNullOrBlank() && objects.size < 10000)
        return objects
    }

    private fun xmlUnescape(raw: String): String = raw
        .replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")

    /** 删除对象，失败抛 IOException。 */
    fun deleteObject(key: String) {
        val url = buildUrl(key)
        execute(signedRequest("DELETE", url, ByteArray(0))).close()
    }

    /** 连接测试：对 bucket 执行一次 ListObjectsV2（max-keys=1），能正常返回即配置有效。 */
    fun testConnection() {
        val query = listOf("list-type" to "2", "max-keys" to "1")
        val url = buildUrl("", query)
        execute(signedRequest("GET", url, ByteArray(0))).close()
    }
}
