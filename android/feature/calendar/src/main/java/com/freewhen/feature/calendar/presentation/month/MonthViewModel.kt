package com.freewhen.feature.calendar.presentation.month

import androidx.lifecycle.SavedStateHandle
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class MonthViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    delegate: MonthIntentDelegate,
    reducer: MonthReducer,
) : MviViewModel<MonthState, MonthAction, MonthIntent, MonthEffect, MonthIntentDelegate>(
    initState = MonthState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        val friendId = savedStateHandle.get<String>("friendId")
        val friendNameRaw = savedStateHandle.get<String>("friendName")
        val grantRaw = savedStateHandle.get<String>("grant")
        if (friendId != null && !friendNameRaw.isNullOrBlank()) {
            val friendName = URLDecoder.decode(friendNameRaw, StandardCharsets.UTF_8.name())
            val grant = runCatching { FriendGrant.valueOf(grantRaw ?: "FULL") }
                .getOrDefault(FriendGrant.FULL)
            delegate.configureViewer(
                friendId = friendId,
                friendName = friendName,
                grant = grant,
            )
        } else {
            delegate.configureOwner()
        }
        delegate.load(YearMonth.now())
    }

    override fun handleIntent(intent: MonthIntent) {
        when (intent) {
            MonthIntent.OnPrevMonth -> delegate.prev(viewState.month)
            MonthIntent.OnNextMonth -> delegate.next(viewState.month)
            MonthIntent.OnTodayClick -> delegate.today()
            is MonthIntent.OnDayClick -> delegate.openDay(intent.date)
            MonthIntent.OnRefresh -> delegate.refresh(viewState.month)
            MonthIntent.OnResumeRefresh -> delegate.resumeRefresh(viewState.month)
            MonthIntent.OnBack -> delegate.back()
            MonthIntent.OnCommonWindowClick -> delegate.openCommonWindow()
        }
    }
}
