package com.freewhen.feature.auth.presentation.google

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.freewhen.domain.auth.model.AuthEnvironment
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import javax.inject.Inject
import javax.inject.Singleton

internal data class GoogleSignInResult(
    val idToken: String,
    val email: String,
    val displayName: String,
    val phoneNumber: String = "",
    val profilePictureUrl: String? = null,
)

internal sealed interface GoogleSignInOutcome {
    data class Success(val result: GoogleSignInResult) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Failure(val message: String) : GoogleSignInOutcome
}

@Singleton
internal class GoogleSignInHelper @Inject constructor(
    private val authEnvironment: AuthEnvironment,
) {
    suspend fun signIn(activity: Activity): GoogleSignInOutcome {
        if (!authEnvironment.hasGoogleClientId) {
            return GoogleSignInOutcome.Failure(
                "Не задан GOOGLE_WEB_CLIENT_ID в android/local.properties",
            )
        }

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(authEnvironment.googleWebClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(
                context = activity,
                request = request,
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                val email = google.id.trim()
                if (email.isBlank()) {
                    GoogleSignInOutcome.Failure("Google не вернул email")
                } else {
                    val name = google.displayName
                        ?.trim()
                        .orEmpty()
                        .ifBlank {
                            listOfNotNull(google.givenName, google.familyName)
                                .joinToString(" ")
                                .trim()
                        }
                        .ifBlank { email.substringBefore("@") }
                    GoogleSignInOutcome.Success(
                        GoogleSignInResult(
                            idToken = google.idToken,
                            email = email,
                            displayName = name,
                            phoneNumber = google.phoneNumber.orEmpty(),
                            profilePictureUrl = google.profilePictureUri?.toString(),
                        ),
                    )
                }
            } else {
                GoogleSignInOutcome.Failure("Неподдерживаемый тип credential")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Failure("Нет доступных Google-аккаунтов на устройстве")
        } catch (e: GoogleIdTokenParsingException) {
            GoogleSignInOutcome.Failure(e.message ?: "Ошибка разбора Google ID token")
        } catch (e: GetCredentialException) {
            GoogleSignInOutcome.Failure(e.message ?: "Не удалось войти через Google")
        } catch (e: Exception) {
            GoogleSignInOutcome.Failure(e.message ?: "Не удалось войти через Google")
        }
    }
}
