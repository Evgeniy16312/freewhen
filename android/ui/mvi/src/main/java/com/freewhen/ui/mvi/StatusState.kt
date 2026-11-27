package com.freewhen.ui.mvi

sealed interface StatusState<out T> {
    data object Idle : StatusState<Nothing>
    data object Loading : StatusState<Nothing>
    data class Success<T>(val data: T) : StatusState<T>
    data class Error(val message: String) : StatusState<Nothing>
}
