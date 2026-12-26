package com.ldlywt.note.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ldlywt.note.desktop.di.desktopModule
import com.ldlywt.note.di.pageModule
import com.ldlywt.note.di.sharedModule
import com.ldlywt.note.shared.SharedInfo
import com.ldlywt.note.ui.page.router.App
import com.ldlywt.note.utils.FirstTimeManager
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
        val state = rememberWindowState(size = DpSize(1100.dp, 750.dp))
        Window(
            onCloseRequest = ::exitApplication,
            state = state,
            title = SharedInfo.APP_NAME,
        ) {
            App()
        }
    }
}
