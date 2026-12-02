package com.freewhen.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "day_notes",
    primaryKeys = ["ownerId", "dateIso"],
)
data class DayNoteEntity(
    val ownerId: String,
    val dateIso: String,
    val note: String,
)
