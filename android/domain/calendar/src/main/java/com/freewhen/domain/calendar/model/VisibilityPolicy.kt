package com.freewhen.domain.calendar.model

/**
 * Проекция слота/заметки для режима viewer.
 * Grant друга задаёт потолок; visibility слота может быть жёстче.
 */
enum class FriendGrant {
    FULL,
    FREE_BUSY,
    NONE,
}

data class ProjectedSlot(
    val event: CalendarEvent,
    val detailsVisible: Boolean,
    val commentsAllowed: Boolean,
)

object VisibilityPolicy {

    fun projectSlot(
        event: CalendarEvent,
        asViewer: Boolean,
        grant: FriendGrant = FriendGrant.FULL,
    ): ProjectedSlot? {
        if (!asViewer) {
            return ProjectedSlot(
                event = event,
                detailsVisible = true,
                commentsAllowed = true,
            )
        }
        if (grant == FriendGrant.NONE) return null

        val effective = effectiveVisibility(event.visibility, grant)
        return when (effective) {
            SlotVisibility.PRIVATE ->
                ProjectedSlot(
                    event = event.copy(
                        occupancy = if (event.occupancy == EventOccupancy.MEETING) {
                            EventOccupancy.BUSY
                        } else {
                            EventOccupancy.BUSY
                        },
                        title = null,
                        note = null,
                        visibility = SlotVisibility.PRIVATE,
                    ),
                    detailsVisible = false,
                    commentsAllowed = false,
                )
            SlotVisibility.FREE_BUSY ->
                ProjectedSlot(
                    event = event.copy(
                        title = null,
                        note = null,
                        visibility = SlotVisibility.FREE_BUSY,
                    ),
                    detailsVisible = false,
                    commentsAllowed = false,
                )
            SlotVisibility.FRIENDS ->
                ProjectedSlot(
                    event = event,
                    detailsVisible = true,
                    commentsAllowed = true,
                )
        }
    }

    fun projectDayNote(
        note: String,
        asViewer: Boolean,
        grant: FriendGrant = FriendGrant.FULL,
    ): String {
        if (!asViewer) return note
        return when (grant) {
            FriendGrant.FULL -> note
            FriendGrant.FREE_BUSY, FriendGrant.NONE -> ""
        }
    }

    /** Более строгий из visibility слота и потолка grant. */
    private fun effectiveVisibility(
        slot: SlotVisibility,
        grant: FriendGrant,
    ): SlotVisibility {
        val grantCap = when (grant) {
            FriendGrant.FULL -> SlotVisibility.FRIENDS
            FriendGrant.FREE_BUSY -> SlotVisibility.FREE_BUSY
            FriendGrant.NONE -> SlotVisibility.PRIVATE
        }
        return maxOf(slot, grantCap)
    }
}
