# MyTime — чеклист роста (продукт + аудитория)

Живой документ: что делаем для уровня «пользуются с удовольствием» и привлечения друзей.  
Обновлять после каждого куска работы: статус, заметки, «доработать позже».

**Порядок = приоритет.** Сейчас в работе: **#2** (invite без МП + deep link).

Легенда статусов: `todo` · `doing` · `done` · `parked`

---

## Сводка

| # | Тема | Статус | MVP | После MVP |
|---|------|--------|-----|-----------|
| 1 | Не вести второй календарь (busy-sync) | `done` | Device Calendar → busy | Google Calendar API 2-way |
| 2 | Invite без установки МП + deep link из пуша | `todo` → next | Web/deep link + FCM → тред | SMS/WA magic link |
| 3 | Glance «кто свободен» | `todo` | Сегодня / выходные на Друзьях | Heatmap, виджет |
| 4 | Confirm → встреча + напоминание | `todo` | Auto meeting + local notif | Pre-meet check-in |
| 5 | Доверие магазина | `todo` | HTTPS + RuStore AAB | Скрины, иконка 512 |
| 6 | Голос за окна / оверлей / виджет / guest web | `todo` | — | По одному после 1–5 |
| 7 | Пара / квартира (2–3 человека) | `parked` | — | Daily overlay mode |
| 8 | «Свободен после 19» одной кнопкой | `todo` | Quick free CTA | Сторис-статус |
| 9 | Воскресный пинг «спланируй выходные» | `parked` | — | Push-ритуал |
| 10 | После встречи «закрепим?» | `parked` | — | Soft retention |

---

## #1 Не вести второй календарь (busy-sync)

**Зачем:** главный отказ — лень дублировать занятость. Друзья видят реальный busy без ручного ввода.

### Чеклист MVP (device calendars → MyTime busy)

- [x] Миграция БД: `events.source`, `events.external_key`
- [x] API `POST /v1/me/events/sync-busy` — replace busy из источника за окно дней
- [x] Android: `READ_CALENDAR` + чтение `CalendarContract` (окно: текущий месяц, + следующий в последнюю неделю)
- [x] Слияние интервалов, только `occupancy=busy`, `visibility=free_busy`; title/note правятся в МП и **сохраняются** при upsert
- [x] Настройки: тумблер «Импорт занятости с календаря» + «Синхронизировать сейчас»
- [x] Не трогать ручные free/meeting слоты (upsert/delete только по `source` + `external_key`)
- [x] Документация в `docs/API.md` + `docs/FEATURES.md` + Changelog roadmap
- [x] Soft sync на foreground (ProcessLifecycle) + resume month/day, TTL 20 мин
- [x] UX-подсказка под тумблером (что именно импортируется)
- [x] Day: редактирование imported (PATCH) без потери title после следующего sync

### Сделано

- 2026-12-05: backend migrate + `sync-busy` на VPS (smoke create/clear ok)
- 2026-12-05: Android reader + Settings toggle/permission + compile ok
- 2026-12-05: resume/foreground soft sync + hint в профиле → **MVP #1 закрыт**
- 2026-12-05: review #2 — fail ≠ empty (не стираем busy при OEM/SecurityException), STATUS_CANCELED + VISIBLE, UI rollback при ошибке enable
- 2026-12-05: review #3 — stale past после slide window; DST-safe `to`; soft-fail backoff; deploy sync-busy на VPS
- 2026-12-05: review #4 — orphan после PATCH imported→free; wipe by source; PATCH read-only; лимит окна по calendar days
- 2026-12-05: review #5 — toggle busy-sync per userId + wipe on logout/switch (не наследовать след. аккаунту)
- 2026-12-05: hard pass — mutex enable/disable, snapshot Bearer, all-day local TZ, Room overlap markers, common-window минус busy, DELETE imported 400, UI lock while syncing, refresh TTL only on success

### Не доделано / после MVP

- Periodic WorkManager ночью (опционально)
- См. блок «Доработать…» ниже

### Доработать в процессе / после MVP

- Google Calendar API OAuth (`calendar.readonly` → позже write-back meetings)
- Выбор календарей (работа / личный)
- Фоновый sync (WorkManager) каждые N часов
- Конфликт: пересечение импортированного busy с ручным free → UX предупреждение
- iOS EventKit (когда будет iOS)

---

## #2 Invite без МП + deep link из пуша

**Зачем:** вирусность графа друзей; пуш должен открывать действие, а не «открой ленту».

### Чеклист MVP

- [ ] FCM data payload → Intent → `thread/slot/{id}` (и day)
- [ ] Типы: `proposal_created`, `comment_created`, `common_window_invite`
- [ ] Invite link: HTTPS page / App Link «добавь меня» (phone_hash / invite token)
- [ ] Гость без аккаунта: страница «выбери время» (минимум 1 окно) → после — установка

