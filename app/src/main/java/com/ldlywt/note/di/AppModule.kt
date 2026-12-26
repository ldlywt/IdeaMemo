package com.ldlywt.note.di

import com.ldlywt.note.R
import com.ldlywt.note.ai.AiSettingsViewModel
import com.ldlywt.note.ai.AiSummaryViewModel
import com.ldlywt.note.ai.AiTagViewModel
import com.ldlywt.note.backup.S3BackupManager
import com.ldlywt.note.backup.S3Stage
import com.ldlywt.note.backup.SyncManager
import com.ldlywt.note.biometric.AppBioMetricManager
import com.ldlywt.note.db.AppDatabase
import com.ldlywt.note.db.buildAppDatabase
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.data.DataManagerViewModel
import com.ldlywt.note.ui.page.input.MemoInputViewModel
import com.ldlywt.note.ui.page.search.SearchViewModel
import com.ldlywt.note.ui.page.settings.ExploreViewModel
import com.ldlywt.note.ui.page.settings.SettingsViewModel
import com.ldlywt.note.utils.FirstTimeManager
import com.ldlywt.note.utils.toast
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Android DI 模块（阶段 2：Hilt → Koin）。
 * 单例语义与原 Hilt @Singleton 一致：数据库、仓库、同步管理器全进程一份；
 * ViewModel 走 Koin viewModel DSL，页面用 koinViewModel() 获取，
 * 作用域与原 koinViewModel() 相同（跟随 NavBackStackEntry / Activity）。
 * shared 的无平台依赖单例在 sharedModule（DeepSeek 仓库、Encryption）。
 */
val appModule = module {
    single<AppDatabase> { buildAppDatabase(androidContext()) }

    single {
        val db = get<AppDatabase>()
        TagNoteRepo(
            db,
            db.getNoteDao(),
            db.getTagNote(),
            db.getTagDao(),
            db.getNoteTagCrossRefDao(),
            autoTagAi = get(),
        )
    }

    single {
        val context = androidContext()
        SyncManager(
            successMessage = { context.getString(R.string.webdav_config_success) },
            onError = { toast(it) },
        )
    }

    single {
        val context = androidContext()
        S3BackupManager(
            tagNoteRepo = get(),
            stageText = { stage, count ->
                when (stage) {
                    S3Stage.PREPARING -> context.getString(R.string.s3_stage_preparing)
                    S3Stage.UPLOADING_NOTES -> context.getString(R.string.s3_stage_uploading_notes)
                    S3Stage.UPLOADING_FILES -> context.getString(R.string.s3_stage_uploading_files)
                    S3Stage.LOADING_NOTES -> context.getString(R.string.s3_stage_loading_notes)
                    S3Stage.DOWNLOADING_BUNDLE -> context.getString(R.string.s3_stage_downloading_bundle)
                    S3Stage.DOWNLOADING_FILES -> context.getString(R.string.s3_stage_downloading_files, count)
                    S3Stage.IMPORTING -> context.getString(R.string.s3_stage_importing)
                }
            },
        )
    }

    single { AppBioMetricManager(androidContext()) }
    single { FirstTimeManager(get()) }

    viewModel { NoteViewModel(get(), get()) }
    viewModel { DataManagerViewModel(get(), get(), get()) }
    viewModel { MemoInputViewModel(get()) }
    viewModel { SearchViewModel(get()) }
    viewModel { ExploreViewModel(get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { AiSettingsViewModel(get()) }
    viewModel { AiSummaryViewModel(get(), get()) }
    viewModel { AiTagViewModel(get(), get()) }
}
