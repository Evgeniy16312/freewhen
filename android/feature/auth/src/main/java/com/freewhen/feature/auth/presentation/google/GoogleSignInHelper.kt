package com.freewhen.feature.auth.presentation.google

import android.app.Activity
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.freewhen.core.either.ErrorCodes
import com.freewhen.domain.auth.model.AuthEnvironment
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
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
    /** [message] — [ErrorCodes] или detail от Google. */
    data class Failure(val message: String) : GoogleSignInOutcome
}

@Singleton
internal class GoogleSignInHelper @Inject constructor(
    private val authEnvironment: AuthEnvironment,
) {
    suspend fun signIn(activity: Activity): GoogleSignInOutcome {
        if (!authEnvironment.hasGoogleClientId) {
            return GoogleSignInOutcome.Failure(ErrorCodes.GOOGLE_CLIENT_ID_MISSING)
        }

        val clientId = authEnvironment.googleWebClientId
        val credentialManager = CredentialManager.create(activity)

        return try {
            parseCredential(
                credentialManager.getCredential(
                    context = activity,
                    request = GetCredentialRequest.Builder()
                        .addCredentialOption(
                            GetGoogleIdOption.Builder()
                                .setFilterByAuthorizedAccounts(false)
                                .setServerClientId(clientId)
                                .setAutoSelectEnabled(false)
                                .build(),
                        )
                        .build(),
                ).credential,
            )
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            try {
                parseCredential(
                    credentialManager.getCredential(
                        context = activity,
                        request = GetCredentialRequest.Builder()
                            .addCredentialOption(
                                GetSignInWithGoogleOption.Builder(clientId).build(),
                            )
                            .build(),
                    ).credential,
                )
            } catch (_: GetCredentialCancellationException) {
                GoogleSignInOutcome.Cancelled
            } catch (_: NoCredentialException) {
                GoogleSignInOutcome.Failure(ErrorCodes.GOOGLE_NO_ACCOUNT)
            } catch (e: GoogleIdTokenParsingException) {
                GoogleSignInOutcome.Failure(e.message ?: ErrorCodes.GOOGLE_TOKEN_PARSE)
            } catch (e: GetCredentialException) {
                GoogleSignInOutcome.Failure(e.message ?: ErrorCodes.GOOGLE_SIGN_IN_FAILED)
            } catch (e: Exception) {
                GoogleSignInOutcome.Failure(e.message ?: ErrorCodes.GOOGLE_SIGN_IN_FAILED)
            }
        } catch (e: GoogleIdTokenParsingException) {
            GoogleSignInOutcome.Failure(e.message ?: ErrorCodes.GOOGLE_TOKEN_PARSE)
        } catch (e: GetCredentialException) {
            GoogleSignInOutcome.Failure(e.message ?: ErrorCodes.GOOGLE_SIGN_IN_FAILED)
        } catch (e: Exception) {
            GoogleSignInOutcome.Failure(e.message ?: ErrorCodes.GOOGLE_SIGN_IN_FAILED)
        }
    }

    private fun parseCredential(credential: Credential): GoogleSignInOutcome {
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleSignInOutcome.Failure(ErrorCodes.GOOGLE_UNSUPPORTED_CREDENTIAL)
        }
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        val email = google.id.trim()
        if (email.isBlank()) {
            return GoogleSignInOutcome.Failure(ErrorCodes.GOOGLE_EMAIL_MISSING)
        }
        val name = google.displayName
            ?.trim()
            .orEmpty()
            .ifBlank {
                listOfNotNull(google.givenName, google.familyName)
                    .joinToString(" ")
                    .trim()
            }
            .ifBlank { email.substringBefore("@") }
        return GoogleSignInOutcome.Success(
            GoogleSignInResult(
                idToken = google.idToken,
                email = email,
                displayName = name,
                phoneNumber = google.phoneNumber.orEmpty(),
                profilePictureUrl = google.profilePictureUri?.toString(),
            ),
        )
    }
}
