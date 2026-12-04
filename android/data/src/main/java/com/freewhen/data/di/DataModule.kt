package com.freewhen.data.di

import com.freewhen.data.contacts.DeviceContactsRepositoryImpl
import com.freewhen.data.repository.auth.AuthRepositoryImpl
import com.freewhen.data.repository.calendar.CalendarRepositoryImpl
import com.freewhen.data.repository.calendar.DeviceBusySyncRepositoryImpl
import com.freewhen.data.repository.friends.CommonWindowRepositoryImpl
import com.freewhen.data.repository.friends.FriendsRepositoryImpl
import com.freewhen.domain.auth.repository.AuthRepository
import com.freewhen.domain.calendar.repository.CalendarRepository
import com.freewhen.domain.calendar.repository.DeviceBusySyncRepository
import com.freewhen.domain.friends.repository.CommonWindowRepository
import com.freewhen.domain.friends.repository.DeviceContactsRepository
import com.freewhen.domain.friends.repository.FriendsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl,
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindCalendarRepository(
        impl: CalendarRepositoryImpl,
    ): CalendarRepository

    @Binds
    @Singleton
    abstract fun bindDeviceBusySyncRepository(
        impl: DeviceBusySyncRepositoryImpl,
    ): DeviceBusySyncRepository

    @Binds
    @Singleton
    abstract fun bindFriendsRepository(
        impl: FriendsRepositoryImpl,
    ): FriendsRepository

    @Binds
    @Singleton
    abstract fun bindDeviceContactsRepository(
        impl: DeviceContactsRepositoryImpl,
    ): DeviceContactsRepository

    @Binds
    @Singleton
    abstract fun bindCommonWindowRepository(
        impl: CommonWindowRepositoryImpl,
    ): CommonWindowRepository
}
