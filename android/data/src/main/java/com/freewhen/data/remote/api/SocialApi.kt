package com.freewhen.data.remote.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SocialApi {

    @GET("v1/comments")
    suspend fun listComments(
        @Query("target_type") targetType: String,
        @Query("target_key") targetKey: String,
        @Query("owner_id") ownerId: String? = null,
    ): CommentsResponseDto

    @POST("v1/comments")
    suspend fun createComment(
        @Body body: CreateCommentRequestDto,
    ): CommentDto

    @GET("v1/me/proposals")
    suspend fun listMyProposals(
        @Query("status") status: String? = "proposed",
    ): ProposalsResponseDto

    @GET("v1/events/{eventId}/proposals")
    suspend fun listEventProposals(
        @Path("eventId") eventId: String,
    ): ProposalsResponseDto

    @POST("v1/proposals/{proposalId}/confirm")
    suspend fun confirmProposal(
        @Path("proposalId") proposalId: String,
    ): ProposalDto

    @POST("v1/proposals/{proposalId}/decline")
    suspend fun declineProposal(
        @Path("proposalId") proposalId: String,
    ): ProposalDto

    @POST("v1/events/{eventId}/join")
    suspend fun joinMeeting(
        @Path("eventId") eventId: String,
    ): ParticipantDto

    @GET("v1/events/{eventId}/participants")
    suspend fun listParticipants(
        @Path("eventId") eventId: String,
    ): ParticipantsResponseDto

    @GET("v1/notifications")
    suspend fun listNotifications(
        @Query("unread_only") unreadOnly: Boolean = false,
    ): NotificationsResponseDto

    @POST("v1/notifications/read")
    suspend fun markNotificationsRead(
        @Body body: ReadNotificationsRequestDto,
    ): ReadNotificationsResponseDto
}

@JsonClass(generateAdapter = true)
data class CommentsResponseDto(
    @Json(name = "comments") val comments: List<CommentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CommentDto(
    @Json(name = "id") val id: String,
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_key") val targetKey: String,
    @Json(name = "author_id") val authorId: String? = null,
    @Json(name = "author_name") val authorName: String = "",
    @Json(name = "body") val body: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "is_mine") val isMine: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class CreateCommentRequestDto(
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_key") val targetKey: String,
    @Json(name = "body") val body: String,
    @Json(name = "as_proposal") val asProposal: Boolean = true,
    @Json(name = "owner_id") val ownerId: String? = null,
)

@JsonClass(generateAdapter = true)
data class ProposalsResponseDto(
    @Json(name = "proposals") val proposals: List<ProposalDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ProposalDto(
    @Json(name = "id") val id: String,
    @Json(name = "event_id") val eventId: String,
    @Json(name = "comment_id") val commentId: String? = null,
    @Json(name = "author_id") val authorId: String? = null,
    @Json(name = "author_name") val authorName: String = "",
    @Json(name = "body") val body: String,
    @Json(name = "status") val status: String,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class ParticipantsResponseDto(
    @Json(name = "participants") val participants: List<ParticipantDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ParticipantDto(
    @Json(name = "id") val id: String,
    @Json(name = "event_id") val eventId: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "joined_at") val joinedAt: String,
    @Json(name = "is_me") val isMe: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class NotificationsResponseDto(
    @Json(name = "notifications") val notifications: List<NotificationDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class NotificationDto(
    @Json(name = "id") val id: String,
    @Json(name = "type") val type: String,
    @Json(name = "payload") val payload: Map<String, String> = emptyMap(),
    @Json(name = "is_read") val isRead: Boolean = false,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class ReadNotificationsRequestDto(
    @Json(name = "ids") val ids: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ReadNotificationsResponseDto(
    @Json(name = "updated") val updated: Int = 0,
)
