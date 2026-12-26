package com.ldlywt.note.di

import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.AiTagViewModel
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

    viewModel { NoteViewModel(get(), get()) }
    viewModel { DataManagerViewModel(get(), get(), get()) }
    viewModel { MemoInputViewModel(get()) }
    viewModel { SearchViewModel(get()) }
    viewModel { ExploreViewModel(get()) }
    viewModel { SettingsViewModel() }
    viewModel { AiSettingsViewModel(get()) }
    viewModel { AiSummaryViewModel(get(), get()) }
    viewModel { AiTagViewModel(get(), get()) }
}
