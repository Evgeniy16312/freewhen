package com.freewhen.domain.friends.model

import java.time.Instant

data class CommonWindow(
    val startAt: Instant,
    val endAt: Instant,
    val durationMinutes: Int,
    val participantIds: List<String>,
    val grants: Map<String, String>,
    val partial: Boolean,
    val sourceEventIdsByUser: Map<String, String>,
)

data class CommonWindowProposeResult(
    val hostEventId: String?,
    val targetEventIds: List<String>,
)
