package com.freewhen.core.network

import com.freewhen.core.either.BaseError
import com.freewhen.core.either.Either
import com.freewhen.core.either.ThrowableError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun <T> safeApiCall(
    block: suspend () -> T,
): Either<BaseError, T> = withContext(Dispatchers.IO) {
    try {
        Either.Right(block())
    } catch (throwable: Throwable) {
        Either.Left(ThrowableError(throwable))
    }
}
