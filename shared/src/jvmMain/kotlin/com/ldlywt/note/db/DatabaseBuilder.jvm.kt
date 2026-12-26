package com.ldlywt.note.db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import java.io.File

/** 桌面：用户目录下同结构数据库文件（%APPDATA%/IdeaMemo 或 ~/.ideamemo）。 */
fun buildAppDatabase(): AppDatabase {
    val dir = desktopDataDir().apply { mkdirs() }
    val dbFile = File(dir, "ssndb.db")
    return Room.databaseBuilder<AppDatabase>(name = dbFile.absolutePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .configureAppDatabase()
        .build()
}

fun desktopDataDir(): File {
    val appData = System.getenv("APPDATA")
    return if (!appData.isNullOrBlank()) File(appData, "IdeaMemo")
    else File(System.getProperty("user.home"), ".ideamemo")
}
