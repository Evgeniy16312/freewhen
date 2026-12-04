package com.freewhen.data.remote.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.POST

interface CommonWindowApi {

    @POST("v1/common-window")
    suspend fun findWindows(
        @Body body: CommonWindowRequestDto,
    ): CommonWindowResponseDto

    @POST("v1/common-window/propose")
    suspend fun propose(
        @Body body: ProposeCommonWindowRequestDto,
    ): ProposeCommonWindowResponseDto
}

@JsonClass(generateAdapter = true)
data class CommonWindowRequestDto(
    @Json(name = "friend_ids") val friendIds: List<String>,
    @Json(name = "days") val days: Int = 7,
    @Json(name = "min_duration_minutes") val minDurationMinutes: Int = 45,
)

@JsonClass(generateAdapter = true)
data class CommonWindowResponseDto(
    @Json(name = "windows") val windows: List<CommonWindowDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CommonWindowDto(
    @Json(name = "start_at") val startAt: String,
    @Json(name = "end_at") val endAt: String,
    @Json(name = "duration_minutes") val durationMinutes: Int = 0,
    @Json(name = "participant_ids") val participantIds: List<String> = emptyList(),
    @Json(name = "grants") val grants: Map<String, String> = emptyMap(),
    @Json(name = "partial") val partial: Boolean = false,
    @Json(name = "source_events") val sourceEvents: List<CommonWindowSourceEventDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CommonWindowSourceEventDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "event_id") val eventId: String,
    @Json(name = "occupancy") val occupancy: String = "free",
)

@JsonClass(generateAdapter = true)
data class ProposeCommonWindowRequestDto(
    @Json(name = "friend_ids") val friendIds: List<String>,
    @Json(name = "start_at") val startAt: String,
    @Json(name = "end_at") val endAt: String,
    @Json(name = "body") val body: String = "",
)

@JsonClass(generateAdapter = true)
data class ProposeCommonWindowResponseDto(
    @Json(name = "host_event_id") val hostEventId: String? = null,
    @Json(name = "targets") val targets: List<ProposeCommonWindowTargetDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ProposeCommonWindowTargetDto(
    @Json(name = "friend_id") val friendId: String,
    @Json(name = "mode") val mode: String,
    @Json(name = "event_id") val eventId: String,
    @Json(name = "proposal_id") val proposalId: String? = null,
    @Json(name = "comment_id") val commentId: String? = null,
    @Json(name = "notification_id") val notificationId: String? = null,
)
