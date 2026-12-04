package com.freewhen.feature.calendar.presentation.friends

import android.content.Context
import com.freewhen.core.common.ErrorMessageResolver
import android.os.SystemClock
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.friends.repository.DeviceContactsRepository
import com.freewhen.domain.friends.usecase.ObserveFriendsUseCase
import com.freewhen.domain.friends.usecase.SyncContactsUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.mapper.FriendTodayHintMapper
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class FriendsIntentDelegate @Inject constructor(
    private val observeFriendsUseCase: ObserveFriendsUseCase,
    private val syncContactsUseCase: SyncContactsUseCase,
    private val deviceContactsRepository: DeviceContactsRepository,
    @ApplicationContext private val context: Context,
) : IntentDelegate<FriendsAction, FriendsEffect>() {
    private val errorMessages = ErrorMessageResolver(context)


    fun load() {
        launchRequest(REQUEST_OBSERVE, RequestStrategy.CANCEL_PREVIOUS) {
            observeFriendsUseCase().collectEither(
                onStart = { onAction(FriendsAction.SetLoading) },
                onLeft = { onAction(FriendsAction.SetError(mapError(it))) },
                onRight = { friends ->
                    onAction(
                        FriendsAction.SetFriends(
                            friends.map { friend ->
                                FriendUiModel(
                                    id = friend.id,
                                    name = friend.displayName,
                                    todayHint = FriendTodayHintMapper.localize(
                                        context,
                                        friend.todayHint,
                                    ),
                                    grant = friend.grant,
                                )
                            },
                        ),
                    )
                },
            )
        }
        if (deviceContactsRepository.hasReadPermission()) {
            // Quiet background sync on open — no forced shimmer.
            syncDeviceContacts(minVisibleMs = 0L)
        }
    }

    fun onSyncClick() {
        when {
            !deviceContactsRepository.hasReadPermission() ->
                onAction(FriendsAction.SetContactsRationale(visible = true))
            !deviceContactsRepository.hasPhoneNumberPermission() ->
                // Contacts ok, but need SIM line number for mutual match by GSM.
                onEffect(FriendsEffect.RequestContactsPermission)
            else -> syncDeviceContacts(minVisibleMs = MIN_SYNC_SHIMMER_MS)
        }
    }

    fun confirmContactsRationale() {
        onAction(FriendsAction.SetContactsRationale(visible = false))
        onEffect(FriendsEffect.RequestContactsPermission)
    }

    fun dismissContactsRationale() {
        onAction(FriendsAction.SetContactsRationale(visible = false))
    }

    fun onContactsPermissionGranted() {
        syncDeviceContacts(minVisibleMs = MIN_SYNC_SHIMMER_MS)
    }

    fun onContactsPermissionDenied(permanentlyDenied: Boolean) {
        val message = if (permanentlyDenied) {
            context.getString(R.string.friends_contacts_permission_permanently_denied)
        } else {
            context.getString(R.string.friends_contacts_permission_denied)
        }
        onAction(FriendsAction.SetError(message))
    }

    fun openFriend(friend: FriendUiModel) {
        if (friend.grant == FriendGrant.NONE) {
            inviteFriend(friend)
            return
        }
        onEffect(
            FriendsEffect.OpenFriendCalendar(
                friendId = friend.id,
                friendName = friend.name,
                grant = friend.grant,
            ),
        )
    }

    fun inviteFriend(friend: FriendUiModel) {
        val name = friend.name.trim()
        val nameSuffix = if (name.isBlank()) {
            ""
        } else {
            context.getString(R.string.friends_invite_name_suffix, name)
        }
        val text = context.getString(
            R.string.friends_invite_message,
            nameSuffix,
            context.getString(R.string.friends_invite_channel_url),
        )
        onEffect(
            FriendsEffect.ShareInvite(
                text = text,
                chooserTitle = context.getString(R.string.friends_invite_share_title),
            ),
        )
    }

    fun setQuery(query: String) {
        onAction(FriendsAction.SetQuery(query))
    }

    fun openCommonWindow(preselectFriendId: String = "") {
        onEffect(FriendsEffect.OpenCommonWindow(preselectFriendId = preselectFriendId))
    }

    fun openCommonWindowWithFriend(friend: FriendUiModel) {
        if (friend.grant == FriendGrant.NONE) {
            inviteFriend(friend)
            return
        }
        openCommonWindow(preselectFriendId = friend.id)
    }

    private fun syncDeviceContacts(minVisibleMs: Long) {
        launchRequest(REQUEST_SYNC, RequestStrategy.IGNORE_IF_RUNNING) {
            val showShimmer = minVisibleMs > 0L
            if (showShimmer) {
                onAction(FriendsAction.SetSyncing(true))
            }
            val startedAt = SystemClock.elapsedRealtime()
            try {
                syncContactsUseCase().collectEither(
                    onLeft = { error ->
                        awaitMinVisible(startedAt, minVisibleMs)
                        onAction(FriendsAction.SetError(mapError(error)))
                        if (showShimmer) {
                            onAction(FriendsAction.SetSyncing(false))
                        }
                    },
                    onRight = { friends ->
                        awaitMinVisible(startedAt, minVisibleMs)
                        onAction(
                            FriendsAction.SetFriends(
                                friends.map { friend ->
                                    FriendUiModel(
                                        id = friend.id,
                                        name = friend.displayName,
                                        todayHint = FriendTodayHintMapper.localize(
                                            context,
                                            friend.todayHint,
                                        ),
                                        grant = friend.grant,
                                    )
                                },
                            ),
                        )
                        if (showShimmer) {
                            onAction(FriendsAction.SetSyncing(false))
                        }
                    },
                )
            } catch (cancelled: CancellationException) {
                if (showShimmer) {
                    onAction(FriendsAction.SetSyncing(false))
                }
                throw cancelled
            }
        }
    }

    private suspend fun awaitMinVisible(startedAt: Long, minVisibleMs: Long) {
        if (minVisibleMs <= 0L) return
        val remaining = minVisibleMs - (SystemClock.elapsedRealtime() - startedAt)
        if (remaining > 0L) {
            delay(remaining)
        }
    }

    private fun mapError(error: BaseError): String =
        errorMessages.resolve(error, R.string.friends_load_error)

    private companion object {
        const val REQUEST_OBSERVE = "friends_observe"
        const val REQUEST_SYNC = "friends_sync"
        const val MIN_SYNC_SHIMMER_MS = 1_000L
    }
}
