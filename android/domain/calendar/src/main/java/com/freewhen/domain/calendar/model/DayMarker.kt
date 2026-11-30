package com.freewhen.domain.calendar.model

import java.time.LocalDate

data class DayMarker(
    val date: LocalDate,
    val hasFree: Boolean,
    val hasBusy: Boolean,
    val commentCount: Int,
)
