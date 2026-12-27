package com.ldlywt.note.desktop

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ldlywt.note.backup.SyncEngine
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.db.AppDatabase
import com.ldlywt.note.db.desktopDataDir
import com.ldlywt.note.desktop.di.desktopModule
import com.ldlywt.note.platform.DesktopShortcut
import com.ldlywt.note.platform.DesktopShortcutBus
import com.ldlywt.note.di.pageModule
import com.ldlywt.note.di.sharedModule
import com.ldlywt.note.shared.SharedInfo
import com.ldlywt.note.shared.resources.Res
import com.ldlywt.note.shared.resources.desktop_sync_close_now
import com.ldlywt.note.shared.resources.desktop_sync_closing
import com.ldlywt.note.shared.resources.ic_launcher
import com.ldlywt.note.ui.page.desktop.DesktopShell
import com.ldlywt.note.ui.page.router.App
import com.ldlywt.note.utils.FirstTimeManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.awt.Dimension
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date

fun main() {
    // 打包后的窗口程序没有控制台，先把未捕获异常（含 cause 链）写到
    // %APPDATA%\IdeaMemo\logs\desktop-error.log，便于排查启动失败。
    installDesktopErrorLogger()
    logStartupInfo()
    // 桌面与 Android 共用同一套页面/导航/ViewModel（shared），
    // 仅平台单例（数据库目录、同步文案）由 desktopModule 提供。
    startKoin {
        modules(sharedModule, pageModule, desktopModule)
    }
    // 预热数据库：Room 首次打开要创建 <db>.lck 并加文件锁，
    // 个别 Windows 安全软件会短暂拦截新文件创建，这里带重试地打开一次，
    // 避免首屏查询直接报 "Unable to open database"。
    warmUpDatabase()
    // 首次启动引导笔记（与 Android MainActivity 一致）
    GlobalContext.get().get<FirstTimeManager>().generateIntroduceNoteList()
    application {
        val state = rememberWindowState(size = DpSize(1280.dp, 800.dp))
        // 关闭自动推送（双端同步阶段 1）：拦截关窗，先把本地修改推到云端再退出；
        // 未配置/自动同步关闭时 pushOnClose 立即返回，关窗无感知。
        // 推送期间弹「关闭前正在同步」并提供直接关闭，120 秒超时兜底退出，
        // 避免网络卡住时窗口关不掉。冲突时不覆盖远端，下次启动弹冲突窗处理。
        val syncEngine = remember { GlobalContext.get().get<SyncEngine>() }
        val syncState by syncEngine.state.collectAsState()
        val closeScope = rememberCoroutineScope()
        var closing by remember { mutableStateOf(false) }
        Window(
            onCloseRequest = {
                if (!closing) {
                    closing = true
                    closeScope.launch {
                        runCatching {
                            withTimeoutOrNull(120_000) { syncEngine.pushOnClose() }
                        }
                        exitApplication()
                    }
                }
            },
            state = state,
            title = SharedInfo.APP_NAME,
            // 窗口/任务栏图标（shared 的 launcher 资源，与安装包 icon.ico 同源）
            icon = painterResource(Res.drawable.ic_launcher),
            // 桌面快捷键：Ctrl+K 快速查找（Memos 式浮层）、Ctrl+N 新建、
            // Ctrl+F 全屏搜索、Ctrl+S 保存、↑/↓ 切换笔记、Delete 移入回收站、
            // Esc 关闭浮层/右栏/返回。
            // Window.onKeyEvent 只收到未被聚焦组件消费的按键：编辑区/搜索框聚焦时
            // 方向键与 Delete 由文本框消费，不会误触发切笔记/删笔记。
            onKeyEvent = { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else when {
                    event.isCtrlPressed && event.key == Key.N -> {
                        DesktopShortcutBus.emit(DesktopShortcut.NEW_NOTE); true
                    }
                    event.isCtrlPressed && event.key == Key.F -> {
                        DesktopShortcutBus.emit(DesktopShortcut.SEARCH); true
                    }
                    (event.isCtrlPressed || event.isMetaPressed) && event.key == Key.K -> {
                        DesktopShortcutBus.emit(DesktopShortcut.QUICK_FIND); true
                    }
                    event.isCtrlPressed && event.key == Key.S -> {
                        DesktopShortcutBus.emit(DesktopShortcut.SAVE); true
                    }
                    event.key == Key.DirectionDown -> {
                        DesktopShortcutBus.emit(DesktopShortcut.NEXT_NOTE); true
                    }
                    event.key == Key.DirectionUp -> {
                        DesktopShortcutBus.emit(DesktopShortcut.PREV_NOTE); true
                    }
                    event.key == Key.Delete -> {
                        DesktopShortcutBus.emit(DesktopShortcut.DELETE_NOTE); true
                    }
                    event.key == Key.Escape -> {
                        DesktopShortcutBus.emit(DesktopShortcut.ESCAPE); true
                    }
                    else -> false
                }
            },
        ) {
            // 窄窗断点下限：再小三栏/覆盖编辑都排不开
            window.minimumSize = Dimension(720, 480)
            if (closing && syncState is SyncState.Syncing) {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text(stringResource(Res.string.desktop_sync_closing)) },
                    text = {
                        val progress = (syncState as SyncState.Syncing).progress
                        Text(
                            if (progress != null) "${(progress * 100).toInt()}%" else "…"
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { exitApplication() }) {
                            Text(stringResource(Res.string.desktop_sync_close_now))
                        }
                    },
                )
            }
            // 桌面入口走独立 DesktopShell 三栏骨架（shared jvmMain）；
            // App 只提供主题/状态/二级页面导航，Android 仍走默认 MainScreen。
            App { navController -> DesktopShell(navController) }
        }
    }
}

