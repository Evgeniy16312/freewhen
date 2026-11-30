package com.freewhen.domain.auth.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.auth.model.AuthSession

interface AuthRepository {
    fun requestOtp(phone: String): FlowBaseErrorWrapper<Unit>

    fun verifyOtp(
        phone: String,
        code: String,
    ): FlowBaseErrorWrapper<AuthSession>

    /** Удаляет аккаунт на сервере (stub) и очищает локальные данные. */
    fun deleteAccount(): FlowBaseErrorWrapper<Unit>
}
