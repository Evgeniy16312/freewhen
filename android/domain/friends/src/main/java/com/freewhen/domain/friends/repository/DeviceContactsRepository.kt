package com.freewhen.domain.friends.repository

import com.freewhen.domain.friends.model.DeviceContact

/**
 * Чтение контактов с устройства, SIM и синхронизированных аккаунтов.
 * Сырые номера остаются на клиенте и хешируются до отправки на сервер.
 */
interface DeviceContactsRepository {
    fun hasReadPermission(): Boolean

    fun readContacts(): List<DeviceContact>
}
