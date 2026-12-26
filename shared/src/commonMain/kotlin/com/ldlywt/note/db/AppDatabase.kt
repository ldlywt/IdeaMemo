package com.ldlywt.note.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.ldlywt.note.bean.Comment
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteTagCrossRef
import com.ldlywt.note.bean.Reminder
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.db.dao.NoteDao
import com.ldlywt.note.db.dao.NoteTagCrossRefDao
import com.ldlywt.note.db.dao.TagDao
import com.ldlywt.note.db.dao.TagNoteDao

/**
 * 表结构与版本（2）与 Android 线上版完全一致，老用户零迁移。
 * exportSchema 仍为 false（与线上一致）；后续如需打开，用 Room Gradle 插件统一 schema 目录后再改。
 */
@Database(
    entities = [
        Note::class,
        Tag::class,
        NoteTagCrossRef::class,
        Comment::class,
        Reminder::class,
    ], version = 2, exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun getNoteDao(): NoteDao
    abstract fun getTagDao(): TagDao
    abstract fun getTagNote(): TagNoteDao
    abstract fun getNoteTagCrossRefDao(): NoteTagCrossRefDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE Note ADD COLUMN parent_note_id INTEGER DEFAULT NULL")
            }
        }

        /** 与 Android 线上版相同的触发器维护逻辑，两端共用。 */
        val CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(connection: SQLiteConnection) {
                super.onCreate(connection)
                // 只保留「标签关联全部删除后清理空标签」的触发器。
                // 历史上还有一个 Trigger_AfterDelete_Tag_Note，会在删除关联记录时
                // 连带删除没有任何关联的笔记，导致重命名/删除标签时笔记丢失、外键插入失败，
                // 已在下面的 onOpen 中移除，这里不再创建。
                connection.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS  Trigger_AfterDelete_Note_Tag AFTER DELETE on NoteTagCrossRef WHEN (SELECT count(*) FROM NoteTagCrossRef WHERE tag=OLD.tag)=0 \n" + "BEGIN  \n" + "DELETE FROM Tag WHERE tag=OLD.tag;\n" + "END"
                )
            }

            override fun onOpen(connection: SQLiteConnection) {
                super.onOpen(connection)
                // 清理旧版本遗留的危险触发器，避免删除标签关联时误删笔记
                connection.execSQL("DROP TRIGGER IF EXISTS Trigger_AfterDelete_Tag_Note")
            }
        }
    }
}

/** KSP 为每个 target 生成 actual。 */
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase>

/** 两端共用的 builder 配置：迁移、回调、兜底策略与线上版一致。 */
fun RoomDatabase.Builder<AppDatabase>.configureAppDatabase(): RoomDatabase.Builder<AppDatabase> =
    addMigrations(AppDatabase.MIGRATION_1_2)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .addCallback(AppDatabase.CALLBACK)
