package com.freewhen.domain.auth.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession

interface AuthRepository {
    fun getSession(): FlowBaseErrorWrapper<AuthSession?>

    fun signInWithGoogle(
        idToken: String,
        email: String,
        displayName: String,
    ): FlowBaseErrorWrapper<AuthSession>

    /** Dev-only: вход стабильным тестовым аккаунтом через `/v1/auth/dev`. */
    fun skipAuth(): FlowBaseErrorWrapper<AuthSession>

    /** Удаляет аккаунт на сервере (stub) и очищает локальные данные. */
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
