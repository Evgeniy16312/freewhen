package com.freewhen.domain.auth.model

/**
 * Жёсткая маска RU-мобильного: пользователь вводит только 10 цифр,
 * на сервер уходит канон `+7` + 10 цифр.
 */
object RuPhoneNumber {

    /** Оставляет ровно национальные 10 цифр (без кода страны). */
    fun nationalDigits(raw: String): String {
        var digits = raw.filter { it.isDigit() }
        when {
            digits.length >= 11 && (digits.startsWith("7") || digits.startsWith("8")) -> {
                digits = digits.drop(1)
            }
            digits.length == 10 && digits.startsWith("8") -> {
                // редкий случай короткого ввода
            }
        }
        // Вставка длинного номера: берём первые 10 национальных.
        return digits.take(10)
    }

    /** `+79001234567` или null, если нет полных 10 цифр. */
    fun toE164OrNull(raw: String): String? {
        val national = nationalDigits(raw)
        if (national.length != 10) return null
        return "+7$national"
    }

    fun isComplete(raw: String): Boolean = nationalDigits(raw).length == 10

    /** `+7 (999) 123 45 67` — тот же паттерн, что маска ввода. */
    fun formatMasked(raw: String): String? {
        val national = nationalDigits(raw)
        if (national.length != 10) return null
        return buildString {
            append("+7 (")
            append(national, 0, 3)
            append(") ")
            append(national, 3, 6)
            append(' ')
            append(national, 6, 8)
            append(' ')
            append(national, 8, 10)
        }
    }
}
