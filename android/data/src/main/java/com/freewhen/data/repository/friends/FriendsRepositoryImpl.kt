package com.freewhen.data.repository.friends

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.data.local.dao.FriendsDao
import com.freewhen.data.local.entity.FriendEntity
import com.freewhen.data.remote.api.ContactMatchDto
import com.freewhen.data.remote.api.ContactsApi
import com.freewhen.data.remote.api.ContactsSyncRequestDto
import com.freewhen.domain.auth.model.RuPhoneNumber
import com.freewhen.domain.auth.repository.AuthRepository
import com.freewhen.domain.calendar.model.FriendGrant
import com.freewhen.domain.friends.hash.ContactHasher
import com.freewhen.domain.friends.model.ContactSource
import com.freewhen.domain.friends.model.DeviceContact
import com.freewhen.domain.friends.model.Friend
import com.freewhen.domain.friends.repository.FriendsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FriendsRepositoryImpl @Inject constructor(
    private val friendsDao: FriendsDao,
    private val contactsApi: ContactsApi,
    private val authRepository: AuthRepository,
) : FriendsRepository {

    override fun observeFriends(): FlowBaseErrorWrapper<List<Friend>> = flow {
        refreshServerFriends()
        friendsDao.observeFriends()
            .map { list -> Either.Right(list.map(::toDomain)) }
            .collect { emit(it) }
    }

    override fun syncFromDeviceContacts(
        contacts: List<DeviceContact>,
        ownLineNumbers: List<String>,
    ): FlowBaseErrorWrapper<List<Friend>> = flow {
        // Identity: real GSM from SIM so the other side can match by their contact book.
        bindOwnLineNumber(ownLineNumbers)

        val uniqueContacts = contacts.distinctBy { contactKey(it) }
        val hashes = uniqueContacts
            .flatMap { contactHashes(it) }
            .distinct()

        val matches = fetchServerMatches(hashes)
        val matchByHash = mutableMapOf<String, ContactMatchDto>()
        for (match in matches) {
            match.phoneHash?.takeIf { it.isNotBlank() }?.let { matchByHash[it] = match }
            match.emailHash?.takeIf { it.isNotBlank() }?.let { matchByHash[it] = match }
        }

        val entities = uniqueContacts.map { contact ->
            val phoneHash = contact.phoneNumber.takeIf { it.isNotBlank() }
                ?.let(ContactHasher::hashPhone)
                .orEmpty()
            val contactHashes = contactHashes(contact)
            val match = contactHashes.firstNotNullOfOrNull { matchByHash[it] }
            if (match != null) {
                val grant = match.grant
                    ?.let { runCatching { FriendGrant.valueOf(it.uppercase()) }.getOrNull() }
                    ?: if (match.mutual) FriendGrant.FREE_BUSY else FriendGrant.NONE
                FriendEntity(
                    id = match.userId,
                    displayName = match.displayName.ifBlank { contact.displayName },
                    phoneHash = phoneHash.ifBlank { match.emailHash.orEmpty() },
                    todayHint = when {
                        match.todayHint?.isNotBlank() == true -> match.todayHint
                        match.mutual -> sourceHint(contact)
                        else -> ON_MYTIME_PENDING
                    },
                    grant = grant.name,
                    mutual = match.mutual,
                )
            } else {
                FriendEntity(
                    id = "local_${contactKey(contact)}",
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
                phoneHash = match.phoneHash.orEmpty().ifBlank { match.emailHash.orEmpty() },
                todayHint = match.todayHint.orEmpty(),
                grant = match.grant
                    ?.let { runCatching { FriendGrant.valueOf(it.uppercase()) }.getOrNull() }
                    ?.name
                    ?: FriendGrant.NONE.name,
                mutual = match.mutual,
            )
        }
        friendsDao.upsertAll(entities)
        friendsDao.deleteByIds(LEGACY_MOCK_IDS)
    }

    private suspend fun bindOwnLineNumber(ownLineNumbers: List<String>) {
        // Не перетираем номер из профиля: SIM только если телефон ещё не задан.
        val session = authRepository.getSession().first().rightOrNull()
        if (session == null || session.hasPhoneHash || session.localPhoneDigits.length == 10) {
            return
        }
        val e164 = ownLineNumbers
            .asSequence()
            .mapNotNull(RuPhoneNumber::toE164OrNull)
            .firstOrNull()
            ?: return
        runCatching { authRepository.updatePhoneNumber(e164).first() }
    }

    private suspend fun fetchServerMatches(hashes: List<String>): List<ContactMatchDto> {
        if (hashes.isEmpty()) return emptyList()
        return contactsApi.syncContacts(ContactsSyncRequestDto(hashes = hashes)).matches
    }

    private fun contactKey(contact: DeviceContact): String {
        val phone = ContactHasher.normalizePhone(contact.phoneNumber)
        if (phone.length >= 10) return "p:$phone"
        val email = contact.email?.let(ContactHasher::normalizeEmail).orEmpty()
        if (email.isNotBlank()) return "e:$email"
        return "id:${contact.contactId}"
    }

    private fun contactHashes(contact: DeviceContact): List<String> {
        val out = linkedSetOf<String>()
        if (contact.phoneNumber.isNotBlank()) {
            out += ContactHasher.hashVariants(contact.phoneNumber)
        }
        contact.email?.let(ContactHasher::hashEmail)?.let(out::add)
        return out.toList()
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
        const val ON_MYTIME_PENDING = "в MyTime · нужна синхронизация с двух сторон"
    }
}
