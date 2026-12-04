package com.freewhen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.entity.SlotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao {

    @Query("SELECT COUNT(*) FROM slots")
    suspend fun slotCount(): Int

    @Query("SELECT * FROM slots WHERE ownerId = :ownerId ORDER BY startAtEpochMs ASC")
    fun observeSlotsForOwner(ownerId: String): Flow<List<SlotEntity>>

    @Query(
        """
        SELECT * FROM slots
        WHERE ownerId = :ownerId
          AND startAtEpochMs < :toEpochMs
          AND endAtEpochMs > :fromEpochMs
        ORDER BY startAtEpochMs ASC
        """,
    )
    fun observeSlotsBetween(
        ownerId: String,
        fromEpochMs: Long,
        toEpochMs: Long,
    ): Flow<List<SlotEntity>>

    @Query("SELECT * FROM slots WHERE id = :id LIMIT 1")
    suspend fun getSlot(id: String): SlotEntity?

    @Query("SELECT * FROM slots WHERE id = :id LIMIT 1")
    fun observeSlot(id: String): Flow<SlotEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<SlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: SlotEntity)

    @Query("DELETE FROM slots WHERE id = :id")
    suspend fun deleteSlot(id: String): Int

    @Query("DELETE FROM slots WHERE ownerId = :ownerId")
    suspend fun deleteSlotsForOwner(ownerId: String)

    /** Атомарно: иначе Flow успевает отдать пустой список между delete и insert → прыжок шиммера. */
    @Transaction
    suspend fun replaceSlotsForOwner(
        ownerId: String,
        slots: List<SlotEntity>,
    ) {
        deleteSlotsForOwner(ownerId)
        if (slots.isNotEmpty()) {
            upsertSlots(slots)
        }
    }

    @Query("SELECT * FROM day_notes WHERE ownerId = :ownerId")
    fun observeNotesForOwner(ownerId: String): Flow<List<DayNoteEntity>>

    @Query("SELECT * FROM day_notes WHERE ownerId = :ownerId AND dateIso = :dateIso LIMIT 1")
    fun observeNote(ownerId: String, dateIso: String): Flow<DayNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: DayNoteEntity)

    @Query("DELETE FROM day_notes WHERE ownerId = :ownerId AND dateIso = :dateIso")
    suspend fun deleteNote(ownerId: String, dateIso: String)

    @Query("DELETE FROM day_notes WHERE ownerId = :ownerId")
    suspend fun deleteNotesForOwner(ownerId: String)

    @Transaction
    suspend fun replaceNotesForOwner(
        ownerId: String,
        notes: List<DayNoteEntity>,
    ) {
        deleteNotesForOwner(ownerId)
        notes.forEach { upsertNote(it) }
    }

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

    @Query("DELETE FROM comments")
    suspend fun deleteAllComments()
}
