package com.ldlywt.note.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ldlywt.note.bean.Tag
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    /**
     * 标签已存在时只递增计数，保留库中原行的置顶/城市/删除标记与
     * 创建/更新时间（P1-16）：调用方手里的多是新建 Tag（isCollected=false、
     * 时间=now），整行 update 会把置顶标签清掉。计数随后还会由
     * recountAndCleanupTags 按实际关联数校正。
     */
    @Transaction
    fun insertOrUpdate(tag: Tag) {
        val oldTag = getByName(tag.tag)
        if (oldTag == null) {
            tag.count = 1
            insert(tag)
        } else {
            oldTag.count += 1
            update(oldTag)
            // 同步调用方副本的计数，避免它拿着旧计数再写回
            tag.count = oldTag.count
        }
    }

    @Transaction
    fun deleteOrUpdate(tag: Tag) {
        // 同样以库中原行为准递减，不用调用方可能过期的副本整行覆盖
        val current = getByName(tag.tag) ?: tag
        current.count -= 1
        tag.count = current.count
        if (current.count <= 0) {
            delete(current)
        } else {
            update(current)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(tag: Tag): Long

    @Delete
    fun delete(note: Tag)

    @Update
    fun update(note: Tag)

    @Transaction
    @Query("SELECT * FROM Tag WHERE tag IS NOT NULL AND tag != '' AND is_city_tag IS 0 order by update_time desc")
    fun queryAll(): Flow<List<Tag>>

    @Transaction
    @Query("SELECT * FROM Tag order by update_time desc")
    fun queryAllTagList(): List<Tag>

    @Query("SELECT * FROM Tag WHERE tag =:name LIMIT 1")
    fun getByName(name: String): Tag?

    @Query("select count(*) from Tag")
    fun getCount(): Int

    @Query("delete from Tag")
    fun deleteAll()
}

