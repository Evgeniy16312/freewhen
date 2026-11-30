package com.freewhen.feature.calendar.presentation.day

import androidx.lifecycle.SavedStateHandle
import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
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
        delegate.load(LocalDate.parse(dateIso))
    }

    override fun handleIntent(intent: DayIntent) {
        when (intent) {
            is DayIntent.OnNoteChanged -> delegate.onNoteChanged(intent.value)
            DayIntent.OnSaveNote -> delegate.saveNote(viewState.dayNote)
            DayIntent.OnAddSlotClick -> delegate.showSheet()
            DayIntent.OnDismissSheet -> delegate.hideSheet()
            is DayIntent.OnDraftOccupancy -> delegate.setOccupancy(intent.occupancy)
            is DayIntent.OnDraftStartHour -> delegate.setStartHour(intent.value)
            is DayIntent.OnDraftStartMinute -> delegate.setStartMinute(intent.value)
            is DayIntent.OnDraftEndHour -> delegate.setEndHour(intent.value)
            is DayIntent.OnDraftEndMinute -> delegate.setEndMinute(intent.value)
            is DayIntent.OnDraftTitle -> delegate.setTitle(intent.value)
            is DayIntent.OnDraftNote -> delegate.setDraftNote(intent.value)
            DayIntent.OnSaveSlot -> delegate.saveSlot(viewState)
            is DayIntent.OnDeleteSlot -> delegate.deleteSlot(intent.slotId)
            is DayIntent.OnOpenSlotThread -> delegate.openSlotThread(intent.slotId)
            DayIntent.OnOpenDayThread -> delegate.openDayThread()
            DayIntent.OnBack -> delegate.back()
        }
    }
}
