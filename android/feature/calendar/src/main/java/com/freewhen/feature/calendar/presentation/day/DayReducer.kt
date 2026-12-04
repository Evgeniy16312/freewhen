package com.freewhen.feature.calendar.presentation.day

import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.ui.mvi.Reducer
import com.freewhen.ui.mvi.StatusState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DayReducer @Inject constructor() : Reducer<DayAction, DayState> {
    override fun invoke(
        action: DayAction,
        state: DayState,
    ): DayState =
        when (action) {
            is DayAction.SetHeader -> state.copy(
                date = action.date,
                title = action.title,
                isViewer = action.isViewer,
                friendName = action.friendName,
                grant = action.grant,
            )
            is DayAction.SetLoading ->
                if (state.slots.isNotEmpty() || state.dayNote.isNotBlank()) {
                    state
                } else {
                    state.copy(status = StatusState.Loading)
                }
            is DayAction.SetRefreshing -> state.copy(isRefreshing = action.refreshing)
            is DayAction.SetNote -> state.copy(dayNote = action.note)
            is DayAction.SetSlots -> state.copy(
                slots = action.slots,
                dayCommentCount = action.dayCommentCount,
                status = StatusState.Success(Unit),
                errorMessage = "",
            )
            is DayAction.SetError -> state.copy(
                status = StatusState.Error(action.message),
                isRefreshing = false,
                errorMessage = action.message,
                errorEpoch = if (action.message.isBlank()) state.errorEpoch else state.errorEpoch + 1,
            )
            DayAction.ShowCreateSheet -> state.copy(
                showCreateSheet = true,
                editingSlotId = null,
                draftOccupancy = EventOccupancy.FREE,
                draftStartHour = "19",
                draftStartMinute = "00",
                draftEndHour = "21",
                draftEndMinute = "00",
                draftTitle = "",
                draftNote = "",
                draftVisibility = SlotVisibility.FRIENDS,
            )
            is DayAction.ShowEditSheet -> state.copy(
                showCreateSheet = true,
                editingSlotId = action.slot.id,
                draftOccupancy = action.slot.occupancy,
                draftStartHour = action.slot.startHour,
                draftStartMinute = action.slot.startMinute,
                draftEndHour = action.slot.endHour,
                draftEndMinute = action.slot.endMinute,
                draftTitle = action.slot.editTitle,
                draftNote = action.slot.note,
                draftVisibility = action.slot.visibility,
            )
            DayAction.HideSheet -> state.copy(
                showCreateSheet = false,
                editingSlotId = null,
            )
            is DayAction.SetDraftOccupancy -> state.copy(draftOccupancy = action.occupancy)
            is DayAction.SetDraftVisibility -> state.copy(draftVisibility = action.visibility)
            is DayAction.SetDraftStartHour -> state.copy(draftStartHour = action.value)
            is DayAction.SetDraftStartMinute -> state.copy(draftStartMinute = action.value)
            is DayAction.SetDraftEndHour -> state.copy(draftEndHour = action.value)
            is DayAction.SetDraftEndMinute -> state.copy(draftEndMinute = action.value)
            is DayAction.SetDraftTitle -> state.copy(draftTitle = action.value)
            is DayAction.SetDraftNote -> state.copy(draftNote = action.value)
        }
}
