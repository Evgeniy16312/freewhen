package com.freewhen.domain.friends.hash

import java.security.MessageDigest

/**
 * Нормализация телефона + SHA-256.
 * Сырые номера на сервер не уходят — только хеш (pepper на бэке добавится позже).
 */
object ContactHasher {

    /** Dev pepper; на проде заменяется server-side pepper. */
    const val DEV_PEPPER: String = "freewhen-dev-pepper"

    fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 11 && digits.startsWith("8") -> "7${digits.drop(1)}"
            digits.length == 10 -> "7$digits"
            else -> digits
        }
    }

    fun hashPhone(
        rawPhone: String,
        pepper: String = DEV_PEPPER,
    ): String {
        val normalized = normalizePhone(rawPhone)
        val payload = "$pepper:$normalized"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
