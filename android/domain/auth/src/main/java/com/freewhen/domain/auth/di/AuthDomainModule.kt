package com.freewhen.domain.auth.di

import com.freewhen.domain.auth.usecase.ClearAvatarUseCase
import com.freewhen.domain.auth.usecase.ClearAvatarUseCaseImpl
import com.freewhen.domain.auth.usecase.DeleteAccountUseCase
import com.freewhen.domain.auth.usecase.DeleteAccountUseCaseImpl
import com.freewhen.domain.auth.usecase.GetSessionUseCase
import com.freewhen.domain.auth.usecase.GetSessionUseCaseImpl
import com.freewhen.domain.auth.usecase.LogoutUseCase
import com.freewhen.domain.auth.usecase.LogoutUseCaseImpl
import com.freewhen.domain.auth.usecase.ObserveForcedLogoutUseCase
import com.freewhen.domain.auth.usecase.ObserveForcedLogoutUseCaseImpl
import com.freewhen.domain.auth.usecase.ResolveBootSessionUseCase
import com.freewhen.domain.auth.usecase.ResolveBootSessionUseCaseImpl
import com.freewhen.domain.auth.usecase.SignInWithDevUseCase
import com.freewhen.domain.auth.usecase.SignInWithDevUseCaseImpl
import com.freewhen.domain.auth.usecase.SignInWithGoogleUseCase
import com.freewhen.domain.auth.usecase.SignInWithGoogleUseCaseImpl
import com.freewhen.domain.auth.usecase.SignInWithPasswordUseCase
import com.freewhen.domain.auth.usecase.SignInWithPasswordUseCaseImpl
import com.freewhen.domain.auth.usecase.SkipAuthUseCase
import com.freewhen.domain.auth.usecase.SkipAuthUseCaseImpl
import com.freewhen.domain.auth.usecase.UpdateAvatarUseCase
import com.freewhen.domain.auth.usecase.UpdateAvatarUseCaseImpl
import com.freewhen.domain.auth.usecase.UpdateDisplayNameUseCase
import com.freewhen.domain.auth.usecase.UpdateDisplayNameUseCaseImpl
import com.freewhen.domain.auth.usecase.UpdatePhoneUseCase
import com.freewhen.domain.auth.usecase.UpdatePhoneUseCaseImpl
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
    abstract fun bindSignInWithGoogleUseCase(
        impl: SignInWithGoogleUseCaseImpl,
    ): SignInWithGoogleUseCase

    @Binds
    @Singleton
    abstract fun bindSignInWithPasswordUseCase(
        impl: SignInWithPasswordUseCaseImpl,
    ): SignInWithPasswordUseCase

    @Binds
    @Singleton
    abstract fun bindSkipAuthUseCase(
        impl: SkipAuthUseCaseImpl,
    ): SkipAuthUseCase

    @Binds
    @Singleton
    abstract fun bindSignInWithDevUseCase(
        impl: SignInWithDevUseCaseImpl,
    ): SignInWithDevUseCase

    @Binds
    @Singleton
    abstract fun bindGetSessionUseCase(
        impl: GetSessionUseCaseImpl,
    ): GetSessionUseCase

    @Binds
    @Singleton
    abstract fun bindResolveBootSessionUseCase(
        impl: ResolveBootSessionUseCaseImpl,
    ): ResolveBootSessionUseCase

    @Binds
    @Singleton
    abstract fun bindObserveForcedLogoutUseCase(
        impl: ObserveForcedLogoutUseCaseImpl,
    ): ObserveForcedLogoutUseCase

    @Binds
    @Singleton
    abstract fun bindDeleteAccountUseCase(
        impl: DeleteAccountUseCaseImpl,
    ): DeleteAccountUseCase

    @Binds
    @Singleton
    abstract fun bindLogoutUseCase(
        impl: LogoutUseCaseImpl,
    ): LogoutUseCase

    @Binds
    @Singleton
    abstract fun bindUpdateDisplayNameUseCase(
        impl: UpdateDisplayNameUseCaseImpl,
    ): UpdateDisplayNameUseCase

    @Binds
    @Singleton
    abstract fun bindUpdateAvatarUseCase(
        impl: UpdateAvatarUseCaseImpl,
    ): UpdateAvatarUseCase

    @Binds
    @Singleton
    abstract fun bindClearAvatarUseCase(
        impl: ClearAvatarUseCaseImpl,
    ): ClearAvatarUseCase

    @Binds
    @Singleton
    abstract fun bindUpdatePhoneUseCase(
        impl: UpdatePhoneUseCaseImpl,
    ): UpdatePhoneUseCase
}
