package com.ldlywt.note.di

import com.ldlywt.note.ai.AiInsightEngine
import com.ldlywt.note.ai.AiInsightViewModel
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.AiTagViewModel
import com.ldlywt.note.backup.SyncEngine
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.data.DataManagerViewModel
import com.ldlywt.note.ui.page.input.MemoInputViewModel
import com.ldlywt.note.ui.page.search.SearchViewModel
import com.ldlywt.note.ui.page.settings.ExploreViewModel
import com.ldlywt.note.ui.page.settings.SettingsViewModel
import com.ldlywt.note.utils.FirstTimeManager
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * 阶段 5 页面层 DI：全部 ViewModel 与首次启动引导迁入 shared，
 * Android（appModule）与桌面（desktopModule）只提供数据库/仓库/同步管理器
 * 等平台单例，ViewModel 注册两端共用同一份。
 */
val pageModule = module {
    single { FirstTimeManager(get()) }

    // 双端同步引擎：依赖的 TagNoteRepo/SyncManager/S3BackupManager
    // 由 Android appModule 与桌面 desktopModule 分别提供单例，
    // 引擎本身两端共用（阶段 1 桌面先接 UI，手机端后续复用）。
    single { SyncEngine(get(), get(), get()) }

    viewModel { NoteViewModel(get(), get()) }
    viewModel { DataManagerViewModel(get(), get(), get()) }
    viewModel { MemoInputViewModel(get()) }
    viewModel { SearchViewModel(get()) }
    viewModel { ExploreViewModel(get()) }
    viewModel { SettingsViewModel() }
    viewModel { AiSettingsViewModel(get()) }
    viewModel { AiSummaryViewModel(get(), get()) }
    viewModel { AiTagViewModel(get(), get()) }
    // AI 洞察（v3）：引擎单例（每日一条、缓存/失败日期在 AiInsightStore），VM 供首屏/聊天页共用
    single { AiInsightEngine(get(), get()) }
    viewModel { AiInsightViewModel(get()) }
}
