package com.freewhen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val targetType: String,
    val targetKey: String,
    val authorName: String,
    val body: String,
    val createdAtEpochMs: Long,
    val isMine: Boolean,
) {
    companion object {
        const val TARGET_DAY = "DAY"
        const val TARGET_SLOT = "SLOT"
    }
}
