package com.freewhen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "friends")
data class FriendEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val phoneHash: String,
    val todayHint: String,
    val grant: String,
    val mutual: Boolean,
)
