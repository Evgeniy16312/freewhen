package com.freewhen.domain.calendar.model

import java.time.Instant

enum class ProposalStatus {
    PROPOSED,
    CONFIRMED,
    DECLINED,
}

data class SlotProposal(
    val id: String,
    val slotId: String,
    val commentId: String?,
    val authorName: String,
    val body: String,
    val status: ProposalStatus,
    val createdAt: Instant,
)

data class MeetingParticipant(
    val id: String,
    val slotId: String,
    val displayName: String,
    val joinedAt: Instant,
    val isMe: Boolean,
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: Instant,
    val isRead: Boolean,
)
