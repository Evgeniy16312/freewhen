package com.freewhen.data.local

import com.freewhen.data.local.entity.FriendEntity
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.friends.hash.ContactHasher

object FriendsSeedData {

    fun defaults(): List<FriendEntity> =
        listOf(
            FriendEntity(
                id = "anna",
                displayName = "Анна",
                phoneHash = ContactHasher.hashPhone("+79001112233"),
                todayHint = "свободна вечером",
                grant = FriendGrant.FULL.name,
                mutual = true,
            ),
            FriendEntity(
                id = "maxim",
                displayName = "Максим",
                phoneHash = ContactHasher.hashPhone("+79005556677"),
                todayHint = "занят сегодня",
                grant = FriendGrant.FREE_BUSY.name,
                mutual = true,
            ),
            FriendEntity(
                id = "olga",
                displayName = "Ольга",
                phoneHash = ContactHasher.hashPhone("+79008889900"),
                todayHint = "свободна днём",
                grant = FriendGrant.FULL.name,
                mutual = true,
            ),
        )
}
