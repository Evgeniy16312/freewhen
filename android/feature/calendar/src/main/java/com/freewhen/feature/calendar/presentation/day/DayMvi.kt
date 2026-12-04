package com.freewhen.feature.calendar.presentation.day

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.feature.calendar.presentation.model.SlotUiModel
import com.freewhen.ui.mvi.MviAction
import com.freewhen.ui.mvi.MviEffect
import com.freewhen.ui.mvi.MviIntent
import com.freewhen.ui.mvi.MviState
import com.freewhen.ui.mvi.StatusState
import java.time.LocalDate

@Immutable
data class DayState(
    val date: LocalDate = LocalDate.now(),
    val title: String = "",
    val isViewer: Boolean = false,
    val friendName: String? = null,
    val grant: FriendGrant = FriendGrant.FULL,
    val dayNote: String = "",
    val slots: List<SlotUiModel> = emptyList(),
    val dayCommentCount: Int = 0,
    val showCreateSheet: Boolean = false,
    val editingSlotId: String? = null,
    val draftOccupancy: EventOccupancy = EventOccupancy.FREE,
    val draftStartHour: String = "19",
    val draftStartMinute: String = "00",
    val draftEndHour: String = "21",
    val draftEndMinute: String = "00",
    val draftTitle: String = "",
    val draftNote: String = "",
    val draftVisibility: SlotVisibility = SlotVisibility.FRIENDS,
    val status: StatusState<Unit> = StatusState.Idle,
    val isRefreshing: Boolean = false,
    val errorMessage: String = "",
    val errorEpoch: Int = 0,
) : MviState {
    val isEditing: Boolean get() = editingSlotId != null
}

@Stable
sealed interface DayIntent : MviIntent {
    data class OnNoteChanged(val value: String) : DayIntent
    data object OnSaveNote : DayIntent
    data object OnAddSlotClick : DayIntent
    data class OnEditSlot(val slot: SlotUiModel) : DayIntent
    data object OnDismissSheet : DayIntent
    data class OnDraftOccupancy(val occupancy: EventOccupancy) : DayIntent
    data class OnDraftVisibility(val visibility: SlotVisibility) : DayIntent
    data class OnDraftStartHour(val value: String) : DayIntent
    data class OnDraftStartMinute(val value: String) : DayIntent
    data class OnDraftEndHour(val value: String) : DayIntent
    data class OnDraftEndMinute(val value: String) : DayIntent
    data class OnDraftTitle(val value: String) : DayIntent
    data class OnDraftNote(val value: String) : DayIntent
    data object OnSaveSlot : DayIntent
    data class OnDeleteSlot(val slotId: String) : DayIntent
    data class OnOpenSlotThread(val slotId: String, val canComment: Boolean) : DayIntent
    data object OnOpenDayThread : DayIntent
    data object OnRefresh : DayIntent
    data object OnResumeRefresh : DayIntent
    data object OnBack : DayIntent
}

@Stable
sealed interface DayAction : MviAction {
    data class SetHeader(
        val date: LocalDate,
        val title: String,
        val isViewer: Boolean,
        val friendName: String?,
        val grant: FriendGrant = FriendGrant.FULL,
    ) : DayAction

    data object SetLoading : DayAction
    data class SetRefreshing(val refreshing: Boolean) : DayAction
    data class SetNote(val note: String) : DayAction
    data class SetSlots(val slots: List<SlotUiModel>, val dayCommentCount: Int) : DayAction
    data class SetError(val message: String) : DayAction
    data object ShowCreateSheet : DayAction
    data class ShowEditSheet(val slot: SlotUiModel) : DayAction
    data object HideSheet : DayAction
    data class SetDraftOccupancy(val occupancy: EventOccupancy) : DayAction
    data class SetDraftVisibility(val visibility: SlotVisibility) : DayAction
    data class SetDraftStartHour(val value: String) : DayAction
    data class SetDraftStartMinute(val value: String) : DayAction
    data class SetDraftEndHour(val value: String) : DayAction
    data class SetDraftEndMinute(val value: String) : DayAction
    data class SetDraftTitle(val value: String) : DayAction
    data class SetDraftNote(val value: String) : DayAction
}

@Stable
sealed interface DayEffect : MviEffect {
    data object NavigateBack : DayEffect
    data class OpenSlotThread(val slotId: String) : DayEffect
    data class OpenDayThread(val date: LocalDate) : DayEffect
}
