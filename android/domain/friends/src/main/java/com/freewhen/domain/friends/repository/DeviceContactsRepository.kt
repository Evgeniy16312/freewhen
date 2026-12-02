package com.freewhen.domain.friends.repository

/**
 * Чтение телефонных номеров с устройства.
 * Сырые номера остаются на клиенте и хешируются до отправки на сервер.
 */
interface DeviceContactsRepository {
    fun hasReadPermission(): Boolean

    fun readPhoneNumbers(): List<String>
}
