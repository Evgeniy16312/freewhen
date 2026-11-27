package com.freewhen.data.repository.auth

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor() : AuthRepository {

    override fun requestOtp(phone: String): FlowBaseErrorWrapper<Unit> = flow {
        delay(400)
        if (phone.length < 11) {
            emit(Either.Left(MessageError("Некорректный номер телефона")))
        } else {
            emit(Either.Right(Unit))
        }
    }

    override fun verifyOtp(
        phone: String,
        code: String,
    ): FlowBaseErrorWrapper<AuthSession> = flow {
        delay(400)
        if (code != "123456") {
            emit(Either.Left(MessageError("Неверный код")))
        } else {
            emit(
                Either.Right(
                    AuthSession(
                        accessToken = "dev-access-token",
                        refreshToken = "dev-refresh-token",
                        phone = phone,
                    ),
                ),
            )
        }
    }
}
