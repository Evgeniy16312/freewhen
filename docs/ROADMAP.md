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

- [x] `:domain:auth` + `:feature:auth` — Google / Gmail (Credential Manager) + flavors `dev`/`prod` (skip только в dev)
- [x] Первичный экран дня (временный)
- [x] UX/UI план календаря v2: месяц → день → слоты → комменты (`docs/CALENDAR_UX.md`, `docs/design/calendar-screens.html`)
- [x] UI месяца + деталка дня + гибкие слоты (локально)
- [x] UI тредов дня/слота (мок-чат без сервера)
- [x] Режим viewer чужого календаря + заглушка друзей (табы)
- [x] Сеть/DTO + Room (локальный source of truth; API-контракт готов)

## Фаза 2 — Социальный слой

- [x] Синк контактов (хеши) — локальный stub + `ContactsApi`
- [x] Список друзей (Room + UI)
- [x] Чужой месяц/день в режиме viewer + комменты (мок)
- [x] Visibility rules (FRIENDS / FREE_BUSY / PRIVATE + grant)

## Фаза 3 — Договорённости

- [x] Комментарии к слотам (предложение на FREE)
- [x] Push stub (локальные уведомления + вкладка)
- [x] FCM push (device token API + send on comment; Firebase credentials отдельно)
- [x] Статусы proposed → confirmed / declined
- [x] Join к confirmed-слоту (MEETING occupancy)

## Фаза 4 — Релиз RuStore

- [x] Политика конфиденциальности (`docs/privacy.html` + ссылка в «Ещё»)
- [x] Удаление аккаунта (локальный wipe)
- [x] Signing scaffold + R8 keep rules (`keystore.properties.example`)
- [x] Тексты карточки / чеклист скриншотов (`docs/STORE_LISTING.md`)
- [x] GitHub Pages для URL политики (`https://evgeniy16312.github.io/freewhen/privacy.html`)
- [ ] Ключ подписи + signed AAB/APK на машине разработчика
- [ ] Скриншоты + иконка 512×512
- [ ] **Бесплатная публикация в RuStore** (консоль / модерация)


## Фаза 5 — После релиза

- Стабильность, краши, аналитика (privacy-friendly)
- Вход через VK (в дополнение к Google/Gmail; телефон для auth не используем)
- Инвайты и growth-механики
- Опционально: Google Play той же сборкой
- Монетизация — только отдельным решением
