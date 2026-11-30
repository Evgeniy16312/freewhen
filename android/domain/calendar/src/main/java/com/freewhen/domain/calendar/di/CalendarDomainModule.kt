package com.freewhen.domain.calendar.di

import com.freewhen.domain.calendar.usecase.CreateEventUseCase
import com.freewhen.domain.calendar.usecase.CreateEventUseCaseImpl
import com.freewhen.domain.calendar.usecase.DeleteEventUseCase
import com.freewhen.domain.calendar.usecase.DeleteEventUseCaseImpl
import com.freewhen.domain.calendar.usecase.ObserveDayEventsUseCase
import com.freewhen.domain.calendar.usecase.ObserveDayEventsUseCaseImpl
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
    abstract fun bindObserveDayEventsUseCase(
        impl: ObserveDayEventsUseCaseImpl,
    ): ObserveDayEventsUseCase

    @Binds
    @Singleton
    abstract fun bindCreateEventUseCase(
        impl: CreateEventUseCaseImpl,
    ): CreateEventUseCase

    @Binds
    @Singleton
    abstract fun bindDeleteEventUseCase(
        impl: DeleteEventUseCaseImpl,
    ): DeleteEventUseCase
}
