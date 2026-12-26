package com.ldlywt.note.di

import com.ldlywt.note.ai.DeepSeekSummaryRepository
import com.ldlywt.note.backup.api.Encryption
import com.ldlywt.note.backup.utils.DefaultEncryption
import org.koin.dsl.module

/**
 * 阶段 2：Hilt → Koin。commonMain 共享模块只放两端一致的无平台依赖单例；
 * 数据库、TagNoteRepo、SyncManager、S3BackupManager 的构造带平台差异
 * （目录/文案/Toast），由 Android 的 appModule 与桌面的 desktopModule 分别提供，
 * 但类型与单例语义与原 Hilt @Singleton 一致。
 */
val sharedModule = module {
    single { DeepSeekSummaryRepository() }
    single<Encryption> { DefaultEncryption() }
}
