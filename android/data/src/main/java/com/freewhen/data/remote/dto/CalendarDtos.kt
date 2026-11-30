package com.freewhen.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SlotDto(
    @Json(name = "id") val id: String,
    @Json(name = "start_at") val startAt: String,
    @Json(name = "end_at") val endAt: String,
    @Json(name = "occupancy") val occupancy: String,
    @Json(name = "title") val title: String? = null,
    @Json(name = "note") val note: String? = null,
    @Json(name = "visibility") val visibility: String = "FRIENDS",
)

@JsonClass(generateAdapter = true)
data class DayNoteDto(
    @Json(name = "date") val date: String,
    @Json(name = "note") val note: String,
)

@JsonClass(generateAdapter = true)
data class CommentDto(
    @Json(name = "id") val id: String,
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_key") val targetKey: String,
    @Json(name = "author_name") val authorName: String,
    @Json(name = "body") val body: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "is_mine") val isMine: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class DayDto(
    @Json(name = "date") val date: String,
    @Json(name = "note") val note: String? = null,
    @Json(name = "slots") val slots: List<SlotDto> = emptyList(),
    @Json(name = "comments") val comments: List<CommentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class MonthDto(
    @Json(name = "year") val year: Int,
    @Json(name = "month") val month: Int,
    @Json(name = "days") val days: List<DayDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CreateSlotRequestDto(
    @Json(name = "start_at") val startAt: String,
    @Json(name = "end_at") val endAt: String,
    @Json(name = "occupancy") val occupancy: String,
    @Json(name = "title") val title: String? = null,
    @Json(name = "note") val note: String? = null,
    @Json(name = "visibility") val visibility: String = "FRIENDS",
)

@JsonClass(generateAdapter = true)
data class CreateCommentRequestDto(
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_key") val targetKey: String,
    @Json(name = "body") val body: String,
)

@JsonClass(generateAdapter = true)
data class SetDayNoteRequestDto(
    @Json(name = "note") val note: String,
)

@JsonClass(generateAdapter = true)
data class DayNoteAckDto(
    @Json(name = "date") val date: String,
    @Json(name = "note") val note: String,
)

@JsonClass(generateAdapter = true)
data class ProposalDto(
    @Json(name = "id") val id: String,
    @Json(name = "slot_id") val slotId: String,
    @Json(name = "comment_id") val commentId: String? = null,
    @Json(name = "author_name") val authorName: String,
    @Json(name = "body") val body: String,
    @Json(name = "status") val status: String,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class JoinMeetingRequestDto(
    @Json(name = "slot_id") val slotId: String,
)

@JsonClass(generateAdapter = true)
data class MeetingParticipantDto(
    @Json(name = "id") val id: String,
    @Json(name = "slot_id") val slotId: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "joined_at") val joinedAt: String,
    @Json(name = "is_me") val isMe: Boolean = false,
)
