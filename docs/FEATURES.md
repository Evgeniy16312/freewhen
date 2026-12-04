# MyTime / FreeWhen — что есть в продукте

**Живой каталог:** фичи МП + ручки API + за что отвечают.  
Обновлять после каждой смысловой задачи (вместе с `.cursor/skills/freewhen-roadmap/SKILL.md`).

| | |
|---|---|
| Бренд | **MyTime** (техн. репо/пакет `freewhen` / `com.freewhen.app`) |
| Стенд | `http://157.228.191.207` · Swagger `/docs` · Admin `/admin` |
| Контракт API | вариант **B**, JSON **snake_case**, ресурс `event` — детали в [`API.md`](API.md) |
| Сборка APK | канал TG — [`TELEGRAM_BUILDS.md`](TELEGRAM_BUILDS.md) |
| Рост / долги | [`GROWTH_CHECKLIST.md`](GROWTH_CHECKLIST.md) · чеклист агента — skill `freewhen-roadmap` |
| Перед шипом | [`MR_REVIEW_CHECKLIST.md`](MR_REVIEW_CHECKLIST.md) · rule `freewhen-pre-ship` |

Легенда статуса: **есть** · **частично** · **нет**

---

## 1. Фичи продукта (что умеет пользователь)

### Вход и аккаунт

| Фича | Статус | Где в МП | API |
|------|--------|----------|-----|
| Google Sign-In (Credential Manager) | есть | Auth | `POST /v1/auth/google` |
| Email + пароль (register/login) | есть | Auth | `POST /v1/auth/register`, `/login` |
| Refresh / logout | есть | сессия | `POST /v1/auth/refresh`, `/logout` |
| Dev one-tap (только стенд) | есть | DevDebug | `POST /v1/auth/dev` |
| Профиль: имя, аватар, телефон | есть | Profile / Settings | `GET/PATCH /v1/me` |
| Удаление аккаунта | есть | Settings | `DELETE /v1/me` |
| Авто-выход при 401 / удалённом аккаунте | есть | boot + interceptor | `GET /v1/me` |

### Свой календарь

| Фича | Статус | Где в МП | API |
|------|--------|----------|-----|
| Месяц с маркерами free/busy/meeting | есть | Month | `GET /v1/me/events`, `/days` |
| День: слоты + заметка дня | есть | Day | events + `PUT .../days/{date}/note` |
| Создать слот free/busy (время, title, note, visibility) | есть | Day → форма | `POST /v1/me/events` |
| **Редактировать** слот (в т.ч. импорт с календаря) | есть | Day → «Изменить» | `PATCH /v1/me/events/{id}` |
| Удалить слот | есть | Day | `DELETE /v1/me/events/{id}` |
| Live sync (TTL + pull-to-refresh + resume) | есть | Month/Day | refresh events/days |
| Импорт busy с календаря телефона | есть | Settings → тумблер | `POST /v1/me/events/sync-busy` |
| Окно busy-sync: весь текущий месяц; в последнюю неделю — + следующий месяц | есть | soft sync / Settings | sync-busy (до 62 дней) |
| Title/note у imported не стираются при повторном sync | есть | — | upsert по `external_key` |

### Друзья и приватность

| Фича | Статус | Где в МП | API |
|------|--------|----------|-----|
| Синк контактов (только хеши phone/email) | есть | Friends | `POST /v1/contacts/sync` |
| Список mutual-друзей + today_hint | есть | Friends | `GET /v1/friends` |
| Grant на друга (full / free_busy / none) | есть | Settings / visibility | `PUT /v1/visibility/grants/{id}` |
| Дефолтный grant для новых | есть | Settings | `PUT /v1/visibility/default` |
| Просмотр чужого месяца/дня (viewer) | есть | FriendMonth / FriendDay | `GET /v1/users/{id}/events`, `/days` |
| Invite share (ссылка на TG-канал сборок) | частично | Friends | нет API invite token |
| Invite без МП + App Link | нет | — | GROWTH #2 |

