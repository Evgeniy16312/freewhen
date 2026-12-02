package com.freewhen.feature.calendar.presentation.settings

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.auth.usecase.DeleteAccountUseCase
import com.freewhen.domain.auth.usecase.GetSessionUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class SettingsIntentDelegate @Inject constructor(
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val getSessionUseCase: GetSessionUseCase,
    @ApplicationContext private val context: Context,
) : IntentDelegate<SettingsAction, SettingsEffect>() {

    fun load(versionName: String) {
        onAction(SettingsAction.SetVersion(versionName))
        launchRequest(REQUEST_SESSION, RequestStrategy.CANCEL_PREVIOUS) {
            getSessionUseCase().collectEither(
                onLeft = { /* ignore — просто не показываем аккаунт */ },
                onRight = { session ->
                    val label = when {
                        session == null -> ""
                        session.isGuest -> context.getString(R.string.settings_account_guest)
                        else -> session.email.ifBlank { session.displayName }
                    }
                    onAction(SettingsAction.SetAccountLabel(label))
                },
            )
        }
    }

    fun openPrivacy() {
        onEffect(SettingsEffect.OpenUrl(PrivacyUrls.POLICY))
    }

    fun askDelete() = onAction(SettingsAction.ShowDeleteConfirm)

    fun dismissDelete() = onAction(SettingsAction.HideDeleteConfirm)

    fun confirmDelete() {
        launchRequest(REQUEST_DELETE, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(SettingsAction.SetDeleting)
            deleteAccountUseCase().collectEither(
                onLeft = { onAction(SettingsAction.SetError(mapError(it))) },
                onRight = { onEffect(SettingsEffect.NavigateToAuth) },
            )
        }
    }

    private fun mapError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.settings_delete_error)
            else -> context.getString(R.string.settings_delete_error)
        }

    private companion object {
        const val REQUEST_DELETE = "settings_delete"
        const val REQUEST_SESSION = "settings_session"
    }
}
