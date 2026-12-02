package com.freewhen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "slots")
data class SlotEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val startAtEpochMs: Long,
    val endAtEpochMs: Long,
    val occupancy: String,
    val title: String?,
    val note: String?,
    val visibility: String = "FRIENDS",
)
