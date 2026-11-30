package com.freewhen.feature.calendar.presentation.delegates

import com.freewhen.core.either.collectEither
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.usecase.CreateEventParams
import com.freewhen.domain.calendar.usecase.CreateEventUseCase
import com.freewhen.domain.calendar.usecase.DeleteEventParams
import com.freewhen.domain.calendar.usecase.DeleteEventUseCase
import com.freewhen.domain.calendar.usecase.ObserveDayEventsParams
import com.freewhen.domain.calendar.usecase.ObserveDayEventsUseCase
import com.freewhen.feature.calendar.presentation.mapper.CalendarEventUiMapper
import com.freewhen.feature.calendar.presentation.mapper.ErrorUiMapper
import com.freewhen.feature.calendar.presentation.mvi.action.CalendarAction
import com.freewhen.feature.calendar.presentation.mvi.effect.CalendarEffect
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

internal class CalendarIntentDelegate @Inject constructor(
    private val observeDayEventsUseCase: ObserveDayEventsUseCase,
    private val createEventUseCase: CreateEventUseCase,
    private val deleteEventUseCase: DeleteEventUseCase,
    private val eventUiMapper: CalendarEventUiMapper,
    private val errorUiMapper: ErrorUiMapper,
) : IntentDelegate<CalendarAction, CalendarEffect>() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val dayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru"))

    fun loadToday() {
        val today = LocalDate.now(zone)
        onAction(CalendarAction.SetDayLabel(label = today.format(dayFormatter)))
        launchRequest(
            key = REQUEST_KEY_OBSERVE,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            observeDayEventsUseCase(ObserveDayEventsParams(day = today))
                .collectEither(
                    onStart = { onAction(CalendarAction.SetLoading) },
                    onLeft = { error ->
                        onAction(CalendarAction.SetError(message = errorUiMapper(error)))
                    },
                    onRight = { events ->
                        val uiModels = eventUiMapper.mapList(events)
                        onAction(CalendarAction.SetEvents(events = uiModels))
                    },
                )
        }
    }

    fun addBusyBlock() {
        createPreset(
            occupancy = EventOccupancy.BUSY,
            startHour = 10,
            endHour = 18,
            title = "Работа",
            note = null,
            requestKey = REQUEST_KEY_CREATE_BUSY,
        )
    }

    fun addFreeEvening() {
        createPreset(
            occupancy = EventOccupancy.FREE,
            startHour = 19,
            endHour = 21,
            title = "Свободен",
            note = "можно центр",
            requestKey = REQUEST_KEY_CREATE_FREE,
        )
    }

    fun deleteEvent(eventId: String) {
        launchRequest(
            key = REQUEST_KEY_DELETE,
            strategy = RequestStrategy.IGNORE_IF_RUNNING,
        ) {
            deleteEventUseCase(DeleteEventParams(eventId = eventId))
                .collectEither(
                    onLeft = { error ->
                        onAction(CalendarAction.SetError(message = errorUiMapper(error)))
                    },
                    onRight = { },
                )
        }
    }

    fun hideErrorAlert() {
        onAction(CalendarAction.HideErrorAlert)
    }

    private fun createPreset(
        occupancy: EventOccupancy,
        startHour: Int,
        endHour: Int,
        title: String,
        note: String?,
        requestKey: String,
    ) {
        val today = LocalDate.now(zone)
        val startAt = today.atTime(LocalTime.of(startHour, 0)).atZone(zone).toInstant()
        val endAt = today.atTime(LocalTime.of(endHour, 0)).atZone(zone).toInstant()
        launchRequest(
            key = requestKey,
            strategy = RequestStrategy.IGNORE_IF_RUNNING,
        ) {
            createEventUseCase(
                CreateEventParams(
                    startAt = startAt,
                    endAt = endAt,
                    occupancy = occupancy,
                    title = title,
                    note = note,
                ),
            ).collectEither(
                onLeft = { error ->
                    onAction(CalendarAction.SetError(message = errorUiMapper(error)))
                },
                onRight = { },
            )
        }
    }

    private companion object {
        const val REQUEST_KEY_OBSERVE = "observe_day"
        const val REQUEST_KEY_CREATE_BUSY = "create_busy"
        const val REQUEST_KEY_CREATE_FREE = "create_free"
        const val REQUEST_KEY_DELETE = "delete_event"
    }
}
