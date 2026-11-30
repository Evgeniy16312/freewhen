package com.freewhen.domain.friends.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.friends.model.Friend

interface FriendsRepository {
    fun observeFriends(): FlowBaseErrorWrapper<List<Friend>>

    fun syncContactHashes(hashes: List<String>): FlowBaseErrorWrapper<List<Friend>>

    fun getFriend(friendId: String): FlowBaseErrorWrapper<Friend?>
}
