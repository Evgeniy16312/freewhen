package com.freewhen.domain.calendar.model

/**
 * Уровень видимости слота для друзей (см. docs/PRIVACY_MODEL.md).
 * FRIENDS ≈ public_to_friends.
 */
enum class SlotVisibility {
    FRIENDS,
    FREE_BUSY,
    PRIVATE,
}
