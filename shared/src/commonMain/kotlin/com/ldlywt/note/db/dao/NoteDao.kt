package com.ldlywt.note.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: Note): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(list: List<Note>)

    @Delete
    suspend fun delete(note: Note)

    @Update
    suspend fun update(note: Note)

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 order by update_time desc")
    fun queryAll(): Flow<List<Note>>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 order by update_time desc")
    suspend fun queryAllData(): List<Note>

    @Query("select * from Note where note_id =:id AND is_deleted = 0")
    suspend fun queryById(id: Int): Note

    /**
     * 包含回收站中的笔记，重命名标签时需要同步更新它们的正文。
     */
    @Query("select * from Note where note_id =:id")
    suspend fun queryAnyById(id: Long): Note?

    /**
     * 粗筛正文里可能包含指定标签的笔记（含回收站），标签重命名/删除时用来
     * 兼容关联记录缺失的历史数据，真正的标签匹配仍由正则完成。
     */
    @Query("select * from Note where note_content like '%' || :base || '%'")
    suspend fun queryNotesContaining(base: String): List<Note>

    @Query("select count(*) from Note WHERE is_deleted = 0")
    suspend fun getCount(): Int

    @Query("delete from Note")
    suspend fun deleteAll()

    /** 清空全部评论（清空数据库用；正常单条删除走外键级联）。 */
    @Query("DELETE FROM Comment")
    suspend fun deleteAllComments()

    /** 清空全部提醒（清空数据库用；正常单条删除走外键级联）。 */
    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()
    @Transaction
    @Query("SELECT DISTINCT location_info FROM Note WHERE is_deleted = 0 AND location_info IS NOT NULL AND location_info != ''")
    fun getAllLocationInfo(): Flow<List<String>>
    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 AND location_info = :targetInfo")
    fun getNotesByLocationInfo(targetInfo: String): Flow<List<NoteShowBean>>
    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 AND strftime('%Y-%m', create_time/1000) = :yearMonth")
    fun queryAllNotesByYearMonth(yearMonth: String): Flow<List<Note>>

    @Query("UPDATE Note SET location_info = NULL WHERE location_info = :locationInfo")
    suspend fun clearLocationInfo(locationInfo: String)

    /** HTML/WebDAV 备份导入后回填追记（评论）所属的父笔记。 */
    @Query("UPDATE Note SET parent_note_id = :parentNoteId WHERE note_id = :noteId")
    suspend fun updateParentNoteId(noteId: Long, parentNoteId: Long?)

}

