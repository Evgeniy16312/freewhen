package com.freewhen.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freewhen.core.either.collectEither
import com.freewhen.domain.auth.usecase.GetSessionUseCase
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    private val getSessionUseCase: GetSessionUseCase,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<String?>(null)
    val startDestination: StateFlow<String?> = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            getSessionUseCase().collectEither(
                onLeft = {
                    _startDestination.value = AuthRoutes.Root.route
                },
                onRight = { session ->
                    _startDestination.value = if (session != null) {
                        MainRoutes.Root.route
                    } else {
                        AuthRoutes.Root.route
                    }
                },
            )
        }
    }
}
