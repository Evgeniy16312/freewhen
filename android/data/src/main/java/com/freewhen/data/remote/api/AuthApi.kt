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
import retrofit2.http.Query

interface AuthApi {

    @POST("v1/auth/google")
    suspend fun authGoogle(
        @Body body: GoogleAuthRequestDto,
    ): AuthResponseDto

    @POST("v1/auth/register")
    suspend fun authRegister(
        @Body body: RegisterRequestDto,
    ): AuthResponseDto

    @POST("v1/auth/login")
    suspend fun authLogin(
        @Body body: LoginRequestDto,
    ): AuthResponseDto

    @POST("v1/auth/dev")
    suspend fun authDev(
        @Body body: DevAuthRequestDto,
    ): AuthResponseDto

    @POST("v1/auth/refresh")
    suspend fun refresh(
        @Body body: RefreshRequestDto,
    ): AuthResponseDto

    @POST("v1/auth/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String?,
        @Body body: LogoutRequestDto,
    ): Response<Unit>

    @GET("v1/me")
    suspend fun me(): UserDto

    @PATCH("v1/me")
    suspend fun patchMe(
        @Body body: PatchMeRequestDto,
    ): UserDto

    @DELETE("v1/me")
    suspend fun deleteMe(): Response<Unit>

    @PUT("v1/me/device-token")
    suspend fun upsertDeviceToken(
        @Body body: UpsertDeviceTokenRequestDto,
    ): DeviceTokenResponseDto

    @DELETE("v1/me/device-token")
    suspend fun deleteDeviceToken(
        @Query("token") token: String,
    ): DeviceTokenResponseDto
}

@JsonClass(generateAdapter = true)
data class GoogleAuthRequestDto(
    @Json(name = "id_token") val idToken: String,
    @Json(name = "email") val email: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
)

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String,
    @Json(name = "display_name") val displayName: String? = null,
)

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String,
)

@JsonClass(generateAdapter = true)
data class DevAuthRequestDto(
    @Json(name = "email") val email: String,
    @Json(name = "display_name") val displayName: String,
)

@JsonClass(generateAdapter = true)
data class RefreshRequestDto(
    @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class LogoutRequestDto(
    @Json(name = "refresh_token") val refreshToken: String? = null,
)

@JsonClass(generateAdapter = true)
data class PatchMeRequestDto(
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "phone_hash") val phoneHash: String? = null,
    /** Plain E.164; also returned on UserDto for the account owner. */
    @Json(name = "phone_e164") val phoneE164: String? = null,
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "user") val user: UserDto,
)

@JsonClass(generateAdapter = true)
data class UserDto(
    @Json(name = "id") val id: String,
    @Json(name = "email") val email: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "avatar_url") val avatarUrl: String = "",
    @Json(name = "is_guest") val isGuest: Boolean = false,
    @Json(name = "phone_hash") val phoneHash: String? = null,
    @Json(name = "phone_e164") val phoneE164: String? = null,
    @Json(name = "default_visibility") val defaultVisibility: String? = null,
)

@JsonClass(generateAdapter = true)
data class UpsertDeviceTokenRequestDto(
    @Json(name = "token") val token: String,
    @Json(name = "platform") val platform: String = "android",
)

@JsonClass(generateAdapter = true)
data class DeviceTokenResponseDto(
    @Json(name = "ok") val ok: Boolean = true,
)
