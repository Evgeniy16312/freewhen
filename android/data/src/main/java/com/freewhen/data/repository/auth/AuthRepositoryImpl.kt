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
import com.freewhen.data.remote.api.LoginRequestDto
import com.freewhen.data.remote.api.LogoutRequestDto
import com.freewhen.data.remote.api.PatchMeRequestDto
import com.freewhen.data.remote.api.RegisterRequestDto
import com.freewhen.domain.auth.model.AuthSession
import com.freewhen.domain.auth.model.DevTestAccount
import com.freewhen.domain.auth.repository.AuthRepository
import com.freewhen.domain.friends.hash.ContactHasher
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
        phoneNumber: String?,
        profilePictureUrl: String?,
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
                val avatarPath = profilePictureUrl
                    ?.takeIf { it.isNotBlank() }
                    ?.let { url ->
                        runCatching {
                            withContext(Dispatchers.IO) { avatarFileStore.copyFromUri(url) }
                        }.getOrNull()
                    }
                val session = result.value.toSession(isGuest = false, keepAvatar = avatarPath)
                awaitReplaceSession(session)
                // Телефон опционален: ошибка patch не должна ронять весь Google-вход.
                when (val withPhone = attachPhoneHash(session, phoneNumber)) {
                    is Either.Left -> emit(Either.Right(session))
                    is Either.Right -> emit(Either.Right(withPhone.value))
                }
            }
        }
    }

    override fun registerWithPassword(
        email: String,
        password: String,
        displayName: String,
    ): FlowBaseErrorWrapper<AuthSession> = flow {
        when (
            val result = safeApiCall {
                authApi.authRegister(
                    RegisterRequestDto(
                        email = email.trim(),
                        password = password,
                        displayName = displayName.trim().ifBlank { null },
                    ),
                )
            }
        ) {
            is Either.Left -> emit(Either.Left(mapNetworkError(result.value, "Не удалось зарегистрироваться")))
            is Either.Right -> {
                val session = result.value.toSession(isGuest = false, keepAvatar = null)
                awaitReplaceSession(session)
                emit(Either.Right(session))
            }
        }
    }

    override fun loginWithPassword(
        email: String,
        password: String,
    ): FlowBaseErrorWrapper<AuthSession> = flow {
        when (
            val result = safeApiCall {
                authApi.authLogin(
                    LoginRequestDto(
                        email = email.trim(),
                        password = password,
                    ),
                )
            }
        ) {
            is Either.Left -> emit(Either.Left(mapNetworkError(result.value, "Не удалось войти")))
            is Either.Right -> {
                val session = result.value.toSession(isGuest = false, keepAvatar = null)
                awaitReplaceSession(session)
                emit(Either.Right(session))
            }
        }
    }

    override fun updatePhoneNumber(phoneNumber: String): FlowBaseErrorWrapper<AuthSession> = flow {
        val current = sessionStore.getSession()
        if (current == null) {
            emit(Either.Left(MessageError("Нет активной сессии")))
            return@flow
        }
        when (val withPhone = attachPhoneHash(current, phoneNumber)) {
            is Either.Left -> emit(Either.Left(withPhone.value))
            is Either.Right -> emit(Either.Right(withPhone.value))
        }
    }

    override fun skipAuth(): FlowBaseErrorWrapper<AuthSession> =
        signInWithDev(
            email = DevTestAccount.EMAIL,
            displayName = DevTestAccount.DISPLAY_NAME,
            phoneNumber = null,
        )

    override fun signInWithDev(
        email: String,
        displayName: String,
        phoneNumber: String?,
    ): FlowBaseErrorWrapper<AuthSession> = flow {
        when (
            val result = safeApiCall {
                authApi.authDev(
                    DevAuthRequestDto(
                        email = email.trim(),
                        displayName = displayName.trim(),
                    ),
                )
            }
        ) {
            is Either.Left -> {
                emit(Either.Left(mapNetworkError(result.value, "Не удалось войти")))
                return@flow
            }
            is Either.Right -> {
                val session = result.value.toSession(isGuest = false, keepAvatar = null)
                awaitReplaceSession(session)
                // Телефон опционален: ошибка patch не должна ронять вход.
                when (val withPhone = attachPhoneHash(session, phoneNumber)) {
                    is Either.Left -> emit(Either.Right(session))
                    is Either.Right -> emit(Either.Right(withPhone.value))
                }
            }
        }
    }

    override fun logout(): FlowBaseErrorWrapper<Unit> = flow {
        val current = sessionStore.getSession()
        if (current != null) {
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
                    hasPhoneHash = !user.phoneHash.isNullOrBlank() || current.hasPhoneHash,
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

    private suspend fun awaitReplaceSession(session: AuthSession) {
        val previous = sessionStore.getSession()
        if (previous != null && previous.userId != session.userId) {
            localDataWiper.wipeCachedUserData()
        }
        sessionStore.save(session)
    }

    private suspend fun attachPhoneHash(
        session: AuthSession,
        phoneNumber: String?,
    ): Either<com.freewhen.core.either.BaseError, AuthSession> {
        val phone = phoneNumber?.trim().orEmpty()
        if (phone.isBlank()) return Either.Right(session)
        val phoneHash = ContactHasher.hashPhone(phone)
        return when (
            val patch = safeApiCall {
                authApi.patchMe(PatchMeRequestDto(phoneHash = phoneHash))
            }
        ) {
            is Either.Left -> Either.Left(
                mapNetworkError(
                    patch.value,
                    "Вошли, но не удалось сохранить телефон для поиска друзей",
                ),
            )
            is Either.Right -> {
                val updated = session.copy(
                    userId = patch.value.id,
                    email = patch.value.email,
                    displayName = patch.value.displayName,
                    isGuest = patch.value.isGuest,
                    hasPhoneHash = !patch.value.phoneHash.isNullOrBlank() || session.hasPhoneHash,
                )
                sessionStore.save(updated)
                Either.Right(updated)
            }
        }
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
            hasPhoneHash = !user.phoneHash.isNullOrBlank(),
        )

    private fun mapNetworkError(
        error: com.freewhen.core.either.BaseError,
        fallback: String,
    ): com.freewhen.core.either.BaseError =
        when (error) {
            is MessageError -> error
            is ThrowableError -> {
                val http = error.throwable as? HttpException
                val body = http?.response()?.errorBody()?.string().orEmpty()
                val detail = extractDetail(body)
                MessageError(detail ?: error.throwable.message ?: fallback)
            }
            else -> MessageError(fallback)
        }

    private fun extractDetail(body: String): String? {
        if (body.isBlank()) return null
        val match = DETAIL_REGEX.find(body) ?: return body.take(200)
        return match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: body.take(200)
    }

    private companion object {
        val DETAIL_REGEX = Regex("\"detail\"\\s*:\\s*\"([^\"]+)\"")
    }
}
