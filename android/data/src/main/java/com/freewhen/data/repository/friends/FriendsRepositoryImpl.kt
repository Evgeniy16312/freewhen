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
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FriendsRepositoryImpl @Inject constructor(
    private val friendsDao: FriendsDao,
    private val contactsApi: ContactsApi,
) : FriendsRepository {

    override fun observeFriends(): FlowBaseErrorWrapper<List<Friend>> = flow {
        refreshServerFriends()
        friendsDao.observeFriends()
            .map { list -> Either.Right(list.map(::toDomain)) }
            .collect { emit(it) }
    }

    override fun syncFromDeviceContacts(
        contacts: List<DeviceContact>,
    ): FlowBaseErrorWrapper<List<Friend>> = flow {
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
                        ?.let { runCatching { FriendGrant.valueOf(it.uppercase()) }.getOrNull() }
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
        emit(Either.Right(friendsDao.getFriend(friendId)?.let(::toDomain)))
    }

    private suspend fun refreshServerFriends() {
        val remote = runCatching { contactsApi.listFriends().friends }.getOrNull() ?: return
        if (remote.isEmpty()) {
            friendsDao.deleteByIds(LEGACY_MOCK_IDS)
            return
        }
        val entities = remote.map { match ->
            FriendEntity(
                id = match.userId,
                displayName = match.displayName,
                phoneHash = match.phoneHash.orEmpty(),
                todayHint = match.todayHint.orEmpty(),
                grant = match.grant
                    ?.let { runCatching { FriendGrant.valueOf(it.uppercase()) }.getOrNull() }
                    ?.name
                    ?: FriendGrant.NONE.name,
                mutual = match.mutual,
            )
        }
        // Keep local-only contacts; replace server friends by id upsert.
        friendsDao.upsertAll(entities)
        friendsDao.deleteByIds(LEGACY_MOCK_IDS)
    }

    private suspend fun fetchServerMatches(hashes: List<String>): List<ContactMatchDto> {
        if (hashes.isEmpty()) return emptyList()
        return runCatching {
            contactsApi.syncContacts(ContactsSyncRequestDto(hashes = hashes)).matches
        }.getOrDefault(emptyList())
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
