package com.freewhen.domain.friends.usecase

import com.freewhen.core.either.FlowBaseErrorWrapper
import com.freewhen.domain.friends.model.Friend
import com.freewhen.domain.friends.repository.FriendsRepository
import javax.inject.Inject

interface ObserveFriendsUseCase {
    operator fun invoke(): FlowBaseErrorWrapper<List<Friend>>
}

class ObserveFriendsUseCaseImpl @Inject constructor(
    private val repository: FriendsRepository,
) : ObserveFriendsUseCase {
    override fun invoke(): FlowBaseErrorWrapper<List<Friend>> = repository.observeFriends()
}
