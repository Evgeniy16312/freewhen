package com.freewhen.domain.friends.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.friends.hash.ContactHasher
import com.freewhen.domain.friends.model.Friend
import com.freewhen.domain.friends.repository.FriendsRepository
import javax.inject.Inject

interface SyncContactsUseCase {
    operator fun invoke(rawPhones: List<String>): FlowBaseErrorWrapper<List<Friend>>
}

class SyncContactsUseCaseImpl @Inject constructor(
    private val repository: FriendsRepository,
) : SyncContactsUseCase {
    override fun invoke(rawPhones: List<String>): FlowBaseErrorWrapper<List<Friend>> {
        val hashes = rawPhones
            .map { ContactHasher.hashPhone(it) }
            .distinct()
        return repository.syncContactHashes(hashes)
    }
}
