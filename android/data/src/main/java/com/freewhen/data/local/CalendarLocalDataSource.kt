package com.freewhen.data.local

import com.freewhen.data.local.dao.CalendarDao
import com.freewhen.data.local.dao.ProposalDao
import com.freewhen.data.local.entity.CommentEntity
import com.freewhen.data.local.entity.DayNoteEntity
import com.freewhen.data.local.entity.MeetingParticipantEntity
import com.freewhen.data.local.entity.NotificationEntity
import com.freewhen.data.local.entity.ProposalEntity
import com.freewhen.data.local.mapper.CalendarLocalMapper
import com.freewhen.data.notify.LocalNotificationPoster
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarLocalDataSource @Inject constructor(
    private val dao: CalendarDao,
    private val proposalDao: ProposalDao,
    private val notifications: LocalNotificationPoster,
) {
    private val zone = ZoneId.systemDefault()
    private val seedMutex = Mutex()
    private var seeded = false
    private val notifyId = AtomicInteger(1000)

    suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (dao.slotCount() == 0) {
                dao.upsertSlots(CalendarSeedData.slots())
                dao.upsertComments(CalendarSeedData.comments())
                CalendarSeedData.notes().forEach { dao.upsertNote(it) }
            }
            if (proposalDao.proposalCount() == 0) {
                proposalDao.upsertProposals(CalendarSeedData.proposals())
                proposalDao.upsertNotifications(CalendarSeedData.notifications())
            }
            seeded = true
        }
    }

    suspend fun resetSeedFlag() {
        seedMutex.withLock { seeded = false }
    }

    fun observeSlotsBetween(
        from: Instant,
        to: Instant,
    ): Flow<List<CalendarEvent>> =
        dao.observeSlotsBetween(from.toEpochMilli(), to.toEpochMilli())
            .map { list -> list.map(CalendarLocalMapper::toDomain) }

    fun observeNote(day: LocalDate): Flow<String> =
        dao.observeNote(CalendarLocalMapper.dateIso(day)).map { it?.note.orEmpty() }

    fun observeAllComments(): Flow<List<Comment>> =
        dao.observeAllComments().map { list -> list.map(CalendarLocalMapper::toDomain) }

    fun observeComments(target: CommentTarget): Flow<List<Comment>> {
        val (type, key) = CalendarLocalMapper.targetParts(target)
        return dao.observeComments(type, key).map { list -> list.map(CalendarLocalMapper::toDomain) }
    }

    fun observeMonthMarkers(
        month: YearMonth,
        asViewer: Boolean,
        grant: FriendGrant,
    ): Flow<List<DayMarker>> {
        val from = month.atDay(1).atStartOfDay(zone).toInstant()
        val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
        return combine(
            observeSlotsBetween(from, to),
            observeAllComments(),
        ) { events, comments ->
            val projected = events.mapNotNull { event ->
                VisibilityPolicy.projectSlot(event, asViewer = asViewer, grant = grant)?.event
            }
            markersForMonth(month, projected, comments, asViewer, grant)
        }
    }

    fun observeDaySnapshot(
        day: LocalDate,
        asViewer: Boolean,
        grant: FriendGrant,
    ): Flow<DaySnapshot> {
        val dayStart = day.atStartOfDay(zone).toInstant()
        val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
        return combine(
            observeSlotsBetween(dayStart, dayEnd),
            observeNote(day),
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
            dao.observeAllSlots(),
        ) { comments, proposals, participants, slots ->
            SlotThreadSnapshot(
                comments = comments,
                proposals = proposals.map(::toProposalDomain),
                participants = participants.map(::toParticipantDomain),
                slot = slots.find { it.id == slotId }?.let(CalendarLocalMapper::toDomain),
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
        day: LocalDate,
        note: String,
    ) {
        val dateIso = CalendarLocalMapper.dateIso(day)
        if (note.isBlank()) {
            dao.deleteNote(dateIso)
        } else {
            dao.upsertNote(DayNoteEntity(dateIso = dateIso, note = note.trim()))
        }
    }

    suspend fun addEvent(
        startAt: Instant,
        endAt: Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
        visibility: SlotVisibility,
    ): CalendarEvent {
        val event = CalendarEvent(
            id = UUID.randomUUID().toString(),
            startAt = startAt,
            endAt = endAt,
            occupancy = occupancy,
            title = title,
            note = note,
            visibility = visibility,
        )
        dao.upsertSlot(CalendarLocalMapper.toEntity(event))
        return event
    }

    suspend fun removeEvent(eventId: String): Boolean {
        val deleted = dao.deleteSlot(eventId)
        if (deleted > 0) {
            dao.deleteCommentsForTarget(CommentEntity.TARGET_SLOT, eventId)
        }
        return deleted > 0
    }

    suspend fun addComment(
        target: CommentTarget,
        body: String,
    ): Comment {
        val comment = Comment(
            id = UUID.randomUUID().toString(),
            target = target,
            authorName = "Вы",
            body = body.trim(),
            createdAt = Instant.now(),
            isMine = true,
        )
        dao.upsertComment(CalendarLocalMapper.toEntity(comment))
        if (target is CommentTarget.Slot) {
            val slot = dao.getSlot(target.slotId)?.let(CalendarLocalMapper::toDomain)
            if (slot?.occupancy == EventOccupancy.FREE) {
                val proposal = ProposalEntity(
                    id = UUID.randomUUID().toString(),
                    slotId = target.slotId,
                    commentId = comment.id,
                    authorName = comment.authorName,
                    body = comment.body,
                    status = ProposalStatus.PROPOSED.name,
                    createdAtEpochMs = comment.createdAt.toEpochMilli(),
                )
                proposalDao.upsertProposal(proposal)
                pushInApp(
                    title = "Новое предложение",
                    body = "${comment.authorName}: ${comment.body}",
                )
            }
        }
        return comment
    }

    suspend fun confirmProposal(proposalId: String): SlotProposal {
        val entity = proposalDao.getProposal(proposalId)
            ?: error("Proposal not found")
        val confirmed = entity.copy(status = ProposalStatus.CONFIRMED.name)
        proposalDao.upsertProposal(confirmed)
        val slot = dao.getSlot(entity.slotId) ?: error("Slot not found")
        dao.upsertSlot(
            slot.copy(
                occupancy = EventOccupancy.MEETING.name,
                title = "Встреча",
                note = entity.body,
            ),
        )
        proposalDao.upsertParticipant(
            MeetingParticipantEntity(
                id = UUID.randomUUID().toString(),
                slotId = entity.slotId,
                displayName = "Вы",
                joinedAtEpochMs = Instant.now().toEpochMilli(),
                isMe = true,
            ),
        )
        proposalDao.upsertParticipant(
            MeetingParticipantEntity(
                id = UUID.randomUUID().toString(),
                slotId = entity.slotId,
                displayName = entity.authorName,
                joinedAtEpochMs = Instant.now().toEpochMilli(),
                isMe = false,
            ),
        )
        pushInApp(
            title = "Встреча подтверждена",
            body = "${entity.authorName}: ${entity.body}",
        )
        return toProposalDomain(confirmed)
    }

    suspend fun declineProposal(proposalId: String): SlotProposal {
        val entity = proposalDao.getProposal(proposalId)
            ?: error("Proposal not found")
        val declined = entity.copy(status = ProposalStatus.DECLINED.name)
        proposalDao.upsertProposal(declined)
        pushInApp(
            title = "Предложение отклонено",
            body = entity.body,
        )
        return toProposalDomain(declined)
    }

    suspend fun joinMeeting(slotId: String): MeetingParticipant {
        val slot = dao.getSlot(slotId)?.let(CalendarLocalMapper::toDomain)
            ?: error("Slot not found")
        if (slot.occupancy != EventOccupancy.MEETING) {
            error("Join only for confirmed meetings")
        }
        proposalDao.getMyParticipation(slotId)?.let { existing ->
            return toParticipantDomain(existing)
        }
        val participant = MeetingParticipantEntity(
            id = UUID.randomUUID().toString(),
            slotId = slotId,
            displayName = "Вы",
            joinedAtEpochMs = Instant.now().toEpochMilli(),
            isMe = true,
        )
        proposalDao.upsertParticipant(participant)
        pushInApp(
            title = "Вы присоединились",
            body = slot.title ?: "Встреча",
        )
        return toParticipantDomain(participant)
    }

    suspend fun markNotificationsRead() {
        proposalDao.markAllRead()
    }

    private suspend fun pushInApp(
        title: String,
        body: String,
    ) {
        val entity = NotificationEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            body = body,
            createdAtEpochMs = Instant.now().toEpochMilli(),
            isRead = false,
        )
        proposalDao.upsertNotification(entity)
        notifications.post(
            id = notifyId.incrementAndGet(),
            title = title,
            body = body,
        )
    }

    private fun toProposalDomain(entity: ProposalEntity): SlotProposal =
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

    private fun toParticipantDomain(entity: MeetingParticipantEntity): MeetingParticipant =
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
            val dayEvents = events.filter { it.startAt.atZone(zone).toLocalDate() == date }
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
