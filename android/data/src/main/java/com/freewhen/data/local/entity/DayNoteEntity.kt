package com.freewhen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "day_notes")
data class DayNoteEntity(
    @PrimaryKey val dateIso: String,
    val note: String,
)
