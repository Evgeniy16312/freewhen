package com.freewhen.data.remote

import com.freewhen.data.local.LocalDataWiper
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * When the access token is rejected (deleted account, expired JWT, etc.),
 * wipe local session/cache and emit so UI can open auth.
 */
@Singleton
class SessionInvalidator @Inject constructor(
    private val localDataWiper: LocalDataWiper,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val wiping = AtomicBoolean(false)
    private val mutex = Mutex()

    private val _forcedLogout = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
    )
    val forcedLogout: SharedFlow<Unit> = _forcedLogout.asSharedFlow()

    /** Fire-and-forget from OkHttp interceptor thread. */
    fun onUnauthorized() {
        if (!wiping.compareAndSet(false, true)) return
        scope.launch {
            try {
                wipeAndEmit()
            } finally {
                wiping.set(false)
            }
        }
    }

    /** Boot / explicit validation path. */
    suspend fun invalidateNow() {
        mutex.withLock {
            wipeAndEmit()
        }
    }

    private suspend fun wipeAndEmit() {
        runCatching { localDataWiper.wipeAll() }
        _forcedLogout.emit(Unit)
    }
}
