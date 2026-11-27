package com.freewhen.feature.auth.presentation.mapper

import android.content.Context
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError
import com.freewhen.feature.auth.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ErrorUiMapper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    operator fun invoke(error: BaseError): String =
        when (error) {
            is MessageError -> error.message
            is ThrowableError ->
                error.throwable.message
                    ?: context.getString(R.string.auth_load_error)
            else -> context.getString(R.string.auth_load_error)
        }
}
