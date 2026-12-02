package com.freewhen.app.di

import com.freewhen.app.BuildConfig
import com.freewhen.domain.auth.model.AuthEnvironment
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppConfigModule {

    @Provides
    @Singleton
    fun provideAuthEnvironment(): AuthEnvironment =
        AuthEnvironment(
            allowSkipAuth = BuildConfig.ALLOW_SKIP_AUTH,
            googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
            allowStubGoogleAuth = BuildConfig.ALLOW_STUB_GOOGLE_AUTH,
        )
}
