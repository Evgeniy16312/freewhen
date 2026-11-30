package com.freewhen.domain.calendar.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.calendar.model.AppNotification
import com.freewhen.domain.calendar.model.MeetingParticipant
import com.freewhen.domain.calendar.model.SlotProposal
import com.freewhen.domain.calendar.repository.CalendarRepository
import com.freewhen.domain.calendar.repository.SlotThreadSnapshot
import javax.inject.Inject

interface ObserveSlotThreadUseCase {
    operator fun invoke(slotId: String): FlowBaseErrorWrapper<SlotThreadSnapshot>
}

class ObserveSlotThreadUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveSlotThreadUseCase {
    override fun invoke(slotId: String): FlowBaseErrorWrapper<SlotThreadSnapshot> =
        repository.observeSlotThread(slotId)
}

interface ConfirmProposalUseCase {
    operator fun invoke(proposalId: String): FlowBaseErrorWrapper<SlotProposal>
}

class ConfirmProposalUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ConfirmProposalUseCase {
    override fun invoke(proposalId: String): FlowBaseErrorWrapper<SlotProposal> =
        repository.confirmProposal(proposalId)
}

interface DeclineProposalUseCase {
    operator fun invoke(proposalId: String): FlowBaseErrorWrapper<SlotProposal>
}

class DeclineProposalUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : DeclineProposalUseCase {
    override fun invoke(proposalId: String): FlowBaseErrorWrapper<SlotProposal> =
        repository.declineProposal(proposalId)
}

interface JoinMeetingUseCase {
    operator fun invoke(slotId: String): FlowBaseErrorWrapper<MeetingParticipant>
}

class JoinMeetingUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : JoinMeetingUseCase {
    override fun invoke(slotId: String): FlowBaseErrorWrapper<MeetingParticipant> =
        repository.joinMeeting(slotId)
}

interface ObserveNotificationsUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<List<AppNotification>>
}

class ObserveNotificationsUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : ObserveNotificationsUseCase {
    override fun invoke(): FlowBaseErrorWrapper<List<AppNotification>> =
        repository.observeNotifications()
}

interface MarkNotificationsReadUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<Unit>
}

class MarkNotificationsReadUseCaseImpl @Inject constructor(
    private val repository: CalendarRepository,
) : MarkNotificationsReadUseCase {
    override fun invoke(): FlowBaseErrorWrapper<Unit> = repository.markNotificationsRead()
}
