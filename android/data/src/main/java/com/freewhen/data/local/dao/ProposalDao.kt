package com.freewhen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.freewhen.data.local.entity.MeetingParticipantEntity
import com.freewhen.data.local.entity.NotificationEntity
import com.freewhen.data.local.entity.ProposalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProposalDao {

    @Query("SELECT * FROM proposals ORDER BY createdAtEpochMs DESC")
    fun observeAllProposals(): Flow<List<ProposalEntity>>

    @Query("SELECT * FROM proposals WHERE slotId = :slotId ORDER BY createdAtEpochMs DESC")
    fun observeProposalsForSlot(slotId: String): Flow<List<ProposalEntity>>

    @Query("SELECT * FROM proposals WHERE id = :id LIMIT 1")
    suspend fun getProposal(id: String): ProposalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProposal(proposal: ProposalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProposals(proposals: List<ProposalEntity>)

    @Query("SELECT * FROM meeting_participants WHERE slotId = :slotId ORDER BY joinedAtEpochMs ASC")
    fun observeParticipants(slotId: String): Flow<List<MeetingParticipantEntity>>

    @Query("SELECT * FROM meeting_participants")
    fun observeAllParticipants(): Flow<List<MeetingParticipantEntity>>

    @Query("SELECT * FROM meeting_participants WHERE slotId = :slotId AND isMe = 1 LIMIT 1")
    suspend fun getMyParticipation(slotId: String): MeetingParticipantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParticipant(participant: MeetingParticipantEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParticipants(participants: List<MeetingParticipantEntity>)

    @Query("SELECT * FROM notifications ORDER BY createdAtEpochMs DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("SELECT COUNT(*) FROM proposals")
    suspend fun proposalCount(): Int

    @Query("DELETE FROM proposals WHERE slotId = :slotId")
    suspend fun deleteProposalsForSlot(slotId: String)

    @Query("DELETE FROM meeting_participants WHERE slotId = :slotId")
    suspend fun deleteParticipantsForSlot(slotId: String)

    @Query("DELETE FROM notifications")
    suspend fun deleteAllNotifications()

    @Query("DELETE FROM proposals")
    suspend fun deleteAllProposals()

    @Query("DELETE FROM meeting_participants")
    suspend fun deleteAllParticipants()
}
