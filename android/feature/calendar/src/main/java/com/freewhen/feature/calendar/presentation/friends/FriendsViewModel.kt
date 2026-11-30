package com.freewhen.feature.calendar.presentation.friends

import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class FriendsViewModel @Inject constructor(
    delegate: FriendsIntentDelegate,
    reducer: FriendsReducer,
) : MviViewModel<FriendsState, FriendsAction, FriendsIntent, FriendsEffect, FriendsIntentDelegate>(
    initState = FriendsState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        delegate.load()
    }

    override fun handleIntent(intent: FriendsIntent) {
        when (intent) {
            FriendsIntent.OnSyncClick -> delegate.syncDemoContacts()
            is FriendsIntent.OnFriendClick -> delegate.openFriend(intent.friend)
        }
    }
}
