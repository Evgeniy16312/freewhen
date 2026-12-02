package com.freewhen.domain.auth.model

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val email: String,
    val displayName: String,
    val isGuest: Boolean = false,
)
