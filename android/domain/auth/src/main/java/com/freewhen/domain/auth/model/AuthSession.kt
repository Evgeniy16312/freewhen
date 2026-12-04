package com.freewhen.domain.auth.model

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val email: String,
    val displayName: String,
    val isGuest: Boolean = false,
    /** Server user id (UUID string), empty for legacy local-only sessions. */
    val userId: String = "",
    /** Absolute path to a locally cached avatar image, if any. */
    val avatarPath: String = "",
    /** Есть ли phone_hash на сервере. */
    val hasPhoneHash: Boolean = false,
    /**
     * 10 национальных цифр для UI (маска). На сервер уходит только hash;
     * номер храним локально, чтобы показывать в профиле.
     */
    val localPhoneDigits: String = "",
)
