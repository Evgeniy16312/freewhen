package com.freewhen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.entity.SlotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao {

    @Query("SELECT COUNT(*) FROM slots")
    suspend fun slotCount(): Int

    @Query("SELECT * FROM slots ORDER BY startAtEpochMs ASC")
    fun observeAllSlots(): Flow<List<SlotEntity>>

    @Query(
        """
        SELECT * FROM slots
        WHERE startAtEpochMs >= :fromEpochMs AND startAtEpochMs < :toEpochMs
        ORDER BY startAtEpochMs ASC
        """,
    )
    fun observeSlotsBetween(
        fromEpochMs: Long,
        toEpochMs: Long,
    ): Flow<List<SlotEntity>>

    @Query("SELECT * FROM slots WHERE id = :id LIMIT 1")
    suspend fun getSlot(id: String): SlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<SlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: SlotEntity)

    @Query("DELETE FROM slots WHERE id = :id")
    suspend fun deleteSlot(id: String): Int

    @Query("SELECT * FROM day_notes")
    fun observeAllNotes(): Flow<List<DayNoteEntity>>

    @Query("SELECT * FROM day_notes WHERE dateIso = :dateIso LIMIT 1")
    fun observeNote(dateIso: String): Flow<DayNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: DayNoteEntity)

    @Query("DELETE FROM day_notes WHERE dateIso = :dateIso")
    suspend fun deleteNote(dateIso: String)

    @Query("SELECT * FROM comments ORDER BY createdAtEpochMs ASC")
    fun observeAllComments(): Flow<List<CommentEntity>>

    @Query(
        """
        SELECT * FROM comments
        WHERE targetType = :targetType AND targetKey = :targetKey
        ORDER BY createdAtEpochMs ASC
        """,
    )
    fun observeComments(
        targetType: String,
        targetKey: String,
    ): Flow<List<CommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComments(comments: List<CommentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComment(comment: CommentEntity)

    @Query("DELETE FROM comments WHERE targetType = :targetType AND targetKey = :targetKey")
    suspend fun deleteCommentsForTarget(
        targetType: String,
        targetKey: String,
    )
}
