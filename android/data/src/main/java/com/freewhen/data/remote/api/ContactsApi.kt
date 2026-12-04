package com.freewhen.data.remote.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Синк хешей контактов с бэкендом.
 * Локальный список строится из телефонной книги; matches обогащают найденных пользователей FreeWhen.
 */
interface ContactsApi {

    @POST("v1/contacts/sync")
    suspend fun syncContacts(
        @Body body: ContactsSyncRequestDto,
    ): ContactsSyncResponseDto

    @GET("v1/friends")
    suspend fun listFriends(): FriendsResponseDto
}

@JsonClass(generateAdapter = true)
data class FriendsResponseDto(
    @Json(name = "friends") val friends: List<ContactMatchDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ContactsSyncRequestDto(
    @Json(name = "hashes") val hashes: List<String>,
)

@JsonClass(generateAdapter = true)
data class ContactsSyncResponseDto(
    @Json(name = "matches") val matches: List<ContactMatchDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ContactMatchDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "phone_hash") val phoneHash: String? = null,
    @Json(name = "email_hash") val emailHash: String? = null,
    @Json(name = "mutual") val mutual: Boolean = true,
    @Json(name = "today_hint") val todayHint: String? = null,
    @Json(name = "grant") val grant: String? = null,
)