### Сделано

- [x] FCM send на comment/proposal/common_window (сервер)
- [x] Клиент показывает notification в foreground

### Не доделано

- Deep link в тред
- Web invite / guest RSVP

### После MVP

- SMS/WhatsApp magic link без аккаунта
- Одноразовые guest tokens с TTL
- Attribution: кто пришёл по чьей ссылке

---

## #3 Glance «кто свободен»

**Зачем:** ежедневный open — ответ за 3 секунды, не wizard общего окна.

### Чеклист MVP

- [ ] Блок на Друзьях: «Сегодня вечером» / «Выходные»
- [ ] Список друзей с `today_hint` + быстрый chip «свободен / занят / нет данных»
- [ ] Тап → день друга или Common window с preselect

### После MVP

- Heatmap месяц (зелёный/янтарь/красный) как у Getaway
- Home widget
- Фильтр «только близкие»

---

## #4 Confirm → встреча + напоминание

**Зачем:** удовольствие от состоявшейся встречи, не от комментария.

### Чеклист MVP

- [ ] Уже есть confirm → meeting (проверить UX уведомлений обеим сторонам)
- [ ] Local reminder за 1 час (AlarmManager / WorkManager)
- [ ] В треде после confirm: «Встреча подтверждена» + участники

### После MVP

- Pre-meet check-in («ещё в деле?»)
- Место / «что взять» checklist
- Добавление meeting обратно в device calendar (.ics / CalendarContract insert)

---

## #5 Доверие магазина (HTTPS, RuStore)

**Зачем:** без этого нельзя звать «нормальных» людей; cleartext IP выглядит как черновик.

### Чеклист MVP

- [ ] Домен + HTTPS (Caddy/Nginx) на VPS
- [ ] Signing key + AAB
- [ ] Карточка RuStore (название, описание, 512 icon)
- [ ] Base URL в приложении → https

### Уже рядом в roadmap

- [ ] Скриншоты
- [ ] Сменить root-пароль VPS
- [ ] Refresh-token interceptor

### После MVP

- Google Play (опционально)
- Privacy policy URL, удаление аккаунта в сторе

---

## #6 Голос / оверлей / виджет / guest web

Делать **после** 1–5, по одному.

### Голосование за 2–3 окна

- [ ] Propose N кандидатов → друзья голосуют → auto confirm max
- [ ] После MVP: голос по SMS-ссылке

### Оверлей друга на своём месяце

- [ ] Toggle друга → busy chips чужого на моей сетке
- [ ] После MVP: 2–3 друга сразу (пара/квартира)

### Виджет

- [ ] «Кто свободен сегодня» / свой next free
- [ ] После MVP: конфиг размера, deep link в день

### Guest web

- [ ] Лёгкая страница без установки для RSVP
- [ ] После MVP: PWA

---

## #7 Пара / квартира (parked)

Ежедневный use-case сильнее большой компании. Включить после оверлея (#6).

- [ ] Режим «дом» / 2–3 закреплённых человека
- [ ] Общий glance по умолчанию

---

## #8 «Свободен после 19» одной кнопкой

### Чеклист MVP

- [ ] Quick action на дне / месяце: создать free до конца вечера
- [ ] Дефолты в настройках (с какого часа «вечер»)

### После MVP

- Статус как сторис на 24ч для друзей
- Шаблоны: «обед», «выходные»

---

## #9 Воскресный пинг (parked)

- [ ] Серверный/локальный reminder «спланируй выходные»
- [ ] Открывает glance (#3) или common window

---

## #10 После встречи «закрепим?» (parked)

- [ ] Soft prompt через N часов после meeting end
- [ ] Не спамить; opt-out

---

## Журнал работ

| Дата | Что | Статус |
|------|-----|--------|
| 2026-12-05 | Создан чеклист; старт #1 busy-sync MVP | doing |
| 2026-12-05 | #1: API sync-busy + device CalendarContract + Settings toggle | doing (MVP почти) |
| 2026-12-05 | #1 закрыт: foreground/resume soft sync + UI hint | done |
| 2026-12-05 | #1 review: SecurityException-safe reader, stable merge keys, TTL under mutex, disable-after-clear | fix |

---

## Правила ведения

1. Перед работой — открыть этот файл и взять **один** активный `#` со статусом `doing`.
2. После куска — отметить чекбоксы, дописать «Сделано» / «Не доделано» / «После MVP».
3. Параллельно обновить `.cursor/skills/freewhen-roadmap/SKILL.md` (Changelog + ссылка).
4. Не расползаться: новый `#` только когда предыдущий MVP закрыт или явно `parked`.
