package com.freewhen.data.remote.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface EventsApi {

    @GET("v1/me/events")
    suspend fun listMyEvents(
        @Query("from") from: String,
        @Query("to") to: String,
    ): EventsResponseDto

    @POST("v1/me/events")
    suspend fun createMyEvent(
        @Body body: CreateEventRequestDto,
    ): EventDto

    @PATCH("v1/me/events/{eventId}")
    suspend fun patchMyEvent(
        @Path("eventId") eventId: String,
        @Body body: PatchEventRequestDto,
    ): EventDto

    @DELETE("v1/me/events/{eventId}")
    suspend fun deleteMyEvent(
        @Path("eventId") eventId: String,
    ): Response<Unit>

    @POST("v1/me/events/sync-busy")
    suspend fun syncBusy(
        @Header("Authorization") authorization: String,
        @Body body: SyncBusyRequestDto,
    ): SyncBusyResponseDto

    @GET("v1/me/days")
    suspend fun listMyDays(
        @Query("from") from: String,
        @Query("to") to: String,
    ): DaysResponseDto

    @PUT("v1/me/days/{date}/note")
    suspend fun putMyDayNote(
        @Path("date") date: String,
        @Body body: SetDayNoteRequestDto,
    ): DayNoteDto

    @GET("v1/users/{userId}/events")
    suspend fun listUserEvents(
        @Path("userId") userId: String,
        @Query("from") from: String,
        @Query("to") to: String,
    ): EventsResponseDto

    @GET("v1/users/{userId}/days")
    suspend fun listUserDays(
        @Path("userId") userId: String,
        @Query("from") from: String,
        @Query("to") to: String,
    ): DaysResponseDto
}

@JsonClass(generateAdapter = true)
data class EventsResponseDto(
    @Json(name = "events") val events: List<EventDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class EventDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_id") val ownerId: String,
    @Json(name = "start_at") val startAt: String,
    @Json(name = "end_at") val endAt: String,
    @Json(name = "occupancy") val occupancy: String,
    @Json(name = "visibility") val visibility: String = "friends",
    @Json(name = "title") val title: String = "",
    @Json(name = "note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class CreateEventRequestDto(
    @Json(name = "start_at") val startAt: String,
    @Json(name = "end_at") val endAt: String,
    @Json(name = "occupancy") val occupancy: String,
    @Json(name = "visibility") val visibility: String = "friends",
    @Json(name = "title") val title: String = "",
    @Json(name = "note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class PatchEventRequestDto(
    @Json(name = "start_at") val startAt: String? = null,
    @Json(name = "end_at") val endAt: String? = null,
    @Json(name = "occupancy") val occupancy: String? = null,
    @Json(name = "visibility") val visibility: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "note") val note: String? = null,
)

@JsonClass(generateAdapter = true)
data class SyncBusyRequestDto(
    @Json(name = "from") val from: String,
    @Json(name = "to") val to: String,
    @Json(name = "source") val source: String = "device_calendar",
    @Json(name = "blocks") val blocks: List<BusyBlockDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class BusyBlockDto(
    @Json(name = "start_at") val startAt: String,
    @Json(name = "end_at") val endAt: String,
    @Json(name = "external_key") val externalKey: String,
)

@JsonClass(generateAdapter = true)
data class SyncBusyResponseDto(
    @Json(name = "deleted") val deleted: Int = 0,
    @Json(name = "created") val created: Int = 0,
    @Json(name = "source") val source: String = "",
)

@JsonClass(generateAdapter = true)
data class DaysResponseDto(
    @Json(name = "days") val days: List<DayNoteDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DayNoteDto(
    @Json(name = "date") val date: String,
    @Json(name = "note") val note: String,
)

@JsonClass(generateAdapter = true)
data class SetDayNoteRequestDto(
    @Json(name = "note") val note: String,
)
