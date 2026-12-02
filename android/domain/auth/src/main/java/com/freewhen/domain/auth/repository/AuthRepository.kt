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

    /** Dev-only guest session (flavor `dev`). */
    fun skipAuth(): FlowBaseErrorWrapper<AuthSession>

    /** Удаляет аккаунт на сервере (stub) и очищает локальные данные. */
    fun deleteAccount(): FlowBaseErrorWrapper<Unit>

    /** Локально обновляет отображаемое имя в сессии. */
    fun updateDisplayName(displayName: String): FlowBaseErrorWrapper<AuthSession>
}