/** 每次启动都写一行构建与环境信息，便于确认运行的是哪个版本。 */
private fun logStartupInfo() {
    val jar = runCatching {
        val codeSource = object {}.javaClass.protectionDomain?.codeSource?.location
        val f = codeSource?.let { File(it.toURI()) } ?: File("unknown")
        "${f.absolutePath} (mtime=${SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(Date(f.lastModified()))})"
    }.getOrElse { "unknown" }
    val dir = desktopDataDir()
    appendDesktopError(
        "=== start jar=$jar " +
            "java=${System.getProperty("java.version")} " +
            "os=${System.getProperty("os.name")} " +
            "APPDATA=${System.getenv("APPDATA")} " +
            "dataDir=${dir.absolutePath} exists=${dir.exists()} canWrite=${dir.canWrite()}"
    )
}

private fun desktopErrorLog(): File {
    val dir = File(desktopDataDir(), "logs").apply { mkdirs() }
    return File(dir, "desktop-error.log")
}

private fun appendDesktopError(tag: String, error: Throwable? = null) {
    try {
        val file = desktopErrorLog()
        if (file.length() > 512 * 1024) file.writeText("")
        val sb = StringBuilder()
        sb.append('[').append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(Date())).append("] ")
            .append(tag).append('\n')
        if (error != null) {
            val sw = StringWriter()
            error.printStackTrace(PrintWriter(sw))
            sb.append(sw).append('\n')
        }
        file.appendText(sb.toString())
    } catch (_: Throwable) {
        // 写日志失败不影响主流程
    }
}

/** 未捕获异常落盘：打包后的 GUI 进程看不到 stderr，出问题可让用户直接发日志。 */
private fun installDesktopErrorLogger() {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        appendDesktopError("uncaught exception in thread ${thread.name}", throwable)
        (previous ?: Thread.UncaughtExceptionHandler { _, e -> e.printStackTrace() })
            .uncaughtException(thread, throwable)
    }
}

/**
 * 启动时同步预热数据库（首次连接会经过 Room 的文件锁与建表/迁移），
 * 失败时按递增间隔重试并清掉残留 .lck（若别的实例正持锁，删除会失败，忽略）。
 * 成功后再进入首屏，后续连接不再走文件锁。
 */
private fun warmUpDatabase() {
    val db = GlobalContext.get().get<AppDatabase>()
    val lockFile = File(desktopDataDir(), "ssndb.db.lck")
    var lastError: Throwable? = null
    for (attempt in 1..6) {
        try {
            runBlocking { db.getNoteDao().queryAllData() }
            appendDesktopError(
                if (lastError != null) "warmUpDatabase ok (recovered on attempt $attempt)"
                else "warmUpDatabase ok (attempt 1)"
            )
            return
        } catch (t: Throwable) {
            lastError = t
            appendDesktopError("warmUpDatabase attempt $attempt failed", t)
            if (attempt == 6) break
            try {
                lockFile.delete()
            } catch (_: Throwable) {
            }
            try {
                Thread.sleep(300L * attempt)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                break
            }
        }
    }
    appendDesktopError("warmUpDatabase gave up after 6 attempts", lastError)
}