### Договорённости (social)

| Фича | Статус | Где в МП | API |
|------|--------|----------|-----|
| Комментарии к дню / слоту | есть | Thread | `GET/POST /v1/comments` |
| Proposal на FREE → confirm/decline | есть | Thread | comments `as_proposal` + `/proposals/...` |
| Confirm → occupancy `meeting` | есть | Thread | `POST /v1/proposals/{id}/confirm` |
| Join к meeting | есть | Thread | `POST /v1/events/{id}/join` |
| Участники meeting | есть | Thread | `GET /v1/events/{id}/participants` |
| In-app лента уведомлений | есть | Feed | `GET /v1/notifications`, `POST .../read` |
| FCM push (comment / proposal / …) | есть | система | `PUT /v1/me/device-token` |
| Deep link из пуша в тред | нет | — | GROWTH #2 |

### Общее окно (common window)

| Фича | Статус | Где в МП | API |
|------|--------|----------|-----|
| Найти пересечение free с друзьями | есть | CommonWindow | `POST /v1/common-window` |
| Предложить окно (L2 на их free / L1 invite на мой) | есть | CommonWindow | `POST /v1/common-window/propose` |
| Учёт imported busy в пересечении | есть | — | effective free = free − busy |

### Админка / инфра

| Фича | Статус | Где | API |
|------|--------|-----|-----|
| Список/карточка/удаление юзеров | есть | `/admin` | `/v1/admin/users` |
| Health | есть | — | `GET /health` |
| HTTPS + домен | нет | — | GROWTH #5 |
| RuStore AAB / скрины | нет | — | `RUSTORE_RELEASE.md` |

---

## 2. Экраны Android → зона ответственности

| Экран / модуль | Делает |
|----------------|--------|
| **Auth** | Google / email-пароль / (dev) вход; сохранение JWT |
| **Month** (свой) | Сетка месяца, маркеры, переход в день, refresh, soft busy-sync |
| **Day** (свой) | Слоты, заметка дня, create/edit/delete, треды |
| **Friends** | Синк книги, список, today_hint, вход в чужой календарь / common window |
| **FriendMonth / FriendDay** | Viewer по grant (детали или только free/busy) |
| **Thread** (day/slot) | Комменты, proposal confirm/decline, join |
| **CommonWindow** | Выбор друзей → топ окон → propose |
| **Feed** | Уведомления + mark read |
| **Profile / Settings** | Имя/телефон/аватар, logout, delete, busy-sync toggle, grants |
| **FCM service** | Токен на сервер, системные пуши |

Архитектура слоёв: [`ARCHITECTURE.md`](ARCHITECTURE.md). UX календаря: [`CALENDAR_UX.md`](CALENDAR_UX.md).

---

## 3. Каталог API (ручка → зачем)

Полные тела/ошибки — в [`API.md`](API.md). Здесь — оглавление «за что отвечает».

### Auth — `/v1/auth`

| Метод | Путь | Зачем |
|-------|------|--------|
| POST | `/google` | Вход по Google `id_token` |
| POST | `/register` | Регистрация email+пароль |
| POST | `/login` | Вход email+пароль |
| POST | `/refresh` | Новая пара JWT |
| POST | `/logout` | Инвалидация refresh |
| POST | `/dev` | Dev-вход (стенд, не prod) |

### Profile / device — `/v1/me`

| Метод | Путь | Зачем |
|-------|------|--------|
| GET | `/me` | Текущий пользователь (+ phone_e164 себе) |
| PATCH | `/me` | Имя, avatar, phone_hash / phone_e164 |
| DELETE | `/me` | Полное удаление аккаунта |
| PUT | `/me/device-token` | Зарегистрировать FCM-токен |
| DELETE | `/me/device-token` | Снять токен |

### Friends — contacts / visibility

