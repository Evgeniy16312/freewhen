package com.freewhen.domain.auth.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun getSession(): FlowBaseErrorWrapper<AuthSession?>

    /**
     * Boot gate: local session + `GET /v1/me`.
     * If the account was deleted / token invalid — wipe and return null (open auth).
     */
    suspend fun resolveBootSession(): AuthSession?

    /** Emitted after forced local logout (e.g. 401 on deleted account). */
    fun observeForcedLogout(): Flow<Unit>

    fun signInWithGoogle(
        idToken: String,
        email: String,
        displayName: String,
        phoneNumber: String? = null,
        profilePictureUrl: String? = null,
    ): FlowBaseErrorWrapper<AuthSession>

    fun registerWithPassword(
        email: String,
        password: String,
        displayName: String,
    ): FlowBaseErrorWrapper<AuthSession>

    fun loginWithPassword(
        email: String,
        password: String,
    ): FlowBaseErrorWrapper<AuthSession>

    /** Сохраняет phone_hash для contacts sync (номер на сервер не уходит). */
    fun updatePhoneNumber(phoneNumber: String): FlowBaseErrorWrapper<AuthSession>

    /** Dev-only: вход стабильным тестовым аккаунтом через `/v1/auth/dev`. */
    fun skipAuth(): FlowBaseErrorWrapper<AuthSession>

    /**
     * Dev-only: регистрация / вход любым email через `/v1/auth/dev`.
     * Опциональный [phoneNumber] хешируется и пишется в `PATCH /v1/me` (для contacts sync).
     */
    fun signInWithDev(
        email: String,
        displayName: String,
        phoneNumber: String?,
    ): FlowBaseErrorWrapper<AuthSession>

    /** Выход: revoke refresh на сервере (best-effort) и полный локальный wipe. */
    fun logout(): FlowBaseErrorWrapper<Unit>

    /** Удаляет аккаунт на сервере и очищает локальные данные. */
    fun deleteAccount(): FlowBaseErrorWrapper<Unit>

    /** Локально обновляет отображаемое имя в сессии. */
    fun updateDisplayName(displayName: String): FlowBaseErrorWrapper<AuthSession>

    /**
     * Копирует выбранное фото во внутреннее хранилище и сохраняет путь в сессии.
     * @param sourceUri content:// или file:// URI выбранного изображения
     */
    fun updateAvatar(sourceUri: String): FlowBaseErrorWrapper<AuthSession>

    /** Удаляет локальную аватарку. */
    fun clearAvatar(): FlowBaseErrorWrapper<AuthSession>
}
