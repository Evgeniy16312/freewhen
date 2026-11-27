package com.freewhen.core.either

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector

typealias FlowBaseErrorWrapper<T> = Flow<Either<BaseError, T>>

suspend fun <T> FlowBaseErrorWrapper<T>.collectEither(
    onStart: suspend () -> Unit = {},
    onLeft: suspend (BaseError) -> Unit,
    onRight: suspend (T) -> Unit,
) {
    onStart()
    collect { either ->
        when (either) {
            is Either.Left -> onLeft(either.value)
            is Either.Right -> onRight(either.value)
        }
    }
}

suspend fun <T> FlowCollector<Either<BaseError, T>>.emitRight(value: T) {
    emit(Either.Right(value))
}

suspend fun <T> FlowCollector<Either<BaseError, T>>.emitLeft(error: BaseError) {
    emit(Either.Left(error))
}
