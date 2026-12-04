package com.freewhen.domain.friends.model

/**
 * Контакт с устройства. Сырой номер/email остаются на клиенте — на сервер уходят только хеши.
 */
data class DeviceContact(
    val contactId: String,
    val displayName: String,
    val phoneNumber: String = "",
    val email: String? = null,
    val source: ContactSource,
    val accountLabel: String? = null,
)

enum class ContactSource {
    DEVICE,
    SIM,
    ACCOUNT,
}
