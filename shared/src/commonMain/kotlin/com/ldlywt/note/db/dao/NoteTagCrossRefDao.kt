package com.ldlywt.note.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ldlywt.note.bean.NoteTagCrossRef

@Dao
interface NoteTagCrossRefDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteTagCrossRef(entity: NoteTagCrossRef)

    @Delete
    suspend fun deleteCrossRef(entity: NoteTagCrossRef)

    @Query("SELECT tag FROM NoteTagCrossRef WHERE note_id = :noteId")
    suspend fun queryTagNamesByNoteId(noteId: Long): List<String>

    @Query("SELECT note_id FROM NoteTagCrossRef WHERE tag = :tag")
    suspend fun queryNoteIdsByTag(tag: String): List<Long>

    /**
     * 原地把关联记录里的旧标签改成新标签。目标关联已存在时忽略，
     * 避免主键冲突；相比「先删后插」不会触发历史遗留的删除触发器。
     */
    @Query("UPDATE OR IGNORE NoteTagCrossRef SET tag = :newTag WHERE tag = :oldTag")
    suspend fun updateCrossRefTag(oldTag: String, newTag: String)

    @Query("DELETE FROM NoteTagCrossRef WHERE tag = :tag")
    suspend fun deleteCrossRefsByTag(tag: String)

    /** 删除某条笔记的全部标签关联，用于按新正文重建关联（不触发 Note 行替换）。 */
    @Query("DELETE FROM NoteTagCrossRef WHERE note_id = :noteId")
    suspend fun deleteCrossRefsByNoteId(noteId: Long)

    /** 清空全部标签关联（清空数据库用）。 */
    @Query("DELETE FROM NoteTagCrossRef")
    suspend fun deleteAll()
}