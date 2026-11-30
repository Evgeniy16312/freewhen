package com.freewhen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "proposals")
data class ProposalEntity(
    @PrimaryKey val id: String,
    val slotId: String,
    val commentId: String?,
    val authorName: String,
    val body: String,
    val status: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "meeting_participants")
data class MeetingParticipantEntity(
    @PrimaryKey val id: String,
    val slotId: String,
    val displayName: String,
    val joinedAtEpochMs: Long,
    val isMe: Boolean,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val createdAtEpochMs: Long,
    val isRead: Boolean,
)
