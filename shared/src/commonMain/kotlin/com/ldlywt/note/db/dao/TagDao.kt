package com.ldlywt.note.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ldlywt.note.bean.Tag
import com.ldlywt.note.utils.TopicUtils
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Transaction
    suspend fun insertOrUpdate(tag: Tag) {
        // 统一规范名，避免「深圳」与「#深圳」各建一行（历史数据/导入来源曾不带 #）
        val normalized = if (tag.isCityTag) tag else {
            val canonical = TopicUtils.canonicalTag(tag.tag)
            if (canonical == tag.tag) tag else tag.copy(tag = canonical)
        }
        val oldTag = getByName(normalized.tag)
        if (oldTag == null) {
            normalized.count = 1
            insert(normalized)
        } else {
            normalized.count = ++oldTag.count
            update(normalized)
        }
    }

    @Transaction
    suspend fun deleteOrUpdate(tag: Tag) {
        tag.count = --tag.count
        if (tag.count <= 0) {
            delete(tag)
        } else {
            update(tag)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: Tag): Long

    @Delete
    suspend fun delete(note: Tag)

    @Update
    suspend fun update(note: Tag)

    @Transaction
    @Query("SELECT * FROM Tag WHERE tag IS NOT NULL AND tag != '' AND is_city_tag IS 0 order by update_time desc")
    fun queryAll(): Flow<List<Tag>>

    @Transaction
    @Query("SELECT * FROM Tag order by update_time desc")
    suspend fun queryAllTagList(): List<Tag>

    @Query("SELECT * FROM Tag WHERE tag =:name LIMIT 1")
    suspend fun getByName(name: String): Tag?

    @Query("select count(*) from Tag")
    suspend fun getCount(): Int

    @Query("delete from Tag")
    suspend fun deleteAll()
}

