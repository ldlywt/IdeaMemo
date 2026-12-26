package com.ldlywt.note.db

import android.content.Context
import androidx.room.Room

/** Android：与线上版相同的库名与 framework 驱动，老数据原地打开。 */
fun buildAppDatabase(context: Context): AppDatabase =
    Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
        .configureAppDatabase()
        .build()

const val DATABASE_NAME = "ssndb"
