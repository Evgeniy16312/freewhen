package com.freewhen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.freewhen.data.local.entity.FriendEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FriendsDao {

    @Query("SELECT * FROM friends ORDER BY displayName ASC")
    fun observeFriends(): Flow<List<FriendEntity>>

    @Query("SELECT * FROM friends WHERE id = :id LIMIT 1")
    suspend fun getFriend(id: String): FriendEntity?

    @Query("SELECT COUNT(*) FROM friends")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(friends: List<FriendEntity>)

    @Query("DELETE FROM friends")
    suspend fun clear()

    @Query("DELETE FROM friends WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
