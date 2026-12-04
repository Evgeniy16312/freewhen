package com.freewhen.domain.friends.hash

import java.security.MessageDigest

/**
 * Нормализация телефона + SHA-256.
 * Сырые номера на сервер не уходят — только хеш (pepper на бэке добавится позже).
 */
object ContactHasher {

    /** Dev pepper; на проде заменяется server-side pepper. */
    const val DEV_PEPPER: String = "freewhen-dev-pepper"

    /**
     * Канонический вид для RU/KZ и общего E.164-like:
     * только цифры, `00…` → международный, `8XXXXXXXXXX` → `7XXXXXXXXXX`,
     * 10 цифр → префикс `7`.
     */
    fun normalizePhone(raw: String): String {
        var digits = raw.filter { it.isDigit() }
        if (digits.startsWith("00")) {
            digits = digits.drop(2)
        }
        return when {
            digits.length == 11 && digits.startsWith("8") -> "7${digits.drop(1)}"
            digits.length == 10 -> "7$digits"
            else -> digits
        }
    }

    fun hashPhone(
        rawPhone: String,
        pepper: String = DEV_PEPPER,
    ): String = hashNormalized(normalizePhone(rawPhone), pepper)

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    /** SHA-256 аккаунтного email (Google / login) — матч друзей без телефона. */
    fun hashEmail(
        rawEmail: String,
        pepper: String = DEV_PEPPER,
    ): String? {
        val normalized = normalizeEmail(rawEmail)
        if (normalized.isBlank() || '@' !in normalized) return null
        return hashNormalized(normalized, pepper)
    }

    /**
     * Несколько хешей на один номер (разные привычные записи в книге),
     * чтобы матч не ломался из‑за 8/7/+7/без кода.
     */
    fun hashVariants(
        rawPhone: String,
        pepper: String = DEV_PEPPER,
    ): List<String> {
        val canonical = normalizePhone(rawPhone)
        if (canonical.isBlank()) return emptyList()
        val forms = linkedSetOf(canonical)
        if (canonical.length == 11 && canonical.startsWith("7")) {
            forms += canonical.drop(1)
            forms += "8${canonical.drop(1)}"
        }
        if (canonical.length == 10) {
            forms += "7$canonical"
            forms += "8$canonical"
        }
        return forms.map { hashNormalized(it, pepper) }.distinct()
    }

    private fun hashNormalized(
        normalized: String,
        pepper: String,
    ): String {
        val payload = "$pepper:$normalized"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
