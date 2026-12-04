package com.freewhen.feature.calendar.presentation.day

import androidx.lifecycle.SavedStateHandle
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class DayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    delegate: DayIntentDelegate,
    reducer: DayReducer,
) : MviViewModel<DayState, DayAction, DayIntent, DayEffect, DayIntentDelegate>(
    initState = DayState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        val dateIso = checkNotNull(savedStateHandle.get<String>("date")) {
            "Day route requires date argument"
        }
        val friendId = savedStateHandle.get<String>("friendId")
        val friendNameRaw = savedStateHandle.get<String>("friendName")
        val grantRaw = savedStateHandle.get<String>("grant")
        val friendName = friendNameRaw
            ?.takeIf { it.isNotBlank() }
            ?.let { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
        val grant = runCatching { FriendGrant.valueOf(grantRaw ?: "FULL") }
            .getOrDefault(FriendGrant.FULL)
        delegate.load(
            date = LocalDate.parse(dateIso),
            isViewer = friendId != null,
            friendId = friendId,
            friendName = friendName,
            grant = grant,
        )
    }

    override fun handleIntent(intent: DayIntent) {
        when (intent) {
            is DayIntent.OnNoteChanged -> delegate.onNoteChanged(intent.value)
            DayIntent.OnSaveNote -> delegate.saveNote(viewState.dayNote)
            DayIntent.OnAddSlotClick -> delegate.showSheet()
            is DayIntent.OnEditSlot -> delegate.editSlot(intent.slot)
            DayIntent.OnDismissSheet -> delegate.hideSheet()
            is DayIntent.OnDraftOccupancy -> delegate.setOccupancy(intent.occupancy)
            is DayIntent.OnDraftVisibility -> delegate.setVisibility(intent.visibility)
            is DayIntent.OnDraftStartHour -> delegate.setStartHour(intent.value)
            is DayIntent.OnDraftStartMinute -> delegate.setStartMinute(intent.value)
            is DayIntent.OnDraftEndHour -> delegate.setEndHour(intent.value)
            is DayIntent.OnDraftEndMinute -> delegate.setEndMinute(intent.value)
            is DayIntent.OnDraftTitle -> delegate.setTitle(intent.value)
            is DayIntent.OnDraftNote -> delegate.setDraftNote(intent.value)
            DayIntent.OnSaveSlot -> delegate.saveSlot(viewState)
            is DayIntent.OnDeleteSlot -> delegate.deleteSlot(intent.slotId)
            is DayIntent.OnOpenSlotThread ->
                delegate.openSlotThread(intent.slotId, intent.canComment)
            DayIntent.OnOpenDayThread -> delegate.openDayThread()
            DayIntent.OnRefresh -> delegate.refresh()
            DayIntent.OnResumeRefresh -> delegate.resumeRefresh()
            DayIntent.OnBack -> delegate.back()
        }
    }
}
