package com.freewhen.app

import android.app.Application
import com.freewhen.app.sync.DeviceBusySyncForegroundWatcher
import com.freewhen.data.notify.LocalNotificationPoster
import com.google.firebase.FirebaseApp
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FreeWhenApp : Application() {

    // Eager inject: creates the FCM notification channel at process start.
    @Inject lateinit var localNotificationPoster: LocalNotificationPoster

    @Inject lateinit var deviceBusySyncForegroundWatcher: DeviceBusySyncForegroundWatcher

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.FIREBASE_ENABLED) {
            runCatching { FirebaseApp.initializeApp(this) }
        }
        localNotificationPoster.warmUp()
        deviceBusySyncForegroundWatcher.start()
    }
}
