package com.freewhen.app.notify

import com.freewhen.data.notify.LocalNotificationPoster
import com.freewhen.data.notify.PushTokenRegistrar
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.absoluteValue

@AndroidEntryPoint
class FreeWhenFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var pushTokenRegistrar: PushTokenRegistrar
    @Inject lateinit var localNotificationPoster: LocalNotificationPoster

    override fun onNewToken(token: String) {
        pushTokenRegistrar.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Background + notification payload is shown by the system tray.
        // Foreground (or data-only) — post locally so the user still sees it.
        val title = message.notification?.title
            ?: message.data["title"]
            ?: titleForType(message.data["type"])
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["author_name"].orEmpty()
        if (title.isBlank() && body.isBlank()) return

        val id = (
            message.data["notification_id"]
                ?: message.data["comment_id"]
                ?: message.messageId
                ?: System.currentTimeMillis().toString()
            ).hashCode().absoluteValue

        localNotificationPoster.post(
            id = id,
            title = title.ifBlank { "MyTime" },
            body = body.ifBlank { title },
        )
    }

    private fun titleForType(type: String?): String =
        when (type) {
            "comment_created" -> "Новый комментарий"
            "proposal_created" -> "Новое предложение"
            "proposal_confirmed" -> "Встреча подтверждена"
            "proposal_declined" -> "Предложение отклонено"
            "meeting_joined" -> "Участник присоединился"
            "common_window_invite" -> "Общее окно"
            else -> "MyTime"
        }
}
