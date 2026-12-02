package com.freewhen.data.remote

import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthTokenHolder @Inject constructor() {
    private val accessToken = AtomicReference<String?>(null)

    fun set(token: String?) {
        accessToken.set(token?.takeIf { it.isNotBlank() })
    }

    fun get(): String? = accessToken.get()
}
