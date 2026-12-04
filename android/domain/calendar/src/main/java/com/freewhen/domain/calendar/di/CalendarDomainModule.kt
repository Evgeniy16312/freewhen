package com.freewhen.domain.calendar.di

import com.freewhen.domain.calendar.usecase.AddCommentUseCase
import com.freewhen.domain.calendar.usecase.AddCommentUseCaseImpl
import com.freewhen.domain.calendar.usecase.ConfirmProposalUseCase
import com.freewhen.domain.calendar.usecase.ConfirmProposalUseCaseImpl
import com.freewhen.domain.calendar.usecase.CreateEventUseCase
import com.freewhen.domain.calendar.usecase.CreateEventUseCaseImpl
import com.freewhen.domain.calendar.usecase.DeclineProposalUseCase
import com.freewhen.domain.calendar.usecase.DeclineProposalUseCaseImpl
import com.freewhen.domain.calendar.usecase.DeleteEventUseCase
import com.freewhen.domain.calendar.usecase.DeleteEventUseCaseImpl
import com.freewhen.domain.calendar.usecase.JoinMeetingUseCase
import com.freewhen.domain.calendar.usecase.JoinMeetingUseCaseImpl
import com.freewhen.domain.calendar.usecase.MarkNotificationsReadUseCase
import com.freewhen.domain.calendar.usecase.MarkNotificationsReadUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveCommentsUseCase
import com.freewhen.domain.calendar.usecase.ObserveCommentsUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveDayEventsUseCase
import com.freewhen.domain.calendar.usecase.ObserveDayEventsUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveDayNoteUseCase
import com.freewhen.domain.calendar.usecase.ObserveDayNoteUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveDaySnapshotUseCase
import com.freewhen.domain.calendar.usecase.ObserveDaySnapshotUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveEventsBetweenUseCase
import com.freewhen.domain.calendar.usecase.ObserveEventsBetweenUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveMonthMarkersUseCase
import com.freewhen.domain.calendar.usecase.ObserveMonthMarkersUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveNotificationsUseCase
import com.freewhen.domain.calendar.usecase.ObserveNotificationsUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveSlotThreadUseCase
import com.freewhen.domain.calendar.usecase.ObserveSlotThreadUseCaseImpl
import com.freewhen.domain.calendar.usecase.RefreshCalendarUseCase
import com.freewhen.domain.calendar.usecase.RefreshCalendarUseCaseImpl
import com.freewhen.domain.calendar.usecase.SetDayNoteUseCase
import com.freewhen.domain.calendar.usecase.SetDayNoteUseCaseImpl
import com.freewhen.domain.calendar.usecase.SyncDeviceBusyUseCase
import com.freewhen.domain.calendar.usecase.SyncDeviceBusyUseCaseImpl
import com.freewhen.domain.calendar.usecase.UpdateEventUseCase
import com.freewhen.domain.calendar.usecase.UpdateEventUseCaseImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CalendarDomainModule {

    @Binds
    @Singleton
    abstract fun bindObserveMonthMarkersUseCase(
        impl: ObserveMonthMarkersUseCaseImpl,
    ): ObserveMonthMarkersUseCase

    @Binds
    @Singleton
    abstract fun bindRefreshCalendarUseCase(
        impl: RefreshCalendarUseCaseImpl,
    ): RefreshCalendarUseCase

    @Binds
    @Singleton
    abstract fun bindObserveDaySnapshotUseCase(
        impl: ObserveDaySnapshotUseCaseImpl,
    ): ObserveDaySnapshotUseCase

    @Binds
    @Singleton
    abstract fun bindObserveDayEventsUseCase(
        impl: ObserveDayEventsUseCaseImpl,
    ): ObserveDayEventsUseCase

    @Binds
    @Singleton
    abstract fun bindObserveEventsBetweenUseCase(
        impl: ObserveEventsBetweenUseCaseImpl,
    ): ObserveEventsBetweenUseCase

    @Binds
    @Singleton
    abstract fun bindObserveDayNoteUseCase(
        impl: ObserveDayNoteUseCaseImpl,
    ): ObserveDayNoteUseCase

    @Binds
    @Singleton
    abstract fun bindSetDayNoteUseCase(
        impl: SetDayNoteUseCaseImpl,
    ): SetDayNoteUseCase

    @Binds
    @Singleton
    abstract fun bindCreateEventUseCase(
        impl: CreateEventUseCaseImpl,
    ): CreateEventUseCase

    @Binds
    @Singleton
    abstract fun bindUpdateEventUseCase(
        impl: UpdateEventUseCaseImpl,
    ): UpdateEventUseCase

    @Binds
    @Singleton
    abstract fun bindDeleteEventUseCase(
        impl: DeleteEventUseCaseImpl,
    ): DeleteEventUseCase

    @Binds
    @Singleton
    abstract fun bindObserveCommentsUseCase(
        impl: ObserveCommentsUseCaseImpl,
    ): ObserveCommentsUseCase

    @Binds
    @Singleton
    abstract fun bindAddCommentUseCase(
        impl: AddCommentUseCaseImpl,
    ): AddCommentUseCase

    @Binds
    @Singleton
    abstract fun bindObserveSlotThreadUseCase(
        impl: ObserveSlotThreadUseCaseImpl,
    ): ObserveSlotThreadUseCase

    @Binds
    @Singleton
    abstract fun bindConfirmProposalUseCase(
        impl: ConfirmProposalUseCaseImpl,
    ): ConfirmProposalUseCase

    @Binds
    @Singleton
    abstract fun bindDeclineProposalUseCase(
        impl: DeclineProposalUseCaseImpl,
    ): DeclineProposalUseCase

    @Binds
    @Singleton
    abstract fun bindJoinMeetingUseCase(
        impl: JoinMeetingUseCaseImpl,
    ): JoinMeetingUseCase

    @Binds
    @Singleton
    abstract fun bindObserveNotificationsUseCase(
        impl: ObserveNotificationsUseCaseImpl,
    ): ObserveNotificationsUseCase

    @Binds
    @Singleton
    abstract fun bindMarkNotificationsReadUseCase(
        impl: MarkNotificationsReadUseCaseImpl,
    ): MarkNotificationsReadUseCase

    @Binds
    @Singleton
    abstract fun bindSyncDeviceBusyUseCase(
        impl: SyncDeviceBusyUseCaseImpl,
    ): SyncDeviceBusyUseCase
}
