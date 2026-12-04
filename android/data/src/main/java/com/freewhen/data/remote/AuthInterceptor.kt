package com.freewhen.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenHolder: AuthTokenHolder,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        // Keep an explicit Authorization (e.g. busy-sync snapshot) so logout mid-flight
        // cannot retarget the request onto another account's token.
        if (!original.header("Authorization").isNullOrBlank()) {
            return chain.proceed(original)
        }
        val token = tokenHolder.get()
        val request = if (token.isNullOrBlank()) {
            original
        } else {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
