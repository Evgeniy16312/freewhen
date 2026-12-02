package com.freewhen.domain.auth.model

/**
 * Сборка-зависимая конфигурация auth.
 * [allowSkipAuth] — только в `dev`; на `prod` всегда false.
 * [allowStubGoogleAuth] — локальный stub Google без Credential Manager (dev без client id).
 */
data class AuthEnvironment(
    val allowSkipAuth: Boolean,
    val googleWebClientId: String,
    val allowStubGoogleAuth: Boolean,
) {
    val hasGoogleClientId: Boolean
        get() = googleWebClientId.isNotBlank()
}
