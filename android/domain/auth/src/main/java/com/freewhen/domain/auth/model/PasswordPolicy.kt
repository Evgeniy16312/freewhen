package com.freewhen.domain.auth.model

/**
 * Стандартная проверка пароля (не «банк-уровень»).
 * 8–72 символа, без пробелов, хотя бы одна буква и одна цифра.
 */
object PasswordPolicy {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 72

    fun validate(password: String): String? {
        if (password != password.trim() || password.any { it.isWhitespace() }) {
            return "Пароль не должен содержать пробелы"
        }
        if (password.length < MIN_LENGTH) {
            return "Пароль: минимум $MIN_LENGTH символов"
        }
        if (password.length > MAX_LENGTH) {
            return "Пароль: максимум $MAX_LENGTH символов"
        }
        if (!password.any { it.isLetter() }) {
            return "Пароль: нужна хотя бы одна буква"
        }
        if (!password.any { it.isDigit() }) {
            return "Пароль: нужна хотя бы одна цифра"
        }
        return null
    }

    fun isValid(password: String): Boolean = validate(password) == null
}
