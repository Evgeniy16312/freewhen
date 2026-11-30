package com.freewhen.feature.calendar.presentation.thread

import androidx.lifecycle.SavedStateHandle
import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ThreadViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    delegate: ThreadIntentDelegate,
    reducer: ThreadReducer,
) : MviViewModel<ThreadState, ThreadAction, ThreadIntent, ThreadEffect, ThreadIntentDelegate>(
    initState = ThreadState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        val dateIso = savedStateHandle.get<String>("date")
        val slotId = savedStateHandle.get<String>("slotId")
        when {
            dateIso != null -> delegate.loadDay(LocalDate.parse(dateIso))
            slotId != null -> delegate.loadSlot(slotId)
            else -> error("Thread route requires date or slotId")
        }
    }

    override fun handleIntent(intent: ThreadIntent) {
        when (intent) {
            is ThreadIntent.OnDraftChanged -> delegate.onDraftChanged(intent.value)
            ThreadIntent.OnSend -> delegate.send(viewState.draft)
            ThreadIntent.OnBack -> delegate.back()
            is ThreadIntent.OnConfirmProposal -> delegate.confirmProposal(intent.proposalId)
            is ThreadIntent.OnDeclineProposal -> delegate.declineProposal(intent.proposalId)
            ThreadIntent.OnJoinMeeting -> delegate.joinMeeting()
        }
    }
}
