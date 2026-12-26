package com.ldlywt.note.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RewriteQueriesToDropUnusedColumns
import androidx.room.Transaction
import androidx.room.RoomRawQuery
import com.ldlywt.note.bean.Note
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.bean.NoteTagCrossRef
import com.ldlywt.note.bean.Reminder
import com.ldlywt.note.bean.Tag
import kotlinx.coroutines.flow.Flow

@Dao
interface TagNoteDao {
    @Transaction
    @RawQuery(
        observedEntities = [
            Note::class,
            Tag::class,
            Reminder::class,
            NoteTagCrossRef::class,
        ]
    )
    fun rawGetQueryFlow(query: RoomRawQuery): Flow<List<NoteShowBean>>

    fun getAll(sortTime: String, order: String): Flow<List<NoteShowBean>> {
        return rawGetQueryFlow(
            RoomRawQuery("SELECT * FROM Note WHERE is_deleted = 0 order by $sortTime $order")
        )
    }

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 order by update_time desc")
    fun getAllNoteByUpdateTime(): Flow<List<NoteShowBean>>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 order by create_time desc")
    fun getAllNoteByCreateTime(): Flow<List<NoteShowBean>>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 order by update_time desc")
    suspend fun getAllNoteWithTagList(): List<NoteShowBean>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 ORDER BY RANDOM()")
    fun getAllRandom(): Flow<List<NoteShowBean>>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 1 order by update_time desc")
    fun getDeletedNotes(): Flow<List<NoteShowBean>>

    @Transaction
    @Query(
        "SELECT COUNT(*) FROM Note n1 join NoteTagCrossRef ncr on " + "n1.note_id=ncr.note_id where ncr.tag=:tagName AND n1.is_deleted = 0 order" + " by n1.update_time desc"
    )
    suspend fun countNoteListWithByTag(tagName: String): Int

    @RewriteQueriesToDropUnusedColumns
    @Transaction
    @Query(
        """
        SELECT * FROM Note 
        INNER JOIN NoteTagCrossRef ON Note.note_id = NoteTagCrossRef.note_id 
        WHERE NoteTagCrossRef.tag = :tagName AND Note.is_deleted = 0
        order by Note.update_time desc
        """
    )
    fun getNoteListWithByTag(tagName: String): Flow<List<NoteShowBean>>

    @RewriteQueriesToDropUnusedColumns
    @Transaction
    @Query(
        """
        SELECT * FROM Note
        WHERE Note.is_deleted = 0
        AND NOT EXISTS (
            SELECT 1 FROM NoteTagCrossRef
            WHERE NoteTagCrossRef.note_id = Note.note_id AND NoteTagCrossRef.tag <> ''
        )
        ORDER BY Note.update_time DESC
        """
    )
    fun getNotesWithoutTag(): Flow<List<NoteShowBean>>

    /** 已收藏（is_collected = 1）且未删除的笔记，供侧边栏「收藏」入口使用。 */
    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 AND is_collected = 1 ORDER BY update_time DESC")
    fun getCollectedNotes(): Flow<List<NoteShowBean>>

    @Query(
        """
        SELECT * FROM Tag 
        INNER JOIN NoteTagCrossRef ON Tag.tag = NoteTagCrossRef.tag 
        WHERE NoteTagCrossRef.note_id = :noteId
        """
    )
    fun getTagListByNoteId(noteId: Long): Flow<List<Tag>>

    @Transaction
    @Query("SELECT * FROM Note WHERE note_id = :noteId AND is_deleted = 0")
    suspend fun getNoteShowBeanById(noteId: Long): NoteShowBean?

    @Transaction
    @Query("SELECT * FROM Note WHERE note_id = :noteId AND is_deleted = 0")
    fun getNoteShowBeanByIdFlow(noteId: Long): Flow<NoteShowBean?>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 AND date(create_time / 1000, 'unixepoch', 'localtime') = :selectedDate")
    suspend fun getNoteShowOnDate(selectedDate: String): List<NoteShowBean>

    @Transaction
    @Query("SELECT DISTINCT strftime('%Y', datetime(create_time/1000, 'unixepoch', 'localtime')) AS year FROM Note WHERE is_deleted = 0 ORDER BY year DESC")
    suspend fun getAllDistinctYears(): List<String>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 AND strftime('%Y', datetime(create_time/1000, 'unixepoch', 'localtime')) = :year")
    fun getNotesByYear(year: String): Flow<List<NoteShowBean>>

    @Query("SELECT * FROM note WHERE create_time BETWEEN :startTime AND :endTime AND is_deleted = 0 ORDER BY create_time DESC")
    fun getNotesByCreateTimeRange(startTime: Long, endTime: Long): Flow<List<NoteShowBean>>

    @Transaction
    @Query("SELECT * FROM Note WHERE is_deleted = 0 AND parent_note_id = :parentNoteId ORDER BY create_time DESC")
    fun getCommentsByParentId(parentNoteId: Long): Flow<List<NoteShowBean>>

}