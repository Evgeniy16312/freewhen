package com.freewhen.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On 401 from protected API routes, clear local session so the app returns to auth
 * instead of crashing / looping on a deleted account.
 */
@Singleton
class UnauthorizedInterceptor @Inject constructor(
    private val sessionInvalidator: SessionInvalidator,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (response.code == 401 && shouldInvalidate(request.url.encodedPath)) {
            sessionInvalidator.onUnauthorized()
        }
        return response
    }

    private fun shouldInvalidate(path: String): Boolean {
        // Login/register/refresh failures are not "session died".
        if (path.startsWith("/v1/auth/")) return false
        if (path == "/health" || path.startsWith("/admin")) return false
        return true
    }
}
