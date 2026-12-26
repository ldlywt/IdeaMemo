package com.ldlywt.note.bean

import com.ldlywt.note.platform.currentTimeMillis

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity
data class Tag(
    @PrimaryKey val tag: String,
    @ColumnInfo(name = "create_time") val createTime: Long = currentTimeMillis(),
    @ColumnInfo(name = "update_time") val updateTime: Long = currentTimeMillis(),
    @ColumnInfo(name = "is_collected") var isCollected: Boolean = false,
    @ColumnInfo(name = "is_deleted") var isDeleted: Boolean = false,
    @ColumnInfo(name = "is_city_tag") var isCityTag: Boolean = false,
    @ColumnInfo(name = "count") var count: Int = 0,
) {
    override fun toString(): String {
        return tag
    }
}