package com.freewhen.data.repository.friends

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.data.local.dao.FriendsDao
import com.freewhen.data.local.entity.FriendEntity
import com.freewhen.data.remote.api.ContactMatchDto
import com.freewhen.data.remote.api.ContactsApi
import com.freewhen.data.remote.api.ContactsSyncRequestDto
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.friends.hash.ContactHasher
import com.freewhen.domain.friends.model.ContactSource
import com.freewhen.domain.friends.model.DeviceContact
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
    private val contactsApi: ContactsApi,
) : FriendsRepository {

    private val purgeMutex = Mutex()
    private var mockPurged = false

    override fun observeFriends(): FlowBaseErrorWrapper<List<Friend>> = flow {
        purgeLegacyMockFriends()
        friendsDao.observeFriends()
            .map { list -> Either.Right(list.map(::toDomain)) }
            .collect { emit(it) }
    }

    override fun syncFromDeviceContacts(
        contacts: List<DeviceContact>,
    ): FlowBaseErrorWrapper<List<Friend>> = flow {
        purgeLegacyMockFriends()
        val uniqueContacts = contacts.distinctBy {
            ContactHasher.normalizePhone(it.phoneNumber)
        }
        val hashes = uniqueContacts
            .map { ContactHasher.hashPhone(it.phoneNumber) }
            .distinct()

        val matchByHash = fetchServerMatches(hashes)
            .mapNotNull { match -> match.phoneHash?.let { hash -> hash to match } }
            .toMap()

        val entities = uniqueContacts.map { contact ->
            val phoneHash = ContactHasher.hashPhone(contact.phoneNumber)
            val match = matchByHash[phoneHash]
            if (match != null) {
                FriendEntity(
                    id = match.userId,
                    displayName = match.displayName.ifBlank { contact.displayName },
                    phoneHash = phoneHash,
                    todayHint = match.todayHint?.takeIf { it.isNotBlank() }
                        ?: sourceHint(contact),
                    grant = match.grant
                        ?.let { runCatching { FriendGrant.valueOf(it) }.getOrNull() }
                        ?.name
                        ?: FriendGrant.FULL.name,
                    mutual = match.mutual,
                )
            } else {
                FriendEntity(
                    id = "local_${ContactHasher.normalizePhone(contact.phoneNumber)}",
                    displayName = contact.displayName,
                    phoneHash = phoneHash,
                    todayHint = sourceHint(contact),
                    grant = FriendGrant.NONE.name,
                    mutual = false,
                )
            }
        }.sortedBy { it.displayName.lowercase() }

        friendsDao.clear()
        if (entities.isNotEmpty()) {
            friendsDao.upsertAll(entities)
        }
        emit(Either.Right(entities.map(::toDomain)))
    }

    override fun getFriend(friendId: String): FlowBaseErrorWrapper<Friend?> = flow {
        purgeLegacyMockFriends()
        emit(Either.Right(friendsDao.getFriend(friendId)?.let(::toDomain)))
    }

    private suspend fun fetchServerMatches(hashes: List<String>): List<ContactMatchDto> {
        if (hashes.isEmpty()) return emptyList()
        return runCatching {
            contactsApi.syncContacts(ContactsSyncRequestDto(hashes = hashes)).matches
        }.getOrDefault(emptyList())
    }

    private suspend fun purgeLegacyMockFriends() {
        if (mockPurged) return
        purgeMutex.withLock {
            if (mockPurged) return
            friendsDao.deleteByIds(LEGACY_MOCK_IDS)
            mockPurged = true
        }
    }

    private fun sourceHint(contact: DeviceContact): String =
        when (contact.source) {
            ContactSource.SIM -> "контакт с SIM"
            ContactSource.ACCOUNT ->
                contact.accountLabel?.let { "аккаунт: $it" } ?: "из аккаунта"
            ContactSource.DEVICE -> "с телефона"
        }

    private fun toDomain(entity: FriendEntity): Friend =
        Friend(
            id = entity.id,
            displayName = entity.displayName,
            phoneHash = entity.phoneHash,
            todayHint = entity.todayHint,
            grant = runCatching { FriendGrant.valueOf(entity.grant) }.getOrDefault(FriendGrant.NONE),
            mutual = entity.mutual,
        )

    private companion object {
        val LEGACY_MOCK_IDS = listOf("anna", "maxim", "olga")
    }
}
