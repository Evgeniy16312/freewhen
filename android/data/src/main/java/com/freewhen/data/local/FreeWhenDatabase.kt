package com.freewhen.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.freewhen.data.local.dao.CalendarDao
import com.freewhen.data.local.dao.FriendsDao
import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.entity.FriendEntity
import com.freewhen.data.local.entity.SlotEntity

@Database(
    entities = [
        SlotEntity::class,
        DayNoteEntity::class,
        CommentEntity::class,
        FriendEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class FreeWhenDatabase : RoomDatabase() {
    abstract fun calendarDao(): CalendarDao
    abstract fun friendsDao(): FriendsDao
}
