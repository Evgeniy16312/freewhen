package com.freewhen.feature.calendar.presentation.mvi.effect

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviEffect

@Stable
internal sealed interface CalendarEffect : MviEffect {
    data object None : CalendarEffect
}
