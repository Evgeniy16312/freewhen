package com.freewhen.domain.friends.di

import com.freewhen.domain.friends.usecase.FindCommonWindowsUseCase
import com.freewhen.domain.friends.usecase.FindCommonWindowsUseCaseImpl
import com.freewhen.domain.friends.usecase.ObserveFriendsUseCase
import com.freewhen.domain.friends.usecase.ObserveFriendsUseCaseImpl
import com.freewhen.domain.friends.usecase.ProposeCommonWindowUseCase
import com.freewhen.domain.friends.usecase.ProposeCommonWindowUseCaseImpl
import com.freewhen.domain.friends.usecase.SyncContactsUseCase
import com.freewhen.domain.friends.usecase.SyncContactsUseCaseImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class FriendsDomainModule {

    @Binds
    @Singleton
    abstract fun bindObserveFriendsUseCase(
        impl: ObserveFriendsUseCaseImpl,
    ): ObserveFriendsUseCase

    @Binds
    @Singleton
    abstract fun bindSyncContactsUseCase(
        impl: SyncContactsUseCaseImpl,
    ): SyncContactsUseCase

    @Binds
    @Singleton
    abstract fun bindFindCommonWindowsUseCase(
        impl: FindCommonWindowsUseCaseImpl,
    ): FindCommonWindowsUseCase

    @Binds
    @Singleton
    abstract fun bindProposeCommonWindowUseCase(
        impl: ProposeCommonWindowUseCaseImpl,
    ): ProposeCommonWindowUseCase
}
