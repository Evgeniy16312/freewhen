package com.freewhen.data.local

import com.freewhen.data.local.dao.CalendarDao
import com.freewhen.data.local.dao.ProposalDao
import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.entity.MeetingParticipantEntity
import com.freewhen.data.local.entity.NotificationEntity
import com.freewhen.data.local.entity.ProposalEntity
import com.freewhen.data.local.mapper.CalendarLocalMapper
import com.freewhen.domain.calendar.model.AppNotification
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.MeetingParticipant
import com.freewhen.domain.calendar.model.ProposalStatus
import com.freewhen.domain.calendar.model.SlotProposal
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.domain.calendar.model.VisibilityPolicy
import com.freewhen.domain.calendar.repository.DaySnapshot
import com.freewhen.domain.calendar.repository.SlotThreadSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarLocalDataSource @Inject constructor(
    private val dao: CalendarDao,
    private val proposalDao: ProposalDao,
) {
    private val zone = ZoneId.systemDefault()

    fun observeSlotsBetween(
        ownerId: String,
        from: Instant,
        to: Instant,
    ): Flow<List<CalendarEvent>> =
        dao.observeSlotsBetween(ownerId, from.toEpochMilli(), to.toEpochMilli())
            .map { list -> list.map(CalendarLocalMapper::toDomain) }

    fun observeNote(ownerId: String, day: LocalDate): Flow<String> =
        dao.observeNote(ownerId, CalendarLocalMapper.dateIso(day)).map { it?.note.orEmpty() }

    fun observeAllComments(): Flow<List<Comment>> =
        dao.observeAllComments().map { list -> list.map(CalendarLocalMapper::toDomain) }

    fun observeComments(target: CommentTarget): Flow<List<Comment>> {
        val (type, key) = CalendarLocalMapper.targetParts(target)
        return dao.observeComments(type, key).map { list -> list.map(CalendarLocalMapper::toDomain) }
    }

    fun observeMonthMarkers(
        ownerId: String,
        month: YearMonth,
        asViewer: Boolean,
        grant: FriendGrant,
    ): Flow<List<DayMarker>> {
        val from = month.atDay(1).atStartOfDay(zone).toInstant()
        val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
        return combine(
            observeSlotsBetween(ownerId, from, to),
            observeAllComments(),
        ) { events, comments ->
            val projected = events.mapNotNull { event ->
                VisibilityPolicy.projectSlot(event, asViewer = asViewer, grant = grant)?.event
            }
            markersForMonth(month, projected, comments, asViewer, grant)
        }
    }

    fun observeDaySnapshot(
        ownerId: String,
        day: LocalDate,
        asViewer: Boolean,
        grant: FriendGrant,
    ): Flow<DaySnapshot> {
        val dayStart = day.atStartOfDay(zone).toInstant()
        val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
        return combine(
            observeSlotsBetween(ownerId, dayStart, dayEnd),
            observeNote(ownerId, day),
            observeAllComments(),
            proposalDao.observeAllProposals(),
            proposalDao.observeAllParticipants(),
        ) { events, note, comments, proposals, participants ->
            val projected = events.mapNotNull { event ->
                VisibilityPolicy.projectSlot(event, asViewer = asViewer, grant = grant)
            }
            val projectedEvents = projected.map { it.event }
            val commentsAllowed = projected.associate { it.event.id to it.commentsAllowed }
            val counts = projectedEvents.associate { event ->
                val allowed = commentsAllowed[event.id] == true
                event.id to if (allowed) {
                    comments.count { comment ->
                        when (val target = comment.target) {
                            is CommentTarget.Slot -> target.slotId == event.id
                            is CommentTarget.Day -> false
                        }
                    }
                } else {
                    0
                }
            }
            val dayCount = if (!asViewer || grant == FriendGrant.FULL) {
                comments.count { comment ->
                    when (val target = comment.target) {
                        is CommentTarget.Day -> target.date == day
                        is CommentTarget.Slot -> false
                    }
                }
            } else {
                0
            }
            val proposalBySlot = projectedEvents.associate { event ->
                event.id to proposals
                    .map(::toProposalDomain)
                    .filter { it.slotId == event.id }
                    .maxByOrNull { it.createdAt }
            }
            val participantCount = projectedEvents.associate { event ->
                event.id to participants.count { it.slotId == event.id }
            }
            val joinedByMe = projectedEvents.associate { event ->
                event.id to participants.any { it.slotId == event.id && it.isMe }
            }
            DaySnapshot(
                note = VisibilityPolicy.projectDayNote(note, asViewer = asViewer, grant = grant),
                events = projectedEvents,
                commentCountBySlotId = counts,
                dayCommentCount = dayCount,
                commentsAllowedBySlotId = commentsAllowed,
                proposalBySlotId = proposalBySlot,
                participantCountBySlotId = participantCount,
                joinedByMeBySlotId = joinedByMe,
            )
        }
    }

    fun observeSlotThread(slotId: String): Flow<SlotThreadSnapshot> =
        combine(
            observeComments(CommentTarget.Slot(slotId)),
            proposalDao.observeProposalsForSlot(slotId),
            proposalDao.observeParticipants(slotId),
            dao.observeSlot(slotId),
        ) { comments, proposals, participants, slot ->
            SlotThreadSnapshot(
                comments = comments,
                proposals = proposals.map(::toProposalDomain),
                participants = participants.map(::toParticipantDomain),
                slot = slot?.let(CalendarLocalMapper::toDomain),
            )
        }

    fun observeNotifications(): Flow<List<AppNotification>> =
        proposalDao.observeNotifications().map { list ->
            list.map { entity ->
                AppNotification(
                    id = entity.id,
                    title = entity.title,
                    body = entity.body,
                    createdAt = Instant.ofEpochMilli(entity.createdAtEpochMs),
                    isRead = entity.isRead,
                )
            }
        }

    suspend fun setNote(
        ownerId: String,
        day: LocalDate,
        note: String,
    ) {
        val dateIso = CalendarLocalMapper.dateIso(day)
        if (note.isBlank()) {
            dao.deleteNote(ownerId, dateIso)
        } else {
            dao.upsertNote(
                DayNoteEntity(
                    ownerId = ownerId,
                    dateIso = dateIso,
                    note = note.trim(),
                ),
            )
        }
    }

    suspend fun replaceOwnerEvents(ownerId: String, events: List<CalendarEvent>) {
        dao.replaceSlotsForOwner(
            ownerId = ownerId,
            slots = events.map { CalendarLocalMapper.toEntity(it, ownerId) },
        )
    }

    suspend fun replaceOwnerNotes(ownerId: String, notes: Map<LocalDate, String>) {
        dao.replaceNotesForOwner(
            ownerId = ownerId,
            notes = notes.mapNotNull { (day, note) ->
                note.trim().takeIf { it.isNotEmpty() }?.let { text ->
                    DayNoteEntity(
                        ownerId = ownerId,
                        dateIso = CalendarLocalMapper.dateIso(day),
                        note = text,
                    )
                }
            },
        )
    }

    suspend fun upsertEvent(ownerId: String, event: CalendarEvent) {
        dao.upsertSlot(CalendarLocalMapper.toEntity(event, ownerId))
    }

    suspend fun removeEvent(eventId: String): Boolean {
        val deleted = dao.deleteSlot(eventId)
        if (deleted > 0) {
            dao.deleteCommentsForTarget(CommentEntity.TARGET_SLOT, eventId)
            proposalDao.deleteProposalsForSlot(eventId)
            proposalDao.deleteParticipantsForSlot(eventId)
        }
        return deleted > 0
    }

    suspend fun replaceComments(target: CommentTarget, comments: List<Comment>) {
        val (type, key) = CalendarLocalMapper.targetParts(target)
        dao.deleteCommentsForTarget(type, key)
        if (comments.isNotEmpty()) {
            dao.upsertComments(comments.map(CalendarLocalMapper::toEntity))
        }
    }

    suspend fun upsertComment(comment: Comment) {
        dao.upsertComment(CalendarLocalMapper.toEntity(comment))
    }

    suspend fun replaceProposalsForSlot(slotId: String, proposals: List<ProposalEntity>) {
        proposalDao.deleteProposalsForSlot(slotId)
        if (proposals.isNotEmpty()) {
            proposalDao.upsertProposals(proposals)
        }
    }

    suspend fun upsertProposal(entity: ProposalEntity) {
        proposalDao.upsertProposal(entity)
    }

    suspend fun replaceParticipantsForSlot(slotId: String, participants: List<MeetingParticipantEntity>) {
        proposalDao.deleteParticipantsForSlot(slotId)
        if (participants.isNotEmpty()) {
            proposalDao.upsertParticipants(participants)
        }
    }

    suspend fun upsertParticipant(entity: MeetingParticipantEntity) {
        proposalDao.upsertParticipant(entity)
    }

    suspend fun replaceNotifications(notifications: List<NotificationEntity>) {
        proposalDao.deleteAllNotifications()
        if (notifications.isNotEmpty()) {
            proposalDao.upsertNotifications(notifications)
        }
    }

    suspend fun markNotificationsRead() {
        proposalDao.markAllRead()
    }

    suspend fun getSlot(slotId: String): CalendarEvent? =
        dao.getSlot(slotId)?.let(CalendarLocalMapper::toDomain)

    fun toProposalDomain(entity: ProposalEntity): SlotProposal =
        SlotProposal(
            id = entity.id,
            slotId = entity.slotId,
            commentId = entity.commentId,
            authorName = entity.authorName,
            body = entity.body,
            status = runCatching { ProposalStatus.valueOf(entity.status) }
                .getOrDefault(ProposalStatus.PROPOSED),
            createdAt = Instant.ofEpochMilli(entity.createdAtEpochMs),
        )

    fun toParticipantDomain(entity: MeetingParticipantEntity): MeetingParticipant =
        MeetingParticipant(
            id = entity.id,
            slotId = entity.slotId,
            displayName = entity.displayName,
            joinedAt = Instant.ofEpochMilli(entity.joinedAtEpochMs),
            isMe = entity.isMe,
        )

    private fun markersForMonth(
        month: YearMonth,
        events: List<CalendarEvent>,
        comments: List<Comment>,
        asViewer: Boolean,
        grant: FriendGrant,
    ): List<DayMarker> {
        val start = month.atDay(1)
        val end = month.atEndOfMonth()
        return start.datesUntil(end.plusDays(1)).map { date ->
            val dayStart = date.atStartOfDay(zone).toInstant()
            val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()
            // Overlap with local day (multi-day / cross-midnight imported busy).
            val dayEvents = events.filter { it.startAt < dayEnd && it.endAt > dayStart }
            val commentCount = if (!asViewer || grant == FriendGrant.FULL) {
                comments.count { comment ->
                    when (val target = comment.target) {
                        is CommentTarget.Day -> target.date == date
                        is CommentTarget.Slot -> {
                            val slot = dayEvents.find { it.id == target.slotId }
                            slot != null && slot.visibility == SlotVisibility.FRIENDS
                        }
                    }
                }
            } else {
                0
            }
            DayMarker(
                date = date,
                hasFree = dayEvents.any { it.occupancy == EventOccupancy.FREE },
                hasBusy = dayEvents.any {
                    it.occupancy == EventOccupancy.BUSY || it.occupancy == EventOccupancy.MEETING
                },
                commentCount = commentCount,
            )
        }.toList()
    }
}
