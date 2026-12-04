package com.freewhen.app.sync

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.freewhen.domain.calendar.usecase.SyncDeviceBusyUseCase
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Soft busy import when the app returns to foreground (TTL inside [SyncDeviceBusyUseCase.syncIfDue]).
 */
@Singleton
class DeviceBusySyncForegroundWatcher @Inject constructor(
    private val syncDeviceBusyUseCase: SyncDeviceBusyUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    fun start() {
        if (started) return
        started = true
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    scope.launch {
                        runCatching { syncDeviceBusyUseCase.syncIfDue() }
                    }
                }
            },
        )
    }
}
