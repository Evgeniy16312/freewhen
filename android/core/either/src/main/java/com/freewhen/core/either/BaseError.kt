package com.freewhen.core.either

sealed interface BaseError

data class ThrowableError(
    val throwable: Throwable,
) : BaseError

data class MessageError(
    val message: String,
) : BaseError
