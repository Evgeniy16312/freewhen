package com.freewhen.data.di

import android.content.Context
import androidx.room.Room
import com.freewhen.data.local.FreeWhenDatabase
import com.freewhen.data.local.dao.CalendarDao
import com.freewhen.data.local.dao.FriendsDao
import com.freewhen.data.local.dao.ProposalDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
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
}
