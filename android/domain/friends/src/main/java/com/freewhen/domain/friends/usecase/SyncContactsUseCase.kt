package com.freewhen.domain.friends.usecase

import com.freewhen.core.either.Either
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.core.either.MessageError
import com.freewhen.domain.friends.model.Friend
import com.freewhen.domain.friends.repository.DeviceContactsRepository
import com.freewhen.domain.friends.repository.FriendsRepository
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

interface SyncContactsUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<List<Friend>>

    companion object {
        const val CONTACTS_PERMISSION_REQUIRED = ErrorCodes.CONTACTS_PERMISSION_REQUIRED
    }
}

class SyncContactsUseCaseImpl @Inject constructor(
    private val repository: FriendsRepository,
    private val deviceContactsRepository: DeviceContactsRepository,
) : SyncContactsUseCase {
    override fun invoke(): FlowBaseErrorWrapper<List<Friend>> = flow {
        if (!deviceContactsRepository.hasReadPermission()) {
            emit(Either.Left(MessageError(ErrorCodes.CONTACTS_PERMISSION_REQUIRED)))
            return@flow
        }
        val contacts = deviceContactsRepository.readContacts()
        val ownLineNumbers = deviceContactsRepository.readOwnLineNumbers()
        repository.syncFromDeviceContacts(
            contacts = contacts,
            ownLineNumbers = ownLineNumbers,
        ).collect { emit(it) }
    }
}
