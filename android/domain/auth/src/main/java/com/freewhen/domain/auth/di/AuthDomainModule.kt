package com.freewhen.domain.auth.di

import com.freewhen.domain.auth.usecase.DeleteAccountUseCase
import com.freewhen.domain.auth.usecase.DeleteAccountUseCaseImpl
import com.freewhen.domain.auth.usecase.RequestOtpUseCase
import com.freewhen.domain.auth.usecase.RequestOtpUseCaseImpl
import com.freewhen.domain.auth.usecase.VerifyOtpUseCase
import com.freewhen.domain.auth.usecase.VerifyOtpUseCaseImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthDomainModule {

    @Binds
    @Singleton
    abstract fun bindRequestOtpUseCase(
        impl: RequestOtpUseCaseImpl,
    ): RequestOtpUseCase

    @Binds
    @Singleton
    abstract fun bindVerifyOtpUseCase(
        impl: VerifyOtpUseCaseImpl,
    ): VerifyOtpUseCase

    @Binds
    @Singleton
    abstract fun bindDeleteAccountUseCase(
        impl: DeleteAccountUseCaseImpl,
    ): DeleteAccountUseCase
}
