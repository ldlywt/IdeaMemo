package com.ldlywt.note.utils

import com.ldlywt.note.App
import com.ldlywt.note.AppEntryPoint
import dagger.hilt.android.EntryPointAccessors
import io.ktor.http.Cookie
import io.ktor.http.HttpStatusCode
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.ApplicationRequest
import io.ktor.server.response.respond
import io.ktor.server.response.respondFile
import io.ktor.server.response.respondText
import io.ktor.http.ContentType
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * 局域网分享（P1-23）：此前绑 0.0.0.0:8080 无鉴权、启动快照不刷新、
 * 无自动停止，公共 Wi-Fi 忘关时同网段可长期拉全部笔记附件，
 * 已删笔记仍可下载。现在：
 * - 每次启动生成随机 token，链接带 ?token= 才放行；首页验证通过后
 *   种 HttpOnly cookie，页面内的附件请求靠 cookie 鉴权；
 * - 30 分钟到期自动停止（另有每请求过期复查兜底），token 随停失效；
 * - 每个请求现查未删除笔记，不再持有启动快照，删掉的笔记立刻不可见。
 */
object HttpServer {

    /** 分享有效期：到期自动停止，避免忘关长期暴露。 */
    const val TTL_MINUTES = 30L

    private const val TOKEN_COOKIE = "ideamemo_lan_token"

    @Volatile
    private var server: EmbeddedServer<*, *>? = null

    @Volatile
    private var accessToken: String? = null

    @Volatile
    private var expiresAtMillis: Long = 0L

    @Volatile
    private var boundPort: Int = 8080

    @Volatile
    private var expiryStopStarted = false

    private var scheduler: ScheduledExecutorService? = null
    private var expiryTask: ScheduledFuture<*>? = null

    @Synchronized
    fun start(port: Int = 8080) {
        if (server != null && !isExpired()) return
        stopLocked()
        val token = generateToken()
        val engine = embeddedServer(CIO, port = port) {
            routing {
                get("/") {
                    if (!isAuthorized(call.request)) {
                        call.respond(HttpStatusCode.Unauthorized, "Unauthorized")
                        return@get
                    }
                    // 种 cookie：页面内附件链接不带 token，靠 cookie 鉴权；
                    // HttpOnly 防页面脚本读走，过期与分享有效期一致。
                    val remainingSeconds =
                        ((expiresAtMillis - System.currentTimeMillis()) / 1000)
                            .coerceAtLeast(1)
                    call.response.cookies.append(
                        Cookie(
                            name = TOKEN_COOKIE,
                            value = token,
                            maxAge = remainingSeconds.toInt(),
                            path = "/",
                            httpOnly = true,
                        )
                    )
                    val html = BackUp.generateHtml(currentNotes())
                    call.respondText(html, ContentType.Text.Html)
                }
                get("/file/{date}/{id}/{name}") {
                    if (!isAuthorized(call.request)) {
                        call.respond(HttpStatusCode.Unauthorized, "Unauthorized")
                        return@get
                    }
                    val noteId = call.parameters["id"]?.toLongOrNull()
                    val name = call.parameters["name"]
                    // 只在该笔记（未删除）的附件里按导出名匹配，
                    // 同名附件靠哈希导出名区分，不串到别的笔记/旧快照。
                    val bean = currentNotes().firstOrNull { it.note.noteId == noteId }
                    val attachment = bean?.let {
                        val exportNames = BackUp.exportAttachmentNames(it)
                        it.note.attachments.firstOrNull { att ->
                            exportNames[File(att.path).absolutePath] == name
                        }
                    }
                    val file = attachment?.let { File(it.path) }
                    if (file != null && file.isFile) {
                        call.respondFile(file)
                    } else {
                        call.respond(HttpStatusCode.NotFound, "Not found")
                    }
                }
            }
        }
        try {
            engine.start(wait = false)
        } catch (e: Exception) {
            runCatching { engine.stop(0, 0) }
            throw e
        }
        server = engine
        expiryStopStarted = false
        accessToken = token
        boundPort = port
        expiresAtMillis = System.currentTimeMillis() + TTL_MINUTES * 60_000L
        val exec = Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "lan-share-expiry").apply { isDaemon = true }
        }
        scheduler = exec
        expiryTask = exec.schedule(
            { stop() },
            TTL_MINUTES,
            TimeUnit.MINUTES,
        )
    }

    @Synchronized
    fun stop() {
        stopLocked()
    }

    private fun stopLocked() {
        expiryTask?.cancel(false)
        expiryTask = null
        scheduler?.shutdownNow()
        scheduler = null
        val engine = server
        server = null
        expiryStopStarted = false
        accessToken = null
        expiresAtMillis = 0L
        engine?.stop(500, 1000)
    }

    fun isRunning(): Boolean {
        if (server == null) return false
        if (isExpired()) {
            // 到期但定时任务还没跑到：异步停掉，不阻塞调用方（设置页主线程）
            if (!expiryStopStarted) {
                expiryStopStarted = true
                Thread({ stop() }, "lan-share-expired-stop")
                    .apply { isDaemon = true }.start()
            }
            return false
        }
        return true
    }

    /** 带 token 的分享链接；未运行或无 IP 时返回 null。 */
    fun shareUrl(ip: String?): String? {
        val token = accessToken ?: return null
        if (ip.isNullOrBlank() || !isRunning()) return null
        return "http://$ip:$boundPort/?token=$token"
    }

    private fun isExpired(): Boolean =
        expiresAtMillis > 0L && System.currentTimeMillis() >= expiresAtMillis

    private fun isAuthorized(request: ApplicationRequest): Boolean {
        if (isExpired()) return false
        val expected = accessToken ?: return false
        val presented = request.queryParameters["token"]
            ?: request.cookies[TOKEN_COOKIE]
            ?: return false
        // 常量时间比较，避免逐字符短路被计时猜 token
        return MessageDigest.isEqual(
            presented.toByteArray(Charsets.UTF_8),
            expected.toByteArray(Charsets.UTF_8),
        )
    }

    /** 现查未删除笔记：删除/编辑立刻反映，不再是启动时快照。 */
    private fun currentNotes() =
        EntryPointAccessors.fromApplication(App.instance, AppEntryPoint::class.java)
            .tagNoteRepo()
            .queryAllNoteShowBeanList()

    private fun generateToken(): String {
        val bytes = ByteArray(18)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun getIpAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address is Inet4Address) {
                        return address.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}
