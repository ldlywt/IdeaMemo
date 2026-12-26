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
import com.ldlywt.note.ui.page.router.App
import com.ldlywt.note.utils.FirstTimeManager
import org.jetbrains.compose.resources.painterResource
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

fun main() {
    // 阶段 5：桌面与 Android 共用同一套页面/导航/ViewModel（shared），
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
            // 桌面快捷键（阶段 5b）：Ctrl+N 新建、Ctrl+F 搜索、Esc 返回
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
                    event.key == Key.Escape -> {
                        DesktopShortcutBus.emit(DesktopShortcut.ESCAPE); true
                    }
                    else -> false
                }
            },
        ) {
            App()
        }
    }
}
