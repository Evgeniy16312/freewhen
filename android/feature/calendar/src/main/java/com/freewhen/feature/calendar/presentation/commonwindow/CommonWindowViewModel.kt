package com.freewhen.feature.calendar.presentation.commonwindow

import androidx.lifecycle.SavedStateHandle
import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject

@HiltViewModel
class CommonWindowViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    delegate: CommonWindowIntentDelegate,
    reducer: CommonWindowReducer,
) : MviViewModel<
    CommonWindowState,
    CommonWindowAction,
    CommonWindowIntent,
    CommonWindowEffect,
    CommonWindowIntentDelegate,
>(
    initState = CommonWindowState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        val raw = savedStateHandle.get<String>("preselect").orEmpty()
        val preselect = runCatching {
            URLDecoder.decode(raw, StandardCharsets.UTF_8.name())
        }.getOrDefault(raw)
        delegate.bootstrap(preselect)
    }

    override fun handleIntent(intent: CommonWindowIntent) {
        when (intent) {
            CommonWindowIntent.OnBack -> delegate.back(viewState.step)
            is CommonWindowIntent.OnQueryChanged -> delegate.onQuery(intent.query)
            is CommonWindowIntent.OnToggleFriend -> delegate.toggleFriend(intent.friendId)
            CommonWindowIntent.OnFindClick -> delegate.find(viewState.selectedIds)
            is CommonWindowIntent.OnSelectWindow -> delegate.selectWindow(intent.index)
            CommonWindowIntent.OnProposeClick -> delegate.openProposeSheet()
            CommonWindowIntent.OnProposeDismiss -> delegate.dismissProposeSheet()
            is CommonWindowIntent.OnProposeBodyChanged -> delegate.onProposeBody(intent.value)
            CommonWindowIntent.OnProposeConfirm ->
                delegate.confirmPropose(
                    friendIds = viewState.selectedIds,
                    slot = viewState.selectedWindow,
                    body = viewState.proposeBody,
                )
            CommonWindowIntent.OnOpenThread -> delegate.openThread()
            CommonWindowIntent.OnDoneToFeed -> delegate.openFeed()
        }
    }
}
