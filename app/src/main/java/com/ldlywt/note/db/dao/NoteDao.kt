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
    fun insert(note: Note): Long

    /**
     * 不覆盖已有行地插入（冲突返回 -1）：已有笔记的保存走 @Update，
     * 避免 REPLACE 的 DELETE+INSERT 级联删除评论/提醒/标签关联。
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIgnore(note: Note): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(list: List<Note>)

    @Delete
    fun delete(note: Note)

    @Update
    fun update(note: Note)

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 order by update_time desc")
    fun queryAll(): Flow<List<Note>>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 order by update_time desc")
    fun queryAllData(): List<Note>

    /**
     * 全部笔记（含回收站）。删未引用附件文件时必须用这个口径统计引用，
     * 否则回收站笔记引用的附件会被误删、恢复后附件丢失。
     */
    @Transaction
    @Query("SELECT * FROM Note order by update_time desc")
    fun queryAllIncludingDeleted(): List<Note>

    /** 回收站笔记（同步墓碑/删除传播用）。 */
    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 1 order by update_time desc")
    fun queryDeletedData(): List<Note>

    @Query("select * from Note where note_id =:id AND is_deleted = 0")
    fun queryById(id: Int): Note

    /**
     * 包含回收站中的笔记，重命名标签时需要同步更新它们的正文。
     */
    @Query("select * from Note where note_id =:id")
    fun queryAnyById(id: Long): Note?

    /**
     * 粗筛正文里可能包含指定标签的笔记（含回收站），标签重命名/删除时用来
     * 兼容关联记录缺失的历史数据，真正的标签匹配仍由正则完成。
     */
    @Query("select * from Note where note_content like '%' || :base || '%'")
    fun queryNotesContaining(base: String): List<Note>

    @Query("select count(*) from Note WHERE is_deleted = 0")
    fun getCount(): Int

    @Query("delete from Note")
    fun deleteAll()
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
    fun clearLocationInfo(locationInfo: String)

}

