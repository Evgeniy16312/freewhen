package com.freewhen.feature.calendar.presentation.settings

import android.content.Context
import com.freewhen.core.common.ErrorMessageResolver
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.Either
import com.freewhen.core.either.collectEither
import com.freewhen.domain.auth.model.RuPhoneNumber
import com.freewhen.domain.auth.usecase.ClearAvatarUseCase
import com.freewhen.domain.auth.usecase.DeleteAccountUseCase
import com.freewhen.domain.auth.usecase.GetSessionUseCase
import com.freewhen.domain.auth.usecase.LogoutUseCase
import com.freewhen.domain.auth.usecase.UpdateAvatarUseCase
import com.freewhen.domain.auth.usecase.UpdateDisplayNameUseCase
import com.freewhen.domain.auth.usecase.UpdatePhoneUseCase
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.usecase.ObserveEventsBetweenParams
import com.freewhen.domain.calendar.usecase.ObserveEventsBetweenUseCase
import com.freewhen.domain.calendar.usecase.SyncDeviceBusyUseCase
import com.freewhen.domain.friends.usecase.ObserveFriendsUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SettingsIntentDelegate @Inject constructor(
    private val logoutUseCase: LogoutUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val getSessionUseCase: GetSessionUseCase,
    private val updateDisplayNameUseCase: UpdateDisplayNameUseCase,
    private val updatePhoneUseCase: UpdatePhoneUseCase,
    private val updateAvatarUseCase: UpdateAvatarUseCase,
    private val clearAvatarUseCase: ClearAvatarUseCase,
    private val observeFriendsUseCase: ObserveFriendsUseCase,
    private val observeEventsBetweenUseCase: ObserveEventsBetweenUseCase,
    private val syncDeviceBusyUseCase: SyncDeviceBusyUseCase,
    @ApplicationContext private val context: Context,
) : IntentDelegate<SettingsAction, SettingsEffect>() {
    private val errorMessages = ErrorMessageResolver(context)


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
                            avatarPath = session.avatarPath,
                            hasPhoneHash = session.hasPhoneHash,
                            localPhoneDigits = session.localPhoneDigits,
                        ),
                    )
                },
            )
        }
        launchRequest(REQUEST_STATS, RequestStrategy.CANCEL_PREVIOUS) {
            val friendsFlow = observeFriendsUseCase().map { either ->
                either.rightOrNull()?.count { it.grant != FriendGrant.NONE } ?: 0
            }
            val today = LocalDate.now()
            val weekStatsFlow = observeEventsBetweenUseCase(
                ObserveEventsBetweenParams(
                    fromInclusive = today,
                    toInclusive = today.plusDays(6),
                ),
            ).map { either ->
                val events = either.rightOrNull().orEmpty()
                val free = events.count { it.occupancy == EventOccupancy.FREE }
                val busy = events.count {
                    it.occupancy == EventOccupancy.BUSY || it.occupancy == EventOccupancy.MEETING
                }
                free to busy
            }
            combine(friendsFlow, weekStatsFlow) { friends, dayStats ->
                Triple(friends, dayStats.first, dayStats.second)
            }.collect { (friends, free, busy) ->
                onAction(
                    SettingsAction.SetStats(
                        friendsCount = friends,
                        freeTodayCount = free,
                        busyTodayCount = busy,
                    ),
                )
            }
        }
        launchRequest(REQUEST_BUSY_PREF, RequestStrategy.CANCEL_PREVIOUS) {
            var permissionWarned = false
            syncDeviceBusyUseCase.observeEnabled().collect { enabled ->
                onAction(SettingsAction.SetDeviceBusySyncEnabled(enabled))
                // Enabled but permission revoked in system settings — nudge once.
                if (enabled && !syncDeviceBusyUseCase.hasPermission()) {
                    if (!permissionWarned) {
                        permissionWarned = true
                        onAction(
                            SettingsAction.SetError(
                                context.getString(R.string.settings_busy_sync_permission_denied),
                            ),
                        )
                    }
                } else {
                    permissionWarned = false
                }
            }
        }
    }

    fun toggleDeviceBusySync(currentlyEnabled: Boolean) {
        if (currentlyEnabled) {
            launchRequest(REQUEST_BUSY_SYNC, RequestStrategy.IGNORE_IF_RUNNING) {
                onAction(SettingsAction.SetDeviceBusySyncing(true))
                when (val result = syncDeviceBusyUseCase.disableAndClear()) {
                    is Either.Left -> onAction(SettingsAction.SetError(mapBusyError(result.value)))
                    is Either.Right -> {
                        onAction(SettingsAction.SetDeviceBusySyncEnabled(false))
                        onAction(SettingsAction.SetDeviceBusySyncing(false))
                        onAction(SettingsAction.ClearStatus)
                    }
                }
            }
            return
        }
        if (!syncDeviceBusyUseCase.hasPermission()) {
            onEffect(SettingsEffect.RequestCalendarPermission)
            return
        }
        enableAndSyncBusy()
    }

    fun onCalendarPermissionGranted() = enableAndSyncBusy()

    fun onCalendarPermissionDenied() {
        onAction(
            SettingsAction.SetError(
                context.getString(R.string.settings_busy_sync_permission_denied),
            ),
        )
    }

    fun syncDeviceBusyNow() {
        if (!syncDeviceBusyUseCase.hasPermission()) {
            onEffect(SettingsEffect.RequestCalendarPermission)
            return
        }
        launchRequest(REQUEST_BUSY_SYNC, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(SettingsAction.SetDeviceBusySyncing(true))
            when (val result = syncDeviceBusyUseCase.syncNow()) {
                is Either.Left -> onAction(SettingsAction.SetError(mapBusyError(result.value)))
                is Either.Right -> {
                    onAction(SettingsAction.SetDeviceBusySyncing(false))
                    onAction(SettingsAction.ClearStatus)
                }
            }
        }
    }

    private fun enableAndSyncBusy() {
        launchRequest(REQUEST_BUSY_SYNC, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(SettingsAction.SetDeviceBusySyncing(true))
            when (val result = syncDeviceBusyUseCase.enableAndSync()) {
                is Either.Left -> {
                    onAction(SettingsAction.SetDeviceBusySyncEnabled(false))
                    onAction(SettingsAction.SetError(mapBusyError(result.value)))
                }
                is Either.Right -> {
                    onAction(SettingsAction.SetDeviceBusySyncEnabled(true))
                    onAction(SettingsAction.SetDeviceBusySyncing(false))
                    onAction(SettingsAction.ClearStatus)
                }
            }
        }
    }

    fun openPrivacy() {
        onEffect(SettingsEffect.OpenUrl(PrivacyUrls.POLICY))
    }

    fun askLogout() = onAction(SettingsAction.ShowLogoutConfirm)

    fun dismissLogout() = onAction(SettingsAction.HideLogoutConfirm)

    fun confirmLogout() {
        launchRequest(REQUEST_LOGOUT, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(SettingsAction.SetLoggingOut)
            logoutUseCase().collectEither(
                onLeft = { onAction(SettingsAction.SetError(mapLogoutError(it))) },
                onRight = { onEffect(SettingsEffect.NavigateToAuth) },
            )
        }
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

    fun setEditPhone(value: String) =
        onAction(SettingsAction.SetEditPhoneDraft(RuPhoneNumber.nationalDigits(value)))

    fun saveEdit(nameDraft: String, phoneDraft: String) {
        launchRequest(REQUEST_EDIT, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(SettingsAction.SetSavingProfile)
            val phoneDigits = RuPhoneNumber.nationalDigits(phoneDraft)
            if (phoneDigits.isNotEmpty() && phoneDigits.length != 10) {
                onAction(
                    SettingsAction.SetError(
                        context.getString(R.string.profile_phone_error),
                    ),
                )
                return@launchRequest
            }
            when (val nameResult = updateDisplayNameUseCase(nameDraft).first()) {
                is Either.Left -> {
                    onAction(SettingsAction.SetError(mapEditError(nameResult.value)))
                    return@launchRequest
                }
                is Either.Right -> Unit
            }
            if (phoneDigits.length == 10) {
                when (val phoneResult = updatePhoneUseCase(phoneDigits).first()) {
                    is Either.Left -> {
                        onAction(SettingsAction.SetError(mapEditError(phoneResult.value)))
                        return@launchRequest
                    }
                    is Either.Right -> Unit
                }
            }
            onAction(SettingsAction.HideEditProfile)
        }
    }

    fun saveAvatar(sourceUri: String) {
        launchRequest(REQUEST_AVATAR, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(SettingsAction.SetSavingProfile)
            updateAvatarUseCase(sourceUri).collectEither(
                onLeft = { onAction(SettingsAction.SetError(mapAvatarError(it))) },
                onRight = { onAction(SettingsAction.ClearStatus) },
            )
        }
    }

    fun clearAvatar() {
        launchRequest(REQUEST_AVATAR, RequestStrategy.IGNORE_IF_RUNNING) {
            clearAvatarUseCase().collectEither(
                onLeft = { onAction(SettingsAction.SetError(mapAvatarError(it))) },
                onRight = { onAction(SettingsAction.ClearStatus) },
            )
        }
    }

    private fun mapLogoutError(error: BaseError): String =
        errorMessages.resolve(error, R.string.settings_logout_error)

    private fun mapDeleteError(error: BaseError): String =
        errorMessages.resolve(error, R.string.settings_delete_error)

    private fun mapEditError(error: BaseError): String =
        errorMessages.resolve(error, R.string.profile_edit_error)

    private fun mapAvatarError(error: BaseError): String =
        errorMessages.resolve(error, R.string.profile_avatar_error)

    private fun mapBusyError(error: BaseError): String =
        errorMessages.resolve(error, R.string.settings_busy_sync_error)

    private companion object {
        const val REQUEST_LOGOUT = "settings_logout"
        const val REQUEST_DELETE = "settings_delete"
        const val REQUEST_SESSION = "settings_session"
        const val REQUEST_STATS = "settings_stats"
        const val REQUEST_EDIT = "settings_edit"
        const val REQUEST_AVATAR = "settings_avatar"
        const val REQUEST_BUSY_PREF = "settings_busy_pref"
        const val REQUEST_BUSY_SYNC = "settings_busy_sync"
    }
}
