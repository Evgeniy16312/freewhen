package com.freewhen.data.repository.friends

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.data.local.FriendsSeedData
import com.freewhen.data.local.dao.FriendsDao
import com.freewhen.data.local.entity.FriendEntity
import com.freewhen.data.remote.api.ContactsApi
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.friends.model.Friend
import com.freewhen.domain.friends.repository.FriendsRepository
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FriendsRepositoryImpl @Inject constructor(
    private val friendsDao: FriendsDao,
    @Suppress("UnusedPrivateProperty")
    private val contactsApi: ContactsApi,
) : FriendsRepository {

    private val seedMutex = Mutex()
    private var seeded = false

    override fun observeFriends(): FlowBaseErrorWrapper<List<Friend>> = flow {
        ensureSeeded()
        friendsDao.observeFriends()
            .map { list -> Either.Right(list.map(::toDomain)) }
            .collect { emit(it) }
    }

    override fun syncContactHashes(hashes: List<String>): FlowBaseErrorWrapper<List<Friend>> = flow {
        ensureSeeded()
        // Локальный stub до бэка: матчим по хешу, иначе оставляем демо-список.
        val all = FriendsSeedData.defaults()
        val matched = if (hashes.isEmpty()) {
            all
        } else {
            val hits = all.filter { it.phoneHash in hashes.toSet() }
            hits.ifEmpty { all }
        }
        friendsDao.clear()
        friendsDao.upsertAll(matched)
        emit(Either.Right(matched.map(::toDomain)))
    }

    override fun getFriend(friendId: String): FlowBaseErrorWrapper<Friend?> = flow {
        ensureSeeded()
        emit(Either.Right(friendsDao.getFriend(friendId)?.let(::toDomain)))
    }

    private suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (friendsDao.count() == 0) {
                friendsDao.upsertAll(FriendsSeedData.defaults())
            }
            seeded = true
        }
    }

    private fun toDomain(entity: FriendEntity): Friend =
        Friend(
            id = entity.id,
            displayName = entity.displayName,
            phoneHash = entity.phoneHash,
            todayHint = entity.todayHint,
            grant = runCatching { FriendGrant.valueOf(entity.grant) }.getOrDefault(FriendGrant.FULL),
            mutual = entity.mutual,
        )
}
