# Roadmap

## Фаза 0 — Подготовка (сейчас)

- [x] Локальный git + README (пустой каркас)
- [x] Документация продукта
- [x] Архитектурный стандарт = MyAuchan multimodule + MVI (`docs/ARCHITECTURE.md`, `docs/MYAUCHAN_STYLE_GUIDE.md`)
- [ ] GitHub remote у `Evgeniy16312/freewhen` (нужен `gh auth login`)
- [ ] Мультимодульный Android scaffold по гайду (`:app`, `:core:*`, `:ui:mvi`, `:data`, `:navigation`, первая пара domain/feature)
- [ ] Чеклист RuStore / Android Studio setup

## Фаза 1 — MVP ядро (строго по порядку слоёв гайда)

- `:domain:auth` + `:feature:auth` — OTP
- `:domain:calendar` + `:feature:calendar` — свой календарь
- Сеть/DTO в `:core:network`, impl в `:data`
- Локальный кэш Room — только в data (не в feature)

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
