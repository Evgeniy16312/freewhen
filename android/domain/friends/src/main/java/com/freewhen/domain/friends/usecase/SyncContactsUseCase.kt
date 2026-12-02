package com.freewhen.domain.friends.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.friends.hash.ContactHasher
import com.freewhen.domain.friends.model.Friend
import com.freewhen.domain.friends.repository.DeviceContactsRepository
import com.freewhen.domain.friends.repository.FriendsRepository
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

interface SyncContactsUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<List<Friend>>

    companion object {
        const val CONTACTS_PERMISSION_REQUIRED = "CONTACTS_PERMISSION_REQUIRED"
    }
}

class SyncContactsUseCaseImpl @Inject constructor(
    private val repository: FriendsRepository,
    private val deviceContactsRepository: DeviceContactsRepository,
) : SyncContactsUseCase {
    override fun invoke(): FlowBaseErrorWrapper<List<Friend>> = flow {
        if (!deviceContactsRepository.hasReadPermission()) {
            emit(Either.Left(MessageError(SyncContactsUseCase.CONTACTS_PERMISSION_REQUIRED)))
            return@flow
        }
        val hashes = deviceContactsRepository.readPhoneNumbers()
            .map { ContactHasher.hashPhone(it) }
            .distinct()
        repository.syncContactHashes(hashes).collect { emit(it) }
    }
}
