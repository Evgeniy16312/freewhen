# Roadmap

## Фаза 0 — Подготовка

- [x] Локальный git + README
- [x] Документация продукта
- [x] Архитектурный стандарт MyAuchan
- [x] GitHub `Evgeniy16312/freewhen`
- [x] Мультимодульный Android scaffold
- [x] Дизайн E — Ink & Olive
- [x] Запуск в Android Studio

## Фаза 1 — MVP ядро

- [x] `:domain:auth` + `:feature:auth` — OTP (dev stub)
- [x] `:domain:calendar` + `:feature:calendar` — свой день (in-memory)
- [ ] Сеть/DTO в `:core:network` для calendar/auth
- [ ] Локальный кэш Room в `:data`

## Фаза 2 — Социальный слой

- Синк контактов (хеши)
- Список друзей
- Просмотр чужого календаря по visibility rules

## Фаза 3 — Договорённости

- Комментарии к слотам
- Push-уведомления
- Статусы proposed → confirmed / declined
- Join к событию

## Фаза 4 — Релиз RuStore

- Политика конфиденциальности (URL)
- Удаление аккаунта
- Signed AAB/APK
- Карточка приложения, скриншоты
- **Бесплатная публикация в RuStore**

## Фаза 5 — После релиза

- Стабильность, краши, аналитика (privacy-friendly)
- Инвайты и growth-механики
- Опционально: Google Play той же сборкой
- Монетизация — только отдельным решением
