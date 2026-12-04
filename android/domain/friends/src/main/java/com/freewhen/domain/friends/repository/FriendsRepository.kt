package com.freewhen.domain.friends.repository

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.friends.model.DeviceContact
import com.freewhen.domain.friends.model.Friend

interface FriendsRepository {
    fun observeFriends(): FlowBaseErrorWrapper<List<Friend>>

    fun syncFromDeviceContacts(
        contacts: List<DeviceContact>,
        ownLineNumbers: List<String> = emptyList(),
    ): FlowBaseErrorWrapper<List<Friend>>

    fun getFriend(friendId: String): FlowBaseErrorWrapper<Friend?>
}
