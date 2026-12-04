package com.freewhen.domain.auth.model

import com.freewhen.core.either.ErrorCodes

/**
 * Стандартная проверка пароля (не «банк-уровень»).
 * 8–72 символа, без пробелов, хотя бы одна буква и одна цифра.
 * Возвращает [ErrorCodes], не UI-текст.
 */
object PasswordPolicy {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 72

    fun validate(password: String): String? {
        if (password != password.trim() || password.any { it.isWhitespace() }) {
            return ErrorCodes.PASSWORD_HAS_SPACES
        }
        if (password.length < MIN_LENGTH) {
            return ErrorCodes.PASSWORD_TOO_SHORT
        }
        if (password.length > MAX_LENGTH) {
            return ErrorCodes.PASSWORD_TOO_LONG
        }
        if (!password.any { it.isLetter() }) {
            return ErrorCodes.PASSWORD_NEED_LETTER
        }
        if (!password.any { it.isDigit() }) {
            return ErrorCodes.PASSWORD_NEED_DIGIT
        }
        return null
    }

    fun isValid(password: String): Boolean = validate(password) == null
}
