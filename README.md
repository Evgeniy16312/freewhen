# FreeWhen

Бесплатное нативное Android-приложение занятости личности для публикации в **RuStore**.

Друзья из телефонной книжки видят календарь занятости друг друга и договариваются о встречах прямо в свободных слотах через комментарии и уведомления.

## Стек

- **Клиент:** Kotlin, Jetpack Compose, Hilt
- **Архитектура:** multimodule + MVI + Either — по стандарту MyAuchanAndroid ([docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/MYAUCHAN_STYLE_GUIDE.md](docs/MYAUCHAN_STYLE_GUIDE.md))
- **Сеть:** Retrofit + OkHttp + Moshi
- **Дистрибуция:** RuStore (бесплатно)
- **Платформа:** только Android

## Структура

```text
freewhen/
  docs/           # продуктовая и техническая документация
  android/        # multimodule Kotlin app (MyAuchan-style)
    app/
    core/{common,either,network,uikit,navigation-api}
    ui/{mvi,components,design-system}
    domain/auth
    feature/auth
    data/
    navigation/
  README.md
```

## Документация

- **[Что есть в продукте (фичи + ручки)](docs/FEATURES.md)** ← живой каталог
- **[Pre-ship / MR checklist](docs/MR_REVIEW_CHECKLIST.md)** ← перед commit/push/deploy
- [API v1 (контракт)](docs/API.md)
- [Продукт](docs/PRODUCT.md)
- [Сценарии](docs/USER_SCENARIOS.md)
- [Приватность](docs/PRIVACY_MODEL.md)
- [UX-флоу](docs/UX_FLOWS.md)
- [Архитектура](docs/ARCHITECTURE.md)
- [Roadmap](docs/ROADMAP.md)
- [Growth checklist](docs/GROWTH_CHECKLIST.md)
- [Setup](docs/SETUP.md)
- [Релиз в RuStore](docs/RUSTORE_RELEASE.md)
- [Карточка магазина](docs/STORE_LISTING.md)
- [Политика конфиденциальности](docs/privacy.html)
- [Сборки в Telegram](docs/TELEGRAM_BUILDS.md)

## Admin (кто зарегистрировался)

Веб-панель на VPS: [http://157.228.191.207/admin](http://157.228.191.207/admin)  
Токен: `ADMIN_TOKEN` в `backend/.env` (не в git). JSON: `GET /v1/admin/users` с заголовком `X-Admin-Token`.

## Быстрый старт (Android)

1. Установи [Android Studio](https://developer.android.com/studio) (JDK входит в поставку).
2. Открой папку `android/` как проект.
3. Дождись синхронизации Gradle.
4. Выбери Build Variant `devDebug` (можно пропустить вход) или `prodDebug`/`prodRelease` (только Google Sign-In).
5. Запусти на эмуляторе или устройстве.

Подробнее — в [docs/SETUP.md](docs/SETUP.md) (flavors + `GOOGLE_WEB_CLIENT_ID`).

## Лицензия / модель

Продукт v1 бесплатный, без встроенных покупок.
