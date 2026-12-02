package com.freewhen.data.repository.auth

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.network.safeApiCall
import com.freewhen.data.local.AuthSessionStore
import com.freewhen.data.local.AvatarFileStore
import com.freewhen.data.local.LocalDataWiper
import com.freewhen.data.remote.api.AuthApi
import com.freewhen.data.remote.api.AuthResponseDto
import com.freewhen.data.remote.api.DevAuthRequestDto
import com.freewhen.data.remote.api.GoogleAuthRequestDto
import com.freewhen.data.remote.api.LogoutRequestDto
import com.freewhen.data.remote.api.PatchMeRequestDto
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.model.DevTestAccount
import com.freewhen.domain.auth.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: AuthSessionStore,
    private val avatarFileStore: AvatarFileStore,
    private val localDataWiper: LocalDataWiper,
) : AuthRepository {

    override fun getSession(): FlowBaseErrorWrapper<AuthSession?> =
        sessionStore.sessionFlow.map { Either.Right(it) }

    override fun signInWithGoogle(
        idToken: String,
        email: String,
        displayName: String,
    ): FlowBaseErrorWrapper<AuthSession> = flow {
        if (idToken.isBlank()) {
            emit(Either.Left(MessageError("Не удалось получить данные Google-аккаунта")))
            return@flow
        }
        when (
            val result = safeApiCall {
                authApi.authGoogle(
                    GoogleAuthRequestDto(
                        idToken = idToken,
                        email = email.trim().ifBlank { null },
                        displayName = displayName.trim().ifBlank { null },
                    ),
                )
            }
        ) {
            is Either.Left -> emit(Either.Left(mapNetworkError(result.value, "Не удалось войти через Google")))
            is Either.Right -> {
                val session = result.value.toSession(isGuest = false, keepAvatar = null)
                sessionStore.save(session)
                emit(Either.Right(session))
            }
        }
    }

    override fun skipAuth(): FlowBaseErrorWrapper<AuthSession> = flow {
        when (
            val result = safeApiCall {
                authApi.authDev(
                    DevAuthRequestDto(
                        email = DevTestAccount.EMAIL,
                        displayName = DevTestAccount.DISPLAY_NAME,
                    ),
                )
            }
        ) {
            is Either.Left -> emit(Either.Left(mapNetworkError(result.value, "Не удалось войти тестовым аккаунтом")))
            is Either.Right -> {
                val session = result.value.toSession(isGuest = false, keepAvatar = null)
                sessionStore.save(session)
                emit(Either.Right(session))
            }
        }
    }

    override fun deleteAccount(): FlowBaseErrorWrapper<Unit> = flow {
        val current = sessionStore.getSession()
        if (current != null) {
            // Best-effort server delete; local wipe always happens.
            safeApiCall { authApi.deleteMe() }
            safeApiCall {
                authApi.logout(
                    authorization = "Bearer ${current.accessToken}",
                    body = LogoutRequestDto(refreshToken = current.refreshToken),
                )
            }
        }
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
        when (
            val result = safeApiCall {
                authApi.patchMe(PatchMeRequestDto(displayName = trimmed))
            }
        ) {
            is Either.Left -> emit(Either.Left(mapNetworkError(result.value, "Не удалось сохранить имя")))
            is Either.Right -> {
                val user = result.value
                val updated = current.copy(
                    userId = user.id,
                    email = user.email,
                    displayName = user.displayName,
                    isGuest = user.isGuest,
                )
                sessionStore.save(updated)
                emit(Either.Right(updated))
            }
        }
    }

    override fun updateAvatar(sourceUri: String): FlowBaseErrorWrapper<AuthSession> = flow {
        val current = sessionStore.getSession()
        if (current == null) {
            emit(Either.Left(MessageError("Нет активной сессии")))
            return@flow
        }
        if (sourceUri.isBlank()) {
            emit(Either.Left(MessageError("Фото не выбрано")))
            return@flow
        }
        val path = try {
            withContext(Dispatchers.IO) { avatarFileStore.copyFromUri(sourceUri) }
        } catch (error: Exception) {
            emit(Either.Left(MessageError(error.message ?: "Не удалось сохранить аватарку")))
            return@flow
        }
        val updated = current.copy(avatarPath = path)
        sessionStore.save(updated)
        emit(Either.Right(updated))
    }

    override fun clearAvatar(): FlowBaseErrorWrapper<AuthSession> = flow {
        val current = sessionStore.getSession()
        if (current == null) {
            emit(Either.Left(MessageError("Нет активной сессии")))
            return@flow
        }
        withContext(Dispatchers.IO) { avatarFileStore.deleteAll() }
        val updated = current.copy(avatarPath = "")
        sessionStore.save(updated)
        emit(Either.Right(updated))
    }

    private fun AuthResponseDto.toSession(
        isGuest: Boolean,
        keepAvatar: String?,
    ): AuthSession =
        AuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            email = user.email,
            displayName = user.displayName,
            isGuest = isGuest || user.isGuest,
            userId = user.id,
            avatarPath = keepAvatar.orEmpty(),
        )

    private fun mapNetworkError(
        error: com.freewhen.core.either.BaseError,
        fallback: String,
    ): com.freewhen.core.either.BaseError =
        when (error) {
            is MessageError -> error
            is ThrowableError -> {
                val http = error.throwable as? HttpException
                val detail = http?.response()?.errorBody()?.string()?.takeIf { it.isNotBlank() }
                MessageError(detail ?: error.throwable.message ?: fallback)
            }
            else -> MessageError(fallback)
        }
}
