package com.freewhen.data.notify

import com.freewhen.core.network.safeApiCall
import com.freewhen.data.local.AuthSessionStore
import com.freewhen.data.remote.api.AuthApi
import com.freewhen.data.remote.api.UpsertDeviceTokenRequestDto
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Registers the FCM device token with the backend after login / onNewToken.
 * No-op when Firebase is not configured (missing google-services.json).
 */
@Singleton
class PushTokenRegistrar @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: AuthSessionStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun syncInBackground() {
        scope.launch { runCatching { syncNow() } }
    }

    suspend fun syncNow() = withContext(Dispatchers.IO) {
        if (!firebaseReady()) return@withContext
        val session = sessionStore.getSession() ?: return@withContext
        if (session.accessToken.isBlank()) return@withContext

        val token = runCatching {
            FirebaseMessaging.getInstance().token.await()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext

        safeApiCall {
            authApi.upsertDeviceToken(
                UpsertDeviceTokenRequestDto(token = token, platform = "android"),
            )
        }
    }

    fun onNewToken(token: String) {
        if (token.isBlank()) return
        scope.launch {
            val session = sessionStore.getSession() ?: return@launch
            if (session.accessToken.isBlank()) return@launch
            safeApiCall {
                authApi.upsertDeviceToken(
                    UpsertDeviceTokenRequestDto(token = token, platform = "android"),
                )
            }
        }
    }

    private fun firebaseReady(): Boolean =
        runCatching {
            FirebaseApp.getInstance()
            true
        }.getOrDefault(false)
}
