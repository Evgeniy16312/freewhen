package com.freewhen.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freewhen.data.notify.PushTokenRegistrar
import com.freewhen.domain.auth.usecase.ObserveForcedLogoutUseCase
import com.freewhen.domain.auth.usecase.ResolveBootSessionUseCase
import com.freewhen.navigation.AuthRoutes
import com.freewhen.navigation.MainRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    private val resolveBootSessionUseCase: ResolveBootSessionUseCase,
    private val observeForcedLogoutUseCase: ObserveForcedLogoutUseCase,
    private val pushTokenRegistrar: PushTokenRegistrar,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<String?>(null)
    val startDestination: StateFlow<String?> = _startDestination.asStateFlow()

    private val _forceAuth = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val forceAuth: SharedFlow<Unit> = _forceAuth.asSharedFlow()

    init {
        viewModelScope.launch {
            val session = runCatching { resolveBootSessionUseCase() }.getOrNull()
            _startDestination.value = if (session != null) {
                pushTokenRegistrar.syncInBackground()
                MainRoutes.Root.route
            } else {
                AuthRoutes.Root.route
            }
        }
        viewModelScope.launch {
            observeForcedLogoutUseCase().collect {
                _forceAuth.emit(Unit)
            }
        }
    }
}
