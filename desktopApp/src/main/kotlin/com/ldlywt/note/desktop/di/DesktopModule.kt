package com.ldlywt.note.desktop.di

import com.ldlywt.note.backup.S3BackupManager
import com.ldlywt.note.backup.SyncManager
import com.ldlywt.note.db.AppDatabase
import com.ldlywt.note.db.buildAppDatabase
import com.ldlywt.note.db.repo.TagNoteRepo
import org.koin.dsl.module

/**
 * 桌面 DI 模块（阶段 2：Koin）。与 Android appModule 对应：
 * 同一批单例类型（数据库、TagNoteRepo、WebDAV/S3 同步管理器），
 * 只是数据库文件与附件目录落在桌面数据目录，文案用 shared 默认中文。
 * 同步账号在桌面端独立填写（SharedPreferencesUtils 的桌面 DataStore），
 * 与手机填同一 WebDAV/S3 账号即可互相同步，格式不变。
 */
val desktopModule = module {
    single<AppDatabase> { buildAppDatabase() }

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

    single { SyncManager() }
    single { S3BackupManager(tagNoteRepo = get()) }
}
