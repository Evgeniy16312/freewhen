package com.freewhen.data.remote.api

import com.freewhen.data.remote.dto.CommentDto
import com.freewhen.data.remote.dto.CreateCommentRequestDto
import com.freewhen.data.remote.dto.CreateSlotRequestDto
import com.freewhen.data.remote.dto.DayDto
import com.freewhen.data.remote.dto.DayNoteAckDto
import com.freewhen.data.remote.dto.JoinMeetingRequestDto
import com.freewhen.data.remote.dto.MeetingParticipantDto
import com.freewhen.data.remote.dto.MonthDto
import com.freewhen.data.remote.dto.ProposalDto
import com.freewhen.data.remote.dto.SetDayNoteRequestDto
import com.freewhen.data.remote.dto.SlotDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Контракт бэкенда календаря. Пока сервер не подключён — вызовы не используются репозиторием.
 */
interface CalendarApi {

    @GET("v1/calendar/month")
    suspend fun getMonth(
        @Query("year") year: Int,
        @Query("month") month: Int,
    ): MonthDto

    @GET("v1/calendar/days/{date}")
    suspend fun getDay(
        @Path("date") date: String,
    ): DayDto

    @POST("v1/calendar/slots")
    suspend fun createSlot(
        @Body body: CreateSlotRequestDto,
    ): SlotDto

    @DELETE("v1/calendar/slots/{slotId}")
    suspend fun deleteSlot(
        @Path("slotId") slotId: String,
    )

    @PUT("v1/calendar/days/{date}/note")
    suspend fun setDayNote(
        @Path("date") date: String,
        @Body body: SetDayNoteRequestDto,
    ): DayNoteAckDto

    @GET("v1/calendar/threads")
    suspend fun getComments(
        @Query("target_type") targetType: String,
        @Query("target_key") targetKey: String,
    ): List<CommentDto>

    @POST("v1/calendar/comments")
    suspend fun addComment(
        @Body body: CreateCommentRequestDto,
    ): CommentDto

    @POST("v1/calendar/proposals/{proposalId}/confirm")
    suspend fun confirmProposal(
        @Path("proposalId") proposalId: String,
    ): ProposalDto

    @POST("v1/calendar/proposals/{proposalId}/decline")
    suspend fun declineProposal(
        @Path("proposalId") proposalId: String,
    ): ProposalDto

    @POST("v1/calendar/meetings/join")
    suspend fun joinMeeting(
        @Body body: JoinMeetingRequestDto,
    ): MeetingParticipantDto
}
