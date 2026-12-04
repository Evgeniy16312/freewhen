package com.freewhen.feature.calendar.presentation.month

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.usecase.ObserveMonthMarkersParams
import com.freewhen.domain.calendar.usecase.ObserveMonthMarkersUseCase
import com.freewhen.domain.calendar.usecase.RefreshCalendarParams
import com.freewhen.domain.calendar.usecase.RefreshCalendarUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.mapper.CalendarUiMappers
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

class MonthIntentDelegate @Inject constructor(
    private val observeMonthMarkersUseCase: ObserveMonthMarkersUseCase,
    private val refreshCalendarUseCase: RefreshCalendarUseCase,
    private val mapper: CalendarUiMappers,
    @ApplicationContext private val context: Context,
) : IntentDelegate<MonthAction, MonthEffect>() {

    private var friendId: String? = null
    private var friendName: String? = null
    private var grant: FriendGrant = FriendGrant.FULL
    private var asViewer: Boolean = false

    fun configureOwner() {
        friendId = null
        friendName = null
        grant = FriendGrant.FULL
        asViewer = false
        onAction(MonthAction.SetOwnerTitle(context.getString(R.string.calendar_month_title)))
    }

    fun configureViewer(
        friendId: String,
        friendName: String,
        grant: FriendGrant,
    ) {
        this.friendId = friendId
        this.friendName = friendName
        this.grant = grant
        this.asViewer = true
        onAction(
            MonthAction.SetViewer(
                friendId = friendId,
                friendName = friendName,
                screenTitle = context.getString(R.string.calendar_friend_month_title, friendName),
                grant = grant,
            ),
        )
    }

    fun load(month: YearMonth) {
        onAction(MonthAction.SetMonth(month))
        launchRequest(
            key = REQUEST_OBSERVE,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            observeMonthMarkersUseCase(
                ObserveMonthMarkersParams(
                    month = month,
                    asViewer = asViewer,
                    grant = grant,
                    ownerUserId = friendId,
                ),
            ).collectEither(
                onStart = { onAction(MonthAction.SetLoading) },
                onLeft = { onAction(MonthAction.SetError(mapError(it))) },
                onRight = { markers ->
                    val model = mapper.mapMonth(
                        month = month,
                        markers = markers,
                        weekDayLabels = weekDays(),
                    )
                    onAction(MonthAction.SetModel(model))
                },
            )
        }
    }

    fun prev(current: YearMonth) = load(current.minusMonths(1))

    fun next(current: YearMonth) = load(current.plusMonths(1))

    fun today() {
        val today = LocalDate.now()
        load(YearMonth.from(today))
        openDay(today)
    }

    /** Pull-to-refresh — всегда force. Room-observe подхватит новые данные. */
    fun refresh(month: YearMonth) = refreshInternal(month, force = true, showIndicator = true)

    /** Возврат на экран — мягкий refresh по TTL, без force (иначе двойной sync и прыжки). */
    fun resumeRefresh(month: YearMonth) =
        refreshInternal(month, force = false, showIndicator = false)

    private fun refreshInternal(
        month: YearMonth,
        force: Boolean,
        showIndicator: Boolean,
    ) {
        launchRequest(REQUEST_REFRESH, RequestStrategy.IGNORE_IF_RUNNING) {
            if (showIndicator) {
                onAction(MonthAction.SetRefreshing(true))
            }
            refreshCalendarUseCase(
                RefreshCalendarParams(
                    month = month,
                    ownerUserId = friendId,
                    force = force,
                ),
            ).collectEither(
                onLeft = {
                    if (showIndicator) {
                        onAction(MonthAction.SetRefreshing(false))
                    }
                    onAction(MonthAction.SetError(mapError(it)))
                },
                onRight = {
                    if (showIndicator) {
                        onAction(MonthAction.SetRefreshing(false))
                    }
                },
            )
        }
    }

    fun openDay(date: LocalDate) {
        onEffect(
            MonthEffect.OpenDay(
                date = date,
                friendId = friendId,
                friendName = friendName,
                grant = if (asViewer) grant else null,
            ),
        )
    }

    fun back() = onEffect(MonthEffect.NavigateBack)

    private fun weekDays(): List<String> =
        listOf(
            context.getString(R.string.calendar_weekday_mon),
            context.getString(R.string.calendar_weekday_tue),
            context.getString(R.string.calendar_weekday_wed),
            context.getString(R.string.calendar_weekday_thu),
            context.getString(R.string.calendar_weekday_fri),
            context.getString(R.string.calendar_weekday_sat),
            context.getString(R.string.calendar_weekday_sun),
        )

    private fun mapError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.calendar_load_error)
            else -> context.getString(R.string.calendar_load_error)
        }

    private companion object {
        const val REQUEST_OBSERVE = "month_observe"
        const val REQUEST_REFRESH = "month_refresh"
    }
}
