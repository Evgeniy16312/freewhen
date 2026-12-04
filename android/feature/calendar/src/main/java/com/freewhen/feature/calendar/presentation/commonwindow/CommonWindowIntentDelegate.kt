package com.freewhen.feature.calendar.presentation.commonwindow

import android.content.Context
import com.freewhen.core.common.ErrorMessageResolver
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.Either
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.friends.usecase.FindCommonWindowsUseCase
import com.freewhen.domain.friends.usecase.ObserveFriendsUseCase
import com.freewhen.domain.friends.usecase.ProposeCommonWindowUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.mapper.FriendTodayHintMapper
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class CommonWindowIntentDelegate @Inject constructor(
    private val observeFriendsUseCase: ObserveFriendsUseCase,
    private val findCommonWindowsUseCase: FindCommonWindowsUseCase,
    private val proposeCommonWindowUseCase: ProposeCommonWindowUseCase,
    @ApplicationContext private val context: Context,
) : IntentDelegate<CommonWindowAction, CommonWindowEffect>() {
    private val errorMessages = ErrorMessageResolver(context)
    private var lastProposeSlotId: String? = null
    private var preselectFriendId: String = ""

    fun bootstrap(preselectFriendId: String) {
        this.preselectFriendId = preselectFriendId
        launchRequest(REQUEST_FRIENDS, RequestStrategy.CANCEL_PREVIOUS) {
            onAction(CommonWindowAction.SetLoading)
            when (val result = observeFriendsUseCase().first()) {
                is Either.Left -> onAction(CommonWindowAction.SetError(mapError(result.value)))
                is Either.Right -> {
                    val friends = result.value
                        .filter { it.grant != FriendGrant.NONE }
                        .map { friend ->
                            CommonWindowFriendUi(
                                id = friend.id,
                                name = friend.displayName,
                                todayHint = FriendTodayHintMapper.localize(
                                    context,
                                    friend.todayHint,
                                ).ifBlank { grantLabel(friend.grant) },
                                grant = friend.grant,
                                selected = friend.id == preselectFriendId,
                                enabled = true,
                            )
                        }
                    onAction(CommonWindowAction.SetFriends(friends))
                }
            }
        }
    }

    fun onQuery(query: String) = onAction(CommonWindowAction.SetQuery(query))

    fun toggleFriend(friendId: String) = onAction(CommonWindowAction.ToggleFriend(friendId))

    fun back(step: CommonWindowStep) {
        when (step) {
            CommonWindowStep.Picker -> onEffect(CommonWindowEffect.NavigateBack)
            CommonWindowStep.Results -> onAction(CommonWindowAction.SetStep(CommonWindowStep.Picker))
            CommonWindowStep.Done -> onEffect(CommonWindowEffect.NavigateBack)
        }
    }

    fun find(selectedIds: List<String>) {
        if (selectedIds.isEmpty()) {
            onAction(CommonWindowAction.SetError(context.getString(R.string.common_window_pick_friends)))
            return
        }
        launchRequest(REQUEST_FIND, RequestStrategy.CANCEL_PREVIOUS) {
            onAction(CommonWindowAction.SetLoading)
            when (val result = findCommonWindowsUseCase(selectedIds)) {
                is Either.Left -> onAction(CommonWindowAction.SetError(mapError(result.value)))
                is Either.Right -> {
                    val slots = result.value.mapIndexed { index, window ->
                        CommonWindowSlotUi(
                            startAt = window.startAt,
                            endAt = window.endAt,
                            durationMinutes = window.durationMinutes,
                            title = formatTitle(window.startAt, window.endAt, index + 1),
                            subtitle = buildSubtitle(window.durationMinutes, window.partial),
                            partial = window.partial,
                            selected = index == 0,
                        )
                    }
                    onAction(CommonWindowAction.SetWindows(slots))
                }
            }
        }
    }

    fun selectWindow(index: Int) = onAction(CommonWindowAction.SelectWindow(index))

    fun openProposeSheet() = onAction(CommonWindowAction.SetProposeSheet(true))

    fun dismissProposeSheet() = onAction(CommonWindowAction.SetProposeSheet(false))

    fun onProposeBody(value: String) = onAction(CommonWindowAction.SetProposeBody(value))

    fun confirmPropose(
        friendIds: List<String>,
        slot: CommonWindowSlotUi?,
        body: String,
    ) {
        if (slot == null) {
            onAction(CommonWindowAction.SetError(context.getString(R.string.common_window_pick_slot)))
            return
        }
        launchRequest(REQUEST_PROPOSE, RequestStrategy.IGNORE_IF_RUNNING) {
            onAction(CommonWindowAction.SetProposing(true))
            val text = body.trim().ifBlank {
                context.getString(R.string.common_window_default_body)
            }
            when (
                val result = proposeCommonWindowUseCase(
                    friendIds = friendIds,
                    startAt = slot.startAt,
                    endAt = slot.endAt,
                    body = text,
                )
            ) {
                is Either.Left -> onAction(CommonWindowAction.SetError(mapError(result.value)))
                is Either.Right -> {
                    lastProposeSlotId = result.value.hostEventId
                        ?: result.value.targetEventIds.firstOrNull()
                    onAction(
                        CommonWindowAction.SetDone(
                            context.getString(R.string.common_window_done_summary),
                        ),
                    )
                }
            }
        }
    }

    fun openThread() {
        val id = lastProposeSlotId
        if (id.isNullOrBlank()) {
            onEffect(CommonWindowEffect.OpenFeed)
        } else {
            onEffect(CommonWindowEffect.OpenThread(id))
        }
    }

    fun openFeed() = onEffect(CommonWindowEffect.OpenFeed)

    private fun grantLabel(grant: FriendGrant): String =
        when (grant) {
            FriendGrant.FULL -> context.getString(R.string.common_window_grant_full)
            FriendGrant.FREE_BUSY -> context.getString(R.string.common_window_grant_free_busy)
            FriendGrant.NONE -> ""
        }

    private fun formatTitle(start: java.time.Instant, end: java.time.Instant, rank: Int): String {
        val zone = ZoneId.systemDefault()
        val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale("ru"))
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        val s = start.atZone(zone)
        val e = end.atZone(zone)
        return "$rank · ${s.format(dayFmt)} · ${s.format(timeFmt)}–${e.format(timeFmt)}"
    }

    private fun buildSubtitle(minutes: Int, partial: Boolean): String {
        val hours = minutes / 60
        val mins = minutes % 60
        val dur = when {
            hours > 0 && mins > 0 -> "${hours} ч ${mins} мин"
            hours > 0 -> "${hours} ч"
            else -> "$mins мин"
        }
        return if (partial) {
            context.getString(R.string.common_window_partial_sub, dur)
        } else {
            context.getString(R.string.common_window_full_sub, dur)
        }
    }

    private fun mapError(error: BaseError): String =
        errorMessages.resolve(error, R.string.common_window_error)

    private companion object {
        const val REQUEST_FRIENDS = "cw_friends"
        const val REQUEST_FIND = "cw_find"
        const val REQUEST_PROPOSE = "cw_propose"
    }
}
