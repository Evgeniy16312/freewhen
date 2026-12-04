package com.freewhen.domain.friends.repository

import com.freewhen.domain.friends.model.DeviceContact

/**
 * Чтение контактов с устройства, SIM и синхронизированных аккаунтов.
 * Сырые номера остаются на клиенте и хешируются до отправки на сервер.
 */
interface DeviceContactsRepository {
    fun hasReadPermission(): Boolean

    /** Для [readOwnLineNumbers] — READ_PHONE_NUMBERS / READ_PHONE_STATE. */
    fun hasPhoneNumberPermission(): Boolean

    fun readContacts(): List<DeviceContact>

    /**
     * Реальные номера линии с SIM (MSISDN), если оператор/ОС их отдают.
     * Нужны как identity аккаунта: друзья матчятся по номеру, который у них в книге.
     */
    fun readOwnLineNumbers(): List<String>
}
