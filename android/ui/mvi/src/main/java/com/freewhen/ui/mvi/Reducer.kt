package com.freewhen.ui.mvi

fun interface Reducer<A : MviAction, S : MviState> {
    operator fun invoke(action: A, state: S): S
}
