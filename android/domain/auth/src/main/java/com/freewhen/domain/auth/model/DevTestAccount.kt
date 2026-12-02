package com.freewhen.domain.auth.model

/**
 * Стабильный тестовый аккаунт для flavor `dev`.
 * Вход через кнопку на экране авторизации → `POST /v1/auth/dev`.
 */
object DevTestAccount {
    const val EMAIL = "tester@freewhen.app"
    const val DISPLAY_NAME = "Тестер MyTime"
}
