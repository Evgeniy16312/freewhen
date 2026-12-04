package com.freewhen.feature.calendar.presentation.thread

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.either.collectEither
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.domain.calendar.usecase.AddCommentUseCase
import com.freewhen.domain.calendar.usecase.ConfirmProposalUseCase
import com.freewhen.domain.calendar.usecase.DeclineProposalUseCase
import com.freewhen.domain.calendar.usecase.JoinMeetingUseCase
import com.freewhen.domain.calendar.usecase.ObserveCommentsUseCase
import com.freewhen.domain.calendar.usecase.ObserveSlotThreadUseCase
import com.freewhen.feature.calendar.R
import com.freewhen.feature.calendar.presentation.mapper.CalendarUiMappers
import com.freewhen.ui.mvi.IntentDelegate
import com.freewhen.ui.mvi.RequestStrategy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject

class ThreadIntentDelegate @Inject constructor(
    private val observeCommentsUseCase: ObserveCommentsUseCase,
    private val observeSlotThreadUseCase: ObserveSlotThreadUseCase,
    private val addCommentUseCase: AddCommentUseCase,
    private val confirmProposalUseCase: ConfirmProposalUseCase,
    private val declineProposalUseCase: DeclineProposalUseCase,
    private val joinMeetingUseCase: JoinMeetingUseCase,
    private val mapper: CalendarUiMappers,
    @ApplicationContext private val context: Context,
) : IntentDelegate<ThreadAction, ThreadEffect>() {

    private var target: CommentTarget = CommentTarget.Day(LocalDate.now())
    private var slotId: String? = null
    private var isOwner: Boolean = true

    fun loadDay(date: LocalDate) {
        target = CommentTarget.Day(date)
        slotId = null
        onAction(ThreadAction.SetTitle(context.getString(R.string.calendar_day_comments)))
        observeDayComments()
    }

    fun loadSlot(
        slotId: String,
        isOwner: Boolean = true,
    ) {
        this.slotId = slotId
        this.isOwner = isOwner
        target = CommentTarget.Slot(slotId)
        onAction(ThreadAction.SetTitle(context.getString(R.string.calendar_slot_comments)))
        onAction(ThreadAction.MarkSlotThread)
        observeSlot()
    }

    private fun observeDayComments() {
        launchRequest(
            key = REQUEST_OBSERVE,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            observeCommentsUseCase(target).collectEither(
                onStart = { onAction(ThreadAction.SetLoading) },
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = { comments ->
                    onAction(ThreadAction.SetComments(comments.map(mapper::mapComment)))
                },
            )
        }
    }

    private fun observeSlot() {
        val id = slotId ?: return
        launchRequest(
            key = REQUEST_OBSERVE,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            observeSlotThreadUseCase(id).collectEither(
                onStart = { onAction(ThreadAction.SetLoading) },
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = { snapshot ->
                    val slot = snapshot.slot
                    val joinedByMe = snapshot.participants.any { it.isMe }
                    val canJoin = !isOwner &&
                        slot?.occupancy == EventOccupancy.MEETING &&
                        !joinedByMe
                    val occupancyLabel = when (slot?.occupancy) {
                        EventOccupancy.FREE -> context.getString(R.string.calendar_free)
                        EventOccupancy.BUSY -> context.getString(R.string.calendar_busy)
                        EventOccupancy.MEETING -> context.getString(R.string.calendar_meeting)
                        null -> ""
                    }
                    val visibilityLabel = when (slot?.visibility) {
                        SlotVisibility.FRIENDS ->
                            context.getString(R.string.calendar_visibility_badge_friends)
                        SlotVisibility.FREE_BUSY ->
                            context.getString(R.string.calendar_visibility_badge_free_busy)
                        SlotVisibility.PRIVATE ->
                            context.getString(R.string.calendar_visibility_badge_private)
                        null -> ""
                    }
                    val contextMeta = listOf(occupancyLabel, visibilityLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    val contextTitle = slot?.title?.takeIf { it.isNotBlank() }
                        ?: context.getString(R.string.calendar_slot_comments)
                    val headerTitle = slot?.let {
                        context.getString(
                            R.string.calendar_slot_thread_header,
                            java.time.LocalTime.ofInstant(
                                it.startAt,
                                java.time.ZoneId.systemDefault(),
                            ).toString().take(5),
                        )
                    }.orEmpty()
                    onAction(
                        ThreadAction.SetSlotThread(
                            comments = snapshot.comments.map(mapper::mapComment),
                            proposals = snapshot.proposals.map { proposal ->
                                mapper.mapProposal(proposal, canAct = isOwner)
                            },
                            participants = snapshot.participants.map(mapper::mapParticipant),
                            canJoin = canJoin,
                            joinedByMe = joinedByMe,
                            contextMeta = contextMeta,
                            contextTitle = contextTitle,
                            headerTitle = headerTitle.ifBlank {
                                context.getString(R.string.calendar_slot_comments)
                            },
                        ),
                    )
                },
            )
        }
    }

    fun onDraftChanged(value: String) = onAction(ThreadAction.SetDraft(value))

    fun send(draft: String) {
        val body = draft.trim()
        if (body.isBlank()) return
        launchRequest(REQUEST_SEND, RequestStrategy.IGNORE_IF_RUNNING) {
            addCommentUseCase(target, body).collectEither(
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = { onAction(ThreadAction.SetDraft("")) },
            )
        }
    }

    fun confirmProposal(proposalId: String) {
        if (!isOwner) return
        launchRequest(REQUEST_CONFIRM, RequestStrategy.IGNORE_IF_RUNNING) {
            confirmProposalUseCase(proposalId).collectEither(
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = {},
            )
        }
    }

    fun declineProposal(proposalId: String) {
        if (!isOwner) return
        launchRequest(REQUEST_DECLINE, RequestStrategy.IGNORE_IF_RUNNING) {
            declineProposalUseCase(proposalId).collectEither(
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = {},
            )
        }
    }

    fun joinMeeting() {
        val id = slotId ?: return
        launchRequest(REQUEST_JOIN, RequestStrategy.IGNORE_IF_RUNNING) {
            joinMeetingUseCase(id).collectEither(
                onLeft = { onAction(ThreadAction.SetError(mapError(it))) },
                onRight = {},
            )
        }
    }

    fun back() = onEffect(ThreadEffect.NavigateBack)

    private fun mapError(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError -> error.throwable.message
                ?: context.getString(R.string.calendar_load_error)
            else -> context.getString(R.string.calendar_load_error)
        }

    private companion object {
        const val REQUEST_OBSERVE = "thread_observe"
        const val REQUEST_SEND = "thread_send"
        const val REQUEST_CONFIRM = "thread_confirm"
        const val REQUEST_DECLINE = "thread_decline"
        const val REQUEST_JOIN = "thread_join"
    }
}
