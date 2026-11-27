package com.freewhen.ui.mvi

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

abstract class MviViewModel<
    S : MviState,
    A : MviAction,
    I : MviIntent,
    E : MviEffect,
    D : IntentDelegate<A, E>,
>(
    initState: S,
    private val reducer: Reducer<A, S>,
    protected val delegate: D,
) : ViewModel() {

    var viewState: S by mutableStateOf(initState)
        private set

    val effect: Flow<E> = delegate.effects

    init {
        delegate.attach(viewModelScope)
        viewModelScope.launch {
            delegate.actions.collect { action ->
                viewState = reducer(action, viewState)
            }
        }
    }

    fun onIntent(intent: I) {
        handleIntent(intent)
    }

    protected abstract fun handleIntent(intent: I)

    override fun onCleared() {
        delegate.detach()
        super.onCleared()
    }
}
