package com.freewhen.data.repository.auth

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.data.local.AuthSessionStore
import com.freewhen.data.local.LocalDataWiper
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val sessionStore: AuthSessionStore,
    private val localDataWiper: LocalDataWiper,
) : AuthRepository {

    override fun getSession(): FlowBaseErrorWrapper<AuthSession?> =
        sessionStore.sessionFlow.map { Either.Right(it) }

    override fun signInWithGoogle(
        idToken: String,
        email: String,
        displayName: String,
    ): FlowBaseErrorWrapper<AuthSession> = flow {
        delay(300)
        if (idToken.isBlank() || email.isBlank()) {
            emit(Either.Left(MessageError("Не удалось получить данные Google-аккаунта")))
            return@flow
        }
        // Обмен idToken на access/refresh появится с бэкендом.
        val session = AuthSession(
            accessToken = "google-$idToken".take(120),
            refreshToken = "refresh-${email.hashCode()}",
            email = email.trim(),
            displayName = displayName.ifBlank { email.substringBefore("@") },
            isGuest = false,
        )
        sessionStore.save(session)
        emit(Either.Right(session))
    }

    override fun skipAuth(): FlowBaseErrorWrapper<AuthSession> = flow {
        delay(200)
        val session = AuthSession(
            accessToken = "guest-access",
            refreshToken = "guest-refresh",
            email = "guest@freewhen.local",
            displayName = "Гость",
            isGuest = true,
        )
        sessionStore.save(session)
        emit(Either.Right(session))
    }

    override fun deleteAccount(): FlowBaseErrorWrapper<Unit> = flow {
        delay(300)
        // Серверный DELETE /me появится с бэкендом; сейчас — полный локальный wipe.
        localDataWiper.wipeAll()
        emit(Either.Right(Unit))
    }

    override fun updateDisplayName(displayName: String): FlowBaseErrorWrapper<AuthSession> = flow {
        val current = sessionStore.getSession()
        if (current == null) {
            emit(Either.Left(MessageError("Нет активной сессии")))
            return@flow
        }
        val trimmed = displayName.trim()
        if (trimmed.isBlank()) {
            emit(Either.Left(MessageError("Укажите имя")))
            return@flow
        }
        val updated = current.copy(displayName = trimmed)
        sessionStore.save(updated)
        emit(Either.Right(updated))
    }
}
