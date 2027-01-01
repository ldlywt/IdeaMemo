package com.ldlywt.note.hilt

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ldlywt.note.db.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideRoomDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase {
        return buildDatabase(context)
    }

    private const val DATABASE_NAME = "ssndb"

    private fun buildDatabase(context: Context) =
        Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            // 不加 fallbackToDestructiveMigration：改实体升版本时忘写迁移应直接
            // 报错暴露，而不是静默整库清空。schema 已 exportSchema=true 导出到
            // app/schemas（build.gradle.kts 的 room.schemaLocation），改实体后
            // 需把新生成的 schema json 一并入库并补对应 Migration。
            .addCallback(CALLBACK)
            .build()

    private val CALLBACK = object : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            // 只保留「标签关联全部删除后清理空标签」的触发器。
            // 历史上还有一个 Trigger_AfterDelete_Tag_Note，会在删除关联记录时
            // 连带删除没有任何关联的笔记，导致重命名/删除标签时笔记丢失、外键插入失败，
            // 已在下面的 onOpen 中移除，这里不再创建。
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS  Trigger_AfterDelete_Note_Tag AFTER DELETE on NoteTagCrossRef WHEN (SELECT count(*) FROM NoteTagCrossRef WHERE tag=OLD.tag)=0 \n" + "BEGIN  \n" + "DELETE FROM Tag WHERE tag=OLD.tag;\n" + "END"
            )
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            // 清理旧版本遗留的危险触发器，避免删除标签关联时误删笔记
            db.execSQL("DROP TRIGGER IF EXISTS Trigger_AfterDelete_Tag_Note")
        }
    }
}
