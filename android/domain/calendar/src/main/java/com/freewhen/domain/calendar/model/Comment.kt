package com.freewhen.domain.calendar.model

import java.time.Instant
import java.time.LocalDate

sealed interface CommentTarget {
    data class Day(val date: LocalDate) : CommentTarget
    data class Slot(val slotId: String) : CommentTarget
}

data class Comment(
    val id: String,
    val target: CommentTarget,
    val authorName: String,
    val body: String,
    val createdAt: Instant,
    val isMine: Boolean,
)
