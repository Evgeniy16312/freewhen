package com.freewhen.feature.auth.presentation.mapper

import android.content.Context
import com.freewhen.core.common.ErrorMessageResolver
import com.freewhen.core.either.BaseError
import com.freewhen.feature.auth.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ErrorUiMapper @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val resolver = ErrorMessageResolver(context)

    operator fun invoke(error: BaseError): String =
        resolver.resolve(error, R.string.auth_load_error)

    fun resolveMessage(messageOrCode: String): String =
        resolver.resolveRaw(messageOrCode, R.string.auth_load_error)
}
