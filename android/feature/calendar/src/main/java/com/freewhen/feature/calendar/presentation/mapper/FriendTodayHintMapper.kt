package com.freewhen.feature.calendar.presentation.mapper

import android.content.Context
import com.freewhen.feature.calendar.R
import java.util.Locale

/** Maps API today_hint codes (`free`/`busy`/`unknown`) to Russian UI copy. */
object FriendTodayHintMapper {
    fun localize(context: Context, raw: String): String {
        val trimmed = raw.trim()
        return when (trimmed.lowercase(Locale.ROOT)) {
            "free" -> context.getString(R.string.friends_today_free)
            "busy" -> context.getString(R.string.friends_today_busy)
            "unknown", "" -> context.getString(R.string.friends_today_unknown)
            else -> trimmed
        }
    }
}
