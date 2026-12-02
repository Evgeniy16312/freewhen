package com.freewhen.domain.friends.model

/**
 * Контакт с устройства. Сырой номер остаётся на клиенте.
 */
data class DeviceContact(
    val contactId: String,
    val displayName: String,
    val phoneNumber: String,
    val source: ContactSource,
    val accountLabel: String? = null,
)

enum class ContactSource {
    DEVICE,
    SIM,
    ACCOUNT,
}
