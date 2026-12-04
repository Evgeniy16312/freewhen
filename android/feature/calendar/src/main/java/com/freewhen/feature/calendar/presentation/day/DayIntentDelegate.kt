package com.freewhen.feature.calendar.presentation.day

import android.content.Context
import com.freewhen.core.common.ErrorMessageResolver
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.domain.calendar.usecase.CreateEventParams
import com.freewhen.domain.calendar.usecase.CreateEventUseCase
import com.freewhen.domain.calendar.usecase.DeleteEventParams
import com.freewhen.domain.calendar.usecase.DeleteEventUseCase
import com.freewhen.domain.calendar.usecase.ObserveDaySnapshotUseCase
import com.freewhen.domain.calendar.usecase.RefreshCalendarParams
import com.freewhen.domain.calendar.usecase.RefreshCalendarUseCase
import com.freewhen.domain.calendar.usecase.SetDayNoteUseCase
import com.freewhen.domain.calendar.usecase.SyncDeviceBusyUseCase
import com.freewhen.domain.calendar.usecase.UpdateEventParams
import com.freewhen.domain.calendar.usecase.UpdateEventUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.mapper.CalendarUiMappers
import com.freewhen.feature.calendar.presentation.model.SlotUiModel
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

class DayIntentDelegate @Inject constructor(
    private val observeDaySnapshotUseCase: ObserveDaySnapshotUseCase,
    private val refreshCalendarUseCase: RefreshCalendarUseCase,
    private val setDayNoteUseCase: SetDayNoteUseCase,
    private val createEventUseCase: CreateEventUseCase,
    private val updateEventUseCase: UpdateEventUseCase,
    private val deleteEventUseCase: DeleteEventUseCase,
    private val syncDeviceBusyUseCase: SyncDeviceBusyUseCase,
    private val mapper: CalendarUiMappers,
    @ApplicationContext private val context: Context,
) : IntentDelegate<DayAction, DayEffect>() {
    private val errorMessages = ErrorMessageResolver(context)

    private val zone = ZoneId.systemDefault()
    private var currentDate: LocalDate = LocalDate.now()
    private var isViewer: Boolean = false
    private var grant: FriendGrant = FriendGrant.FULL
    private var friendId: String? = null

    fun load(
        date: LocalDate,
        isViewer: Boolean = false,
        friendId: String? = null,
        friendName: String? = null,
        grant: FriendGrant = FriendGrant.FULL,
    ) {
        currentDate = date
        this.isViewer = isViewer
        this.friendId = friendId
        this.grant = grant
        onAction(
            DayAction.SetHeader(
                date = date,
                title = mapper.formatDayTitle(date),
                isViewer = isViewer,
                friendName = friendName,
                grant = grant,
            ),
        )
        launchRequest(
            key = REQUEST_OBSERVE,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            observeDaySnapshotUseCase(
                day = date,
                asViewer = isViewer,
                grant = grant,
                ownerUserId = friendId,
            ).collectEither(
                onStart = { onAction(DayAction.SetLoading) },
                onLeft = { onAction(DayAction.SetError(mapError(it))) },
                onRight = { snapshot ->
                    onAction(DayAction.SetNote(snapshot.note))
                    val slots = snapshot.events.map { event ->
                        mapper.mapSlot(
                            event = event,
                            commentCount = snapshot.commentCountBySlotId[event.id] ?: 0,
                            canComment = snapshot.commentsAllowedBySlotId[event.id] ?: !isViewer,
                            proposal = snapshot.proposalBySlotId[event.id],
                            participantCount = snapshot.participantCountBySlotId[event.id] ?: 0,
                            joinedByMe = snapshot.joinedByMeBySlotId[event.id] == true,
                            asViewer = isViewer,
                        )
                    }
                    onAction(
                        DayAction.SetSlots(
                            slots = slots,
                            dayCommentCount = snapshot.dayCommentCount,
                        ),
                    )
                },
            )
        }
    }

    fun setVisibility(value: SlotVisibility) {
        if (isViewer) return
        onAction(DayAction.SetDraftVisibility(value))
    }

    fun onNoteChanged(value: String) {
        if (isViewer) return
        onAction(DayAction.SetNote(value))
    }

    fun saveNote(note: String) {
        if (isViewer) return
        launchRequest(REQUEST_NOTE, RequestStrategy.IGNORE_IF_RUNNING) {
            setDayNoteUseCase(currentDate, note).collectEither(
                onLeft = { onAction(DayAction.SetError(mapError(it))) },
                onRight = {},
            )
        }
    }

    fun showSheet() {
        if (isViewer) return
        onAction(DayAction.ShowCreateSheet)
    }

    fun editSlot(slot: SlotUiModel) {
        if (isViewer) return
        onAction(DayAction.ShowEditSheet(slot))
    }

    fun hideSheet() = onAction(DayAction.HideSheet)
    fun setOccupancy(value: EventOccupancy) {
        if (isViewer) return
        onAction(DayAction.SetDraftOccupancy(value))
    }

    fun setStartHour(value: String) {
        if (isViewer) return
        onAction(DayAction.SetDraftStartHour(value.filter { it.isDigit() }.take(2)))
    }

    fun setStartMinute(value: String) {
        if (isViewer) return
        onAction(DayAction.SetDraftStartMinute(value.filter { it.isDigit() }.take(2)))
    }

    fun setEndHour(value: String) {
        if (isViewer) return
        onAction(DayAction.SetDraftEndHour(value.filter { it.isDigit() }.take(2)))
    }

    fun setEndMinute(value: String) {
        if (isViewer) return
        onAction(DayAction.SetDraftEndMinute(value.filter { it.isDigit() }.take(2)))
    }

    fun setTitle(value: String) {
        if (isViewer) return
        onAction(DayAction.SetDraftTitle(value))
    }

    fun setDraftNote(value: String) {
        if (isViewer) return
        onAction(DayAction.SetDraftNote(value))
    }

    fun saveSlot(state: DayState) {
        if (isViewer) return
        val startH = state.draftStartHour.toIntOrNull()
        val startM = state.draftStartMinute.toIntOrNull() ?: 0
        val endH = state.draftEndHour.toIntOrNull()
        val endM = state.draftEndMinute.toIntOrNull() ?: 0
        if (startH == null || endH == null || startH !in 0..23 || endH !in 0..23 || startM !in 0..59 || endM !in 0..59) {
            onAction(DayAction.SetError(errorMessages.resolveCode(ErrorCodes.EVENT_TIME_INVALID)))
            return
        }
        val start = currentDate.atTime(LocalTime.of(startH, startM)).atZone(zone).toInstant()
        val end = currentDate.atTime(LocalTime.of(endH, endM)).atZone(zone).toInstant()
        if (!end.isAfter(start)) {
            onAction(DayAction.SetError(errorMessages.resolveCode(ErrorCodes.EVENT_END_BEFORE_START)))
            return
        }
        val note = state.draftNote.ifBlank { null }
        val editingId = state.editingSlotId
        if (editingId != null) {
            // Keep blank title as-is so imported busy can get a real label later;
            // list UI still falls back to «Свободно»/«Занято».
            launchRequest(REQUEST_UPDATE, RequestStrategy.IGNORE_IF_RUNNING) {
                updateEventUseCase(
                    UpdateEventParams(
                        eventId = editingId,
                        startAt = start,
                        endAt = end,
                        occupancy = state.draftOccupancy,
                        title = state.draftTitle,
                        note = note,
                        visibility = state.draftVisibility,
                    ),
                ).collectEither(
                    onLeft = { onAction(DayAction.SetError(mapError(it))) },
                    onRight = { onAction(DayAction.HideSheet) },
                )
            }
            return
        }
        val title = state.draftTitle.ifBlank {
            if (state.draftOccupancy == EventOccupancy.FREE) {
                context.getString(R.string.calendar_free)
            } else {
                context.getString(R.string.calendar_busy)
            }
        }
        launchRequest(REQUEST_CREATE, RequestStrategy.IGNORE_IF_RUNNING) {
            createEventUseCase(
                CreateEventParams(
                    startAt = start,
                    endAt = end,
                    occupancy = state.draftOccupancy,
                    title = title,
                    note = note,
                    visibility = state.draftVisibility,
                ),
            ).collectEither(
                onLeft = { onAction(DayAction.SetError(mapError(it))) },
                onRight = { onAction(DayAction.HideSheet) },
            )
        }
    }

    fun deleteSlot(slotId: String) {
        if (isViewer) return
        launchRequest(REQUEST_DELETE, RequestStrategy.IGNORE_IF_RUNNING) {
            deleteEventUseCase(DeleteEventParams(slotId)).collectEither(
                onLeft = { onAction(DayAction.SetError(mapError(it))) },
                onRight = {},
            )
        }
    }

    fun openSlotThread(
        slotId: String,
        canComment: Boolean,
    ) {
        if (isViewer && !canComment) return
        onEffect(DayEffect.OpenSlotThread(slotId))
    }

    fun openDayThread() {
        if (isViewer && grant != FriendGrant.FULL) return
        onEffect(DayEffect.OpenDayThread(currentDate))
    }

    fun refresh() = refreshInternal(force = true, showIndicator = true)

    fun resumeRefresh() {
        if (!isViewer) {
            launchRequest(REQUEST_BUSY_SOFT, RequestStrategy.IGNORE_IF_RUNNING) {
                runCatching { syncDeviceBusyUseCase.syncIfDue() }
            }
        }
        refreshInternal(force = false, showIndicator = false)
    }

    private fun refreshInternal(
        force: Boolean,
        showIndicator: Boolean,
    ) {
        launchRequest(REQUEST_REFRESH, RequestStrategy.IGNORE_IF_RUNNING) {
            if (showIndicator) {
                onAction(DayAction.SetRefreshing(true))
            }
            refreshCalendarUseCase(
                RefreshCalendarParams(
                    month = YearMonth.from(currentDate),
                    ownerUserId = friendId,
                    force = force,
                ),
            ).collectEither(
                onLeft = {
                    if (showIndicator) {
                        onAction(DayAction.SetRefreshing(false))
                    }
                    onAction(DayAction.SetError(mapError(it)))
                },
                onRight = {
                    if (showIndicator) {
                        onAction(DayAction.SetRefreshing(false))
                    }
                },
            )
        }
    }

    fun back() = onEffect(DayEffect.NavigateBack)

    private fun mapError(error: BaseError?): String =
        if (error == null) {
            context.getString(R.string.calendar_load_error)
        } else {
            errorMessages.resolve(error, R.string.calendar_load_error)
        }

    private companion object {
        const val REQUEST_OBSERVE = "day_observe"
        const val REQUEST_REFRESH = "day_refresh"
        const val REQUEST_BUSY_SOFT = "day_busy_soft"
        const val REQUEST_NOTE = "day_note"
        const val REQUEST_CREATE = "day_create"
        const val REQUEST_UPDATE = "day_update"
        const val REQUEST_DELETE = "day_delete"
    }
}
