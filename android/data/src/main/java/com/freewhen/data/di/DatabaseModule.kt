package com.freewhen.data.di

import android.content.Context
import androidx.room.Room
import com.freewhen.data.local.FreeWhenDatabase
import com.freewhen.data.local.dao.CalendarDao
import com.freewhen.data.local.dao.FriendsDao
import com.freewhen.data.local.dao.ProposalDao
import com.freewhen.data.remote.api.CalendarApi
import com.freewhen.data.remote.api.ContactsApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): FreeWhenDatabase =
        Room.databaseBuilder(
            context,
            FreeWhenDatabase::class.java,
            "freewhen.db",
        ).fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideCalendarDao(database: FreeWhenDatabase): CalendarDao = database.calendarDao()

    @Provides
    @Singleton
    fun provideFriendsDao(database: FreeWhenDatabase): FriendsDao = database.friendsDao()

    @Provides
    @Singleton
    fun provideProposalDao(database: FreeWhenDatabase): ProposalDao = database.proposalDao()

    @Provides
    @Singleton
    fun provideCalendarApi(retrofit: Retrofit): CalendarApi =
        retrofit.create(CalendarApi::class.java)

    @Provides
    @Singleton
    fun provideContactsApi(retrofit: Retrofit): ContactsApi =
        retrofit.create(ContactsApi::class.java)
}
