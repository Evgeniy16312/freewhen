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
            FriendsIntent.OnSyncClick -> delegate.onSyncClick()
            FriendsIntent.OnContactsPermissionGranted ->
                delegate.onContactsPermissionGranted()
            is FriendsIntent.OnContactsPermissionDenied ->
                delegate.onContactsPermissionDenied(permanentlyDenied = intent.permanentlyDenied)
            FriendsIntent.OnConfirmContactsRationale ->
                delegate.confirmContactsRationale()
            FriendsIntent.OnDismissContactsRationale ->
                delegate.dismissContactsRationale()
            is FriendsIntent.OnFriendClick ->
                delegate.openFriend(intent.friend)
            is FriendsIntent.OnInviteClick ->
                delegate.inviteFriend(intent.friend)
            is FriendsIntent.OnQueryChanged ->
                delegate.setQuery(intent.query)
            FriendsIntent.OnCommonWindowClick ->
                delegate.openCommonWindow()
            is FriendsIntent.OnCommonWindowWithFriend ->
                delegate.openCommonWindowWithFriend(intent.friend)
        }
    }
}