| Метод | Путь | Зачем |
|-------|------|--------|
| POST | `/contacts/sync` | Найти юзеров по хешам книги → matches |
| GET | `/friends` | Mutual-друзья |
| PUT | `/visibility/default` | Дефолтный grant |
| PUT | `/visibility/grants/{user_id}` | Grant конкретному другу |

### Calendar — events / days

| Метод | Путь | Зачем |
|-------|------|--------|
| GET | `/me/events?from&to` | Свои события за интервал |
| POST | `/me/events` | Создать free/busy |
| PATCH | `/me/events/{id}` | Править (в т.ч. imported: title/note/время) |
| DELETE | `/me/events/{id}` | Удалить |
| POST | `/me/events/sync-busy` | Upsert busy с device/Google import |
| GET | `/users/{id}/events` | Чужие события с учётом grant |
| GET | `/me/days?from&to` | Свои заметки дней |
| PUT | `/me/days/{date}/note` | Заметка на день |
| GET | `/users/{id}/days` | Чужие заметки (нужен grant=full) |

### Common window

| Метод | Путь | Зачем |
|-------|------|--------|
| POST | `/common-window` | Топ пересечений free |
| POST | `/common-window/propose` | Предложить окно друзьям (L2/L1) |

### Social

| Метод | Путь | Зачем |
|-------|------|--------|
| GET/POST | `/comments` | Тред дня/слота; `as_proposal` на free |
| GET | `/me/proposals` | Входящие предложения |
| GET | `/events/{id}/proposals` | Proposals по слоту |
| POST | `/proposals/{id}/confirm` | Принять → meeting |
| POST | `/proposals/{id}/decline` | Отклонить |
| POST | `/events/{id}/join` | Вступить в meeting |
| GET | `/events/{id}/participants` | Кто в meeting |
| GET | `/notifications` | Лента |
| POST | `/notifications/read` | Прочитать |

### Admin / health

| Метод | Путь | Зачем |
|-------|------|--------|
| GET | `/health` | liveness + db |
| GET/DELETE | `/v1/admin/users…` | Служебная панель |
| HTML | `/admin` | UI админки |

---

## 4. Ключевые модели (кратко)

| Понятие | Смысл |
|---------|--------|
| **Event** | Слот: `free` / `busy` / `meeting` + visibility |
| **Day note** | Текст на дату, не событие |
| **Grant** | Сколько друг видит: full / free_busy / none |
| **Proposal** | Предложение встречи на чужой/свой FREE |
| **Imported busy** | `source` + `external_key`; время из календаря телефона; title правит юзер |
| **Common window** | Пересечение effective free нескольких людей |

Приватность подробно: [`PRIVACY_MODEL.md`](PRIVACY_MODEL.md).

---

## 5. Чего ещё нет (чтобы не искать в коде)

- Push → deep link в тред (GROWTH #2)
- Refresh-token interceptor (авто-401 retry)
- HTTPS / свой домен
- RuStore: signing + AAB + скрины
- 2-way Google Calendar API
- iOS

Актуальный приоритет роста — в [`GROWTH_CHECKLIST.md`](GROWTH_CHECKLIST.md).

---

## Правило сопровождения

Cursor rules (always apply):

- [`.cursor/rules/freewhen-docs.mdc`](../.cursor/rules/freewhen-docs.mdc) — после кода/фичи/фикса обновить доки
- [`.cursor/rules/freewhen-roadmap.mdc`](../.cursor/rules/freewhen-roadmap.mdc) — roadmap skill + sync FEATURES/API
- [`.cursor/rules/freewhen-pre-ship.mdc`](../.cursor/rules/freewhen-pre-ship.mdc) — перед commit/push/deploy прогнать MR checklist

После задачи, которая меняет поведение продукта или API:

1. Обновить таблицы в **этом файле** (статус / строка фичи / ручка).
2. Детали контракта — в [`API.md`](API.md).
3. Чекбоксы + Changelog — в `.cursor/skills/freewhen-roadmap/SKILL.md`.

Updated: 2026-12-05
