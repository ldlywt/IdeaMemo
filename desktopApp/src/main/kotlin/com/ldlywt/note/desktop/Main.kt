package com.ldlywt.note.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ldlywt.note.desktop.di.desktopModule
import com.ldlywt.note.platform.DesktopShortcut
import com.ldlywt.note.platform.DesktopShortcutBus
import com.ldlywt.note.di.pageModule
import com.ldlywt.note.di.sharedModule
import com.ldlywt.note.shared.SharedInfo
import com.ldlywt.note.shared.resources.Res
import com.ldlywt.note.shared.resources.ic_launcher
import com.ldlywt.note.ui.page.desktop.DesktopShell
import com.ldlywt.note.ui.page.router.App
import com.ldlywt.note.utils.FirstTimeManager
import org.jetbrains.compose.resources.painterResource
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.awt.Dimension

fun main() {
    // 桌面与 Android 共用同一套页面/导航/ViewModel（shared），
    // 仅平台单例（数据库目录、同步文案）由 desktopModule 提供。
    startKoin {
        modules(sharedModule, pageModule, desktopModule)
    }
    // 首次启动引导笔记（与 Android MainActivity 一致）
    GlobalContext.get().get<FirstTimeManager>().generateIntroduceNoteList()
    application {
        val state = rememberWindowState(size = DpSize(1280.dp, 800.dp))
        Window(
            onCloseRequest = ::exitApplication,
            state = state,
            title = SharedInfo.APP_NAME,
            // 窗口/任务栏图标（shared 的 launcher 资源，与安装包 icon.ico 同源）
            icon = painterResource(Res.drawable.ic_launcher),
            // 桌面快捷键（DesktopShell 阶段 1）：Ctrl+N 新建、Ctrl+F 搜索、
            // Ctrl+S 保存、↑/↓ 切换笔记、Delete 移入回收站、Esc 关闭右栏/返回。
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
            // 桌面入口走独立 DesktopShell 三栏骨架（shared jvmMain）；
            // App 只提供主题/状态/二级页面导航，Android 仍走默认 MainScreen。
            App { navController -> DesktopShell(navController) }
        }
    }
}
