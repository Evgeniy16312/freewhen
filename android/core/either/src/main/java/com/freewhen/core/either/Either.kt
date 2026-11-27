package com.freewhen.core.either

sealed class Either<out L, out R> {
    data class Left<out L>(val value: L) : Either<L, Nothing>()
    data class Right<out R>(val value: R) : Either<Nothing, R>()

    val isLeft: Boolean get() = this is Left
    val isRight: Boolean get() = this is Right

    fun leftOrNull(): L? = (this as? Left)?.value
    fun rightOrNull(): R? = (this as? Right)?.value
}

inline fun <L, R> Either<L, R>.fold(
    onLeft: (L) -> Unit,
    onRight: (R) -> Unit,
) {
    when (this) {
        is Either.Left -> onLeft(value)
        is Either.Right -> onRight(value)
    }
}
