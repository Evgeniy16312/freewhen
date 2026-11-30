package com.freewhen.domain.friends.model

import com.freewhen.domain.calendar.model.FriendGrant

data class Friend(
    val id: String,
    val displayName: String,
    val phoneHash: String,
    val todayHint: String,
    val grant: FriendGrant = FriendGrant.FULL,
    val mutual: Boolean = true,
)
