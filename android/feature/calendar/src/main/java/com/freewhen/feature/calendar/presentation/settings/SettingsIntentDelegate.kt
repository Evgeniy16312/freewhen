package com.freewhen.feature.calendar.presentation.settings

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.auth.usecase.DeleteAccountUseCase
import com.freewhen.domain.auth.usecase.GetSessionUseCase
import com.freewhen.domain.auth.usecase.UpdateDisplayNameUseCase
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.usecase.ObserveDayEventsParams
import com.freewhen.domain.calendar.usecase.ObserveDayEventsUseCase
import com.freewhen.domain.calendar.usecase.ObserveNotificationsUseCase
import com.freewhen.domain.friends.usecase.ObserveFriendsUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class SettingsIntentDelegate @Inject constructor(
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val getSessionUseCase: GetSessionUseCase,
    private val updateDisplayNameUseCase: UpdateDisplayNameUseCase,
    private val observeFriendsUseCase: ObserveFriendsUseCase,
    private val observeDayEventsUseCase: ObserveDayEventsUseCase,
    private val observeNotificationsUseCase: ObserveNotificationsUseCase,
    @ApplicationContext private val context: Context,
) : IntentDelegate<SettingsAction, SettingsEffect>() {

    fun load(versionName: String) {
        onAction(SettingsAction.SetVersion(versionName))
        launchRequest(REQUEST_SESSION, RequestStrategy.CANCEL_PREVIOUS) {
            getSessionUseCase().collectEither(
                onLeft = { /* ignore — профиль без аккаунта */ },
                onRight = { session ->
                    if (session == null) return@collectEither
                    val name = when {
                        session.isGuest -> context.getString(R.string.settings_account_guest)
                        session.displayName.isNotBlank() -> session.displayName
                        else -> session.email.substringBefore("@")
                    }
                    onAction(
                        SettingsAction.SetProfile(
                            displayName = name,
                            email = session.email,
                            isGuest = session.isGuest,
                        ),
                    )
                },
            )
        }
        launchRequest(REQUEST_STATS, RequestStrategy.CANCEL_PREVIOUS) {
            val friendsFlow = observeFriendsUseCase().map { either ->
                either.rightOrNull()?.count { it.grant != FriendGrant.NONE } ?: 0
            }
            val freeFlow = observeDayEventsUseCase(ObserveDayEventsParams(LocalDate.now())).map { either ->
                either.rightOrNull()?.count { it.occupancy == EventOccupancy.FREE } ?: 0
            }
            val requestsFlow = observeNotificationsUseCase().map { either ->
                either.rightOrNull()?.count { !it.isRead } ?: 0
            }
            combine(friendsFlow, freeFlow, requestsFlow) { friends, free, requests ->
                Triple(friends, free, requests)
            }.collect { (friends, free, requests) ->
                onAction(
                    SettingsAction.SetStats(
                        friendsCount = friends,
                        freeTodayCount = free,
                        requestsCount = requests,
                    ),
                )
            }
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
                onLeft = { onAction(SettingsAction.SetError(mapDeleteError(it))) },
                onRight = { onEffect(SettingsEffect.NavigateToAuth) },
            )
        }
    }

    fun openEdit() = onAction(SettingsAction.ShowEditProfile)

    fun dismissEdit() = onAction(SettingsAction.HideEditProfile)

    fun setEditName(value: String) = onAction(SettingsAction.SetEditNameDraft(value))

    fun saveEdit(draft: String) {
        launchRequest(REQUEST_EDIT, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(SettingsAction.SetSavingProfile)
            updateDisplayNameUseCase(draft).collectEither(
                onLeft = { onAction(SettingsAction.SetError(mapEditError(it))) },
                onRight = {
                    onAction(SettingsAction.HideEditProfile)
                },
            )
        }
    }

    private fun mapDeleteError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.settings_delete_error)
            else -> context.getString(R.string.settings_delete_error)
        }

    private fun mapEditError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.profile_edit_error)
            else -> context.getString(R.string.profile_edit_error)
        }

    private companion object {
        const val REQUEST_DELETE = "settings_delete"
        const val REQUEST_SESSION = "settings_session"
        const val REQUEST_STATS = "settings_stats"
        const val REQUEST_EDIT = "settings_edit"
    }
}
