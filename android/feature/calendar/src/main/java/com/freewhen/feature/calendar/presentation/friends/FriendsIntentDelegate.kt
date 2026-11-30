package com.freewhen.feature.calendar.presentation.friends

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.friends.usecase.ObserveFriendsUseCase
import com.freewhen.domain.friends.usecase.SyncContactsUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class FriendsIntentDelegate @Inject constructor(
    private val observeFriendsUseCase: ObserveFriendsUseCase,
    private val syncContactsUseCase: SyncContactsUseCase,
    @ApplicationContext private val context: Context,
) : IntentDelegate<FriendsAction, FriendsEffect>() {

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
                                    todayHint = friend.todayHint,
                                    grant = friend.grant,
                                )
                            },
                        ),
                    )
                },
            )
        }
    }

    fun syncDemoContacts() {
        launchRequest(REQUEST_SYNC, RequestStrategy.IGNORE_IF_RUNNING) {
            // Демо-номера совпадают с FriendsSeedData; сырые номера не уходят на сервер.
            syncContactsUseCase(
                listOf(
                    "+79001112233",
                    "+79005556677",
                    "+79008889900",
                    "+79990001122",
                ),
            ).collectEither(
                onStart = { onAction(FriendsAction.SetLoading) },
                onLeft = { onAction(FriendsAction.SetError(mapError(it))) },
                onRight = { friends ->
                    onAction(
                        FriendsAction.SetFriends(
                            friends.map { friend ->
                                FriendUiModel(
                                    id = friend.id,
                                    name = friend.displayName,
                                    todayHint = friend.todayHint,
                                    grant = friend.grant,
                                )
                            },
                        ),
                    )
                },
            )
        }
    }

    fun openFriend(friend: FriendUiModel) {
        onEffect(
            FriendsEffect.OpenFriendCalendar(
                friendId = friend.id,
                friendName = friend.name,
                grant = friend.grant,
            ),
        )
    }

    private fun mapError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.friends_load_error)
            else -> context.getString(R.string.friends_load_error)
        }

    private companion object {
        const val REQUEST_OBSERVE = "friends_observe"
        const val REQUEST_SYNC = "friends_sync"
    }
}
