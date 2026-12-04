package com.freewhen.data.repository.calendar

import com.freewhen.core.either.Either
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.core.network.safeApiCall
import com.freewhen.data.local.AuthSessionStore
import com.freewhen.data.local.CalendarLocalDataSource
import com.freewhen.data.remote.api.CreateCommentRequestDto
import com.freewhen.data.remote.api.CreateEventRequestDto
import com.freewhen.data.remote.api.EventsApi
import com.freewhen.data.remote.api.PatchEventRequestDto
import com.freewhen.data.remote.api.ReadNotificationsRequestDto
import com.freewhen.data.remote.api.SetDayNoteRequestDto
import com.freewhen.data.remote.api.SocialApi
import com.freewhen.data.remote.mapper.EventDtoMapper
import com.freewhen.data.remote.mapper.SocialDtoMapper
import com.freewhen.domain.calendar.model.AppNotification
import com.freewhen.domain.calendar.model.CalendarEvent
import com.freewhen.domain.calendar.model.Comment
import com.freewhen.domain.calendar.model.CommentTarget
import com.freewhen.domain.calendar.model.DayMarker
import com.freewhen.domain.calendar.model.EventOccupancy
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.calendar.model.MeetingParticipant
import com.freewhen.domain.calendar.model.SlotProposal
import com.freewhen.domain.calendar.model.SlotVisibility
import com.freewhen.domain.calendar.repository.CalendarRepository
import com.freewhen.domain.calendar.repository.DaySnapshot
import com.freewhen.domain.calendar.repository.SlotThreadSnapshot
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val local: CalendarLocalDataSource,
    private val eventsApi: EventsApi,
    private val socialApi: SocialApi,
    private val sessionStore: AuthSessionStore,
) : CalendarRepository {

    private val zone = ZoneId.systemDefault()
    private val syncMutex = Mutex()
    /** cacheKey → epoch millis последней успешной синхронизации */
    private val syncedAtMs = mutableMapOf<String, Long>()
    private var notificationsSynced = false

    override fun observeMonthMarkers(
        month: YearMonth,
        asViewer: Boolean,
        grant: FriendGrant,
        ownerUserId: String?,
    ): FlowBaseErrorWrapper<List<DayMarker>> =
        flow {
            val ownerId = resolveOwnerId(ownerUserId)
            // Кэш сразу на экран; сеть обновляет Room в фоне (без пустого шиммера).
            coroutineScope {
                launch { syncOwnerCalendar(ownerId, month, force = asViewer) }
                local.observeMonthMarkers(ownerId, month, asViewer, grant)
                    .map { Either.Right(it) }
                    .collect { emit(it) }
            }
        }

    override fun observeDaySnapshot(
        day: LocalDate,
        asViewer: Boolean,
        grant: FriendGrant,
        ownerUserId: String?,
    ): FlowBaseErrorWrapper<DaySnapshot> =
        flow {
            val ownerId = resolveOwnerId(ownerUserId)
            coroutineScope {
                launch { syncOwnerCalendar(ownerId, YearMonth.from(day), force = asViewer) }
                local.observeDaySnapshot(ownerId, day, asViewer, grant)
                    .map { Either.Right(it) }
                    .collect { emit(it) }
            }
        }

    override fun refreshOwnerCalendar(
        month: YearMonth,
        ownerUserId: String?,
        force: Boolean,
    ): FlowBaseErrorWrapper<Unit> = flow {
        val ownerId = resolveOwnerId(ownerUserId)
        syncOwnerCalendar(ownerId, month, force = force)
        emit(Either.Right(Unit))
    }

    override fun observeEventsForDay(day: LocalDate): FlowBaseErrorWrapper<List<CalendarEvent>> =
        observeEventsBetween(day, day)

    override fun observeEventsBetween(
        fromInclusive: LocalDate,
        toInclusive: LocalDate,
    ): FlowBaseErrorWrapper<List<CalendarEvent>> =
        flow {
            val ownerId = resolveOwnerId(null)
            val from = minOf(fromInclusive, toInclusive)
            val to = maxOf(fromInclusive, toInclusive)
            val rangeStart = from.atStartOfDay(zone).toInstant()
            val rangeEnd = to.plusDays(1).atStartOfDay(zone).toInstant()
            coroutineScope {
                launch {
                    var month = YearMonth.from(from)
                    val lastMonth = YearMonth.from(to)
                    while (!month.isAfter(lastMonth)) {
                        syncOwnerCalendar(ownerId, month)
                        month = month.plusMonths(1)
                    }
                }
                local.observeSlotsBetween(ownerId, rangeStart, rangeEnd)
                    .map { Either.Right(it) }
                    .collect { emit(it) }
            }
        }

    override fun observeDayNote(day: LocalDate): FlowBaseErrorWrapper<String> =
        readyFlow {
            val ownerId = resolveOwnerId(null)
            local.observeNote(ownerId, day).map { Either.Right(it) }
        }

    override fun setDayNote(
        day: LocalDate,
        note: String,
    ): FlowBaseErrorWrapper<Unit> = flow {
        val ownerId = myOwnerIdOrNull()
        if (ownerId == null) {
            emit(Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED)))
            return@flow
        }
        val date = day.format(DateTimeFormatter.ISO_LOCAL_DATE)
        when (
            val remote = safeApiCall {
                eventsApi.putMyDayNote(date, SetDayNoteRequestDto(note = note))
            }
        ) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.NOTE_SAVE_FAILED)))
            is Either.Right -> {
                local.setNote(ownerId, day, remote.value.note)
                emit(Either.Right(Unit))
            }
        }
    }

    override fun createEvent(
        startAt: java.time.Instant,
        endAt: java.time.Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
        visibility: SlotVisibility,
    ): FlowBaseErrorWrapper<CalendarEvent> = flow {
        if (!endAt.isAfter(startAt)) {
            emit(Either.Left(MessageError(ErrorCodes.EVENT_END_BEFORE_START)))
            return@flow
        }
        if (occupancy == EventOccupancy.MEETING) {
            emit(Either.Left(MessageError(ErrorCodes.MEETING_VIA_PROPOSAL_ONLY)))
            return@flow
        }
        val ownerId = myOwnerIdOrNull()
        if (ownerId == null) {
            emit(Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED)))
            return@flow
        }
        when (
            val remote = safeApiCall {
                eventsApi.createMyEvent(
                    CreateEventRequestDto(
                        startAt = startAt.toString(),
                        endAt = endAt.toString(),
                        occupancy = EventDtoMapper.occupancyToApi(occupancy),
                        visibility = EventDtoMapper.visibilityToApi(visibility),
                        title = title.orEmpty(),
                        note = note.orEmpty(),
                    ),
                )
            }
        ) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.EVENT_CREATE_FAILED)))
            is Either.Right -> {
                val event = EventDtoMapper.toDomain(remote.value)
                // Mutex: параллельный sync не должен replace'ом стереть только что созданное.
                syncMutex.withLock {
                    local.upsertEvent(ownerId, event)
                    invalidateSyncCache(ownerId)
                }
                emit(Either.Right(event))
            }
        }
    }

    override fun updateEvent(
        eventId: String,
        startAt: java.time.Instant,
        endAt: java.time.Instant,
        occupancy: EventOccupancy,
        title: String?,
        note: String?,
        visibility: SlotVisibility,
    ): FlowBaseErrorWrapper<CalendarEvent> = flow {
        if (!endAt.isAfter(startAt)) {
            emit(Either.Left(MessageError(ErrorCodes.EVENT_END_BEFORE_START)))
            return@flow
        }
        val ownerId = myOwnerIdOrNull()
        if (ownerId == null) {
            emit(Either.Left(MessageError(ErrorCodes.AUTH_REQUIRED)))
            return@flow
        }
        when (
            val remote = safeApiCall {
                eventsApi.patchMyEvent(
                    eventId = eventId,
                    body = PatchEventRequestDto(
                        startAt = startAt.toString(),
                        endAt = endAt.toString(),
                        occupancy = EventDtoMapper.occupancyToApi(occupancy),
                        visibility = EventDtoMapper.visibilityToApi(visibility),
                        title = title.orEmpty(),
                        note = note.orEmpty(),
                    ),
                )
            }
        ) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.EVENT_UPDATE_FAILED)))
            is Either.Right -> {
                val event = EventDtoMapper.toDomain(remote.value)
                syncMutex.withLock {
                    local.upsertEvent(ownerId, event)
                    invalidateSyncCache(ownerId)
                }
                emit(Either.Right(event))
            }
        }
    }

    override fun deleteEvent(eventId: String): FlowBaseErrorWrapper<Unit> = flow {
        when (val remote = safeApiCall { eventsApi.deleteMyEvent(eventId) }) {
            is Either.Left -> {
                syncMutex.withLock {
                    local.removeEvent(eventId)
                    invalidateSyncCache(myOwnerIdOrNull())
                }
                emit(Either.Left(mapError(remote.value, ErrorCodes.EVENT_DELETE_FAILED)))
            }
            is Either.Right -> {
                syncMutex.withLock {
                    local.removeEvent(eventId)
                    invalidateSyncCache(myOwnerIdOrNull())
                }
                emit(Either.Right(Unit))
            }
        }
    }

    override fun observeComments(target: CommentTarget): FlowBaseErrorWrapper<List<Comment>> =
        readyFlow {
            syncComments(target)
            local.observeComments(target).map { Either.Right(it) }
        }

    override fun observeSlotThread(slotId: String): FlowBaseErrorWrapper<SlotThreadSnapshot> =
        readyFlow {
            syncSlotThread(slotId)
            local.observeSlotThread(slotId).map { Either.Right(it) }
        }

    override fun addComment(
        target: CommentTarget,
        body: String,
    ): FlowBaseErrorWrapper<Comment> = flow {
        if (body.isBlank()) {
            emit(Either.Left(MessageError(ErrorCodes.COMMENT_EMPTY)))
            return@flow
        }
        when (
            val remote = safeApiCall {
                socialApi.createComment(
                    CreateCommentRequestDto(
                        targetType = SocialDtoMapper.apiTargetType(target),
                        targetKey = SocialDtoMapper.apiTargetKey(target),
                        body = body.trim(),
                        asProposal = target is CommentTarget.Slot,
                    ),
                )
            }
        ) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.COMMENT_SEND_FAILED)))
            is Either.Right -> {
                val comment = SocialDtoMapper.commentToDomain(remote.value)
                local.upsertComment(comment)
                if (target is CommentTarget.Slot) {
                    syncSlotThread(target.slotId)
                }
                emit(Either.Right(comment))
            }
        }
    }

    override fun confirmProposal(proposalId: String): FlowBaseErrorWrapper<SlotProposal> = flow {
        when (val remote = safeApiCall { socialApi.confirmProposal(proposalId) }) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.PROPOSAL_CONFIRM_FAILED)))
            is Either.Right -> {
                val proposal = SocialDtoMapper.proposalToDomain(remote.value)
                local.upsertProposal(SocialDtoMapper.proposalToEntity(remote.value))
                myOwnerIdOrNull()?.let { syncOwnerCalendar(it, YearMonth.now(), force = true) }
                syncSlotThread(proposal.slotId)
                emit(Either.Right(proposal))
            }
        }
    }

    override fun declineProposal(proposalId: String): FlowBaseErrorWrapper<SlotProposal> = flow {
        when (val remote = safeApiCall { socialApi.declineProposal(proposalId) }) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.PROPOSAL_DECLINE_FAILED)))
            is Either.Right -> {
                val proposal = SocialDtoMapper.proposalToDomain(remote.value)
                local.upsertProposal(SocialDtoMapper.proposalToEntity(remote.value))
                emit(Either.Right(proposal))
            }
        }
    }

    override fun joinMeeting(slotId: String): FlowBaseErrorWrapper<MeetingParticipant> = flow {
        when (val remote = safeApiCall { socialApi.joinMeeting(slotId) }) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.MEETING_JOIN_FAILED)))
            is Either.Right -> {
                val participant = SocialDtoMapper.participantToDomain(remote.value)
                local.upsertParticipant(SocialDtoMapper.participantToEntity(remote.value))
                emit(Either.Right(participant))
            }
        }
    }

    override fun observeNotifications(): FlowBaseErrorWrapper<List<AppNotification>> =
        readyFlow {
            syncNotifications()
            local.observeNotifications().map { Either.Right(it) }
        }

    override fun markNotificationsRead(): FlowBaseErrorWrapper<Unit> = flow {
        when (
            val remote = safeApiCall {
                socialApi.markNotificationsRead(ReadNotificationsRequestDto(ids = emptyList()))
            }
        ) {
            is Either.Left -> emit(Either.Left(mapError(remote.value, ErrorCodes.NOTIFICATION_READ_FAILED)))
            is Either.Right -> {
                local.markNotificationsRead()
                emit(Either.Right(Unit))
            }
        }
    }

    private fun <T> readyFlow(
        block: suspend () -> FlowBaseErrorWrapper<T>,
    ): FlowBaseErrorWrapper<T> = flow {
        block().collect { emit(it) }
    }

    private suspend fun resolveOwnerId(ownerUserId: String?): String {
        if (!ownerUserId.isNullOrBlank()) return ownerUserId
        return sessionStore.getSession()?.userId?.takeIf { it.isNotBlank() } ?: "me"
    }

    private suspend fun myOwnerIdOrNull(): String? =
        sessionStore.getSession()?.userId?.takeIf { it.isNotBlank() }

    private fun invalidateSyncCache(ownerId: String?) {
        if (ownerId.isNullOrBlank()) {
            syncedAtMs.clear()
            return
        }
        syncedAtMs.keys.removeAll { it.startsWith("$ownerId:") || it.startsWith("me:") }
    }

    private fun isSyncFresh(cacheKey: String): Boolean {
        val at = syncedAtMs[cacheKey] ?: return false
        return (System.currentTimeMillis() - at) < SYNC_TTL_MS
    }

    private suspend fun syncOwnerCalendar(
        ownerId: String,
        month: YearMonth,
        force: Boolean = false,
    ) {
        val session = sessionStore.getSession()
        if (session == null || session.accessToken.isBlank()) return
        val cacheKey = "$ownerId:${month.year}-${month.monthValue}"
        if (!force && isSyncFresh(cacheKey)) return
        syncMutex.withLock {
            if (!force && isSyncFresh(cacheKey)) return
            val from = month.minusMonths(1).atDay(1)
            val to = month.plusMonths(1).atEndOfMonth()
            val fromIso = from.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val toIso = to.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val myId = session.userId
            val eventsResult = if (ownerId == myId || ownerId == "me") {
                safeApiCall { eventsApi.listMyEvents(fromIso, toIso) }
            } else {
                safeApiCall { eventsApi.listUserEvents(ownerId, fromIso, toIso) }
            }
            var eventsOk = false
            when (eventsResult) {
                is Either.Right -> {
                    val events = eventsResult.value.events.map(EventDtoMapper::toDomain)
                    local.replaceOwnerEvents(ownerId, events)
                    eventsOk = true
                }
                is Either.Left -> Unit
            }
            val daysResult = if (ownerId == myId || ownerId == "me") {
                safeApiCall { eventsApi.listMyDays(fromIso, toIso) }
            } else {
                safeApiCall { eventsApi.listUserDays(ownerId, fromIso, toIso) }
            }
            when (daysResult) {
                is Either.Right -> {
                    val notes = daysResult.value.days.mapNotNull { dayNote ->
                        runCatching { LocalDate.parse(dayNote.date) to dayNote.note }.getOrNull()
                    }.toMap()
                    local.replaceOwnerNotes(ownerId, notes)
                }
                is Either.Left -> Unit
            }
            // Only TTL-cache successful event pulls — failed sync must retry.
            if (eventsOk) {
                syncedAtMs[cacheKey] = System.currentTimeMillis()
            }
        }
    }

    private companion object {
        /** Свой календарь можно не дёргать чаще; чужой / pull-to-refresh — force. */
        const val SYNC_TTL_MS = 20_000L
    }

    private suspend fun syncComments(target: CommentTarget) {
        val session = sessionStore.getSession() ?: return
        if (session.accessToken.isBlank()) return
        when (
            val remote = safeApiCall {
                socialApi.listComments(
                    targetType = SocialDtoMapper.apiTargetType(target),
                    targetKey = SocialDtoMapper.apiTargetKey(target),
                )
            }
        ) {
            is Either.Right -> {
                local.replaceComments(
                    target,
                    remote.value.comments.map(SocialDtoMapper::commentToDomain),
                )
            }
            is Either.Left -> Unit
        }
    }

    private suspend fun syncSlotThread(slotId: String) {
        syncComments(CommentTarget.Slot(slotId))
        when (val proposals = safeApiCall { socialApi.listEventProposals(slotId) }) {
            is Either.Right -> {
                local.replaceProposalsForSlot(
                    slotId,
                    proposals.value.proposals.map(SocialDtoMapper::proposalToEntity),
                )
            }
            is Either.Left -> Unit
        }
        when (val participants = safeApiCall { socialApi.listParticipants(slotId) }) {
            is Either.Right -> {
                local.replaceParticipantsForSlot(
                    slotId,
                    participants.value.participants.map(SocialDtoMapper::participantToEntity),
                )
            }
            is Either.Left -> Unit
        }
    }

    private suspend fun syncNotifications() {
        if (notificationsSynced) return
        syncMutex.withLock {
            if (notificationsSynced) return
            val session = sessionStore.getSession() ?: return
            if (session.accessToken.isBlank()) return
            when (val remote = safeApiCall { socialApi.listNotifications(unreadOnly = false) }) {
                is Either.Right -> {
                    local.replaceNotifications(
                        remote.value.notifications.map(SocialDtoMapper::notificationToEntity),
                    )
                    notificationsSynced = true
                }
                is Either.Left -> Unit
            }
        }
    }

    private fun mapError(
        error: com.freewhen.core.either.BaseError,
        fallback: String,
    ): com.freewhen.core.either.BaseError =
        when (error) {
            is MessageError -> error
            is ThrowableError -> MessageError(error.throwable.message ?: fallback)
            else -> MessageError(fallback)
        }
}
