# FreeWhen API v1 (контракт для МП)

Оглавление «фича → ручка → зачем» (без тел запросов): [`FEATURES.md`](FEATURES.md).

Base URL (сейчас): `http://157.228.191.207/v1`  
Позже: `https://api.freewhen.app/v1`

- Auth: `Authorization: Bearer <access_token>`
- JSON: **snake_case**
- Время: ISO-8601 UTC (`2026-12-02T15:00:00Z`)
- День: `YYYY-MM-DD`
- Ошибки: `{ "detail": "..." }` или `{ "detail": [ { "loc", "msg", "type" } ] }`

Источник истины для ресурсов — **event** (бывший «слот»).  
Месяц/день МП собирает из `GET .../events?from&to` (+ day notes).

---

## Enums

| Поле | Значения |
|------|----------|
| `occupancy` | `free` \| `busy` \| `meeting` |
| `visibility` (события) | `friends` \| `free_busy` \| `private` |
| `grant` (друга) | `full` \| `free_busy` \| `none` |
| `proposal.status` | `proposed` \| `confirmed` \| `declined` |
| `comment.target_type` | `event` \| `day` |

Правило приватности: чужой календарь только при **mutual** + `grant != none`.  
При `grant=free_busy` или `visibility=free_busy` — без `title`/`note`, без тредов private.  
`private` → для друга как busy без деталей (или скрыто — сервер отдаёт busy без текста).

---

## 1. Auth

### `POST /v1/auth/register`
```json
{ "email": "a@b.c", "password": "Secret12", "display_name": "Женя" }
```
Пароль: 8–72 символа, без пробелов, ≥1 буква и ≥1 цифра. → JWT-пара.

### `POST /v1/auth/login`
```json
{ "email": "a@b.c", "password": "Secret12" }
```

### `POST /v1/auth/google`
```json
{ "id_token": "<Google ID token>" }
```
Сервер **верифицирует** `id_token` через Google (`GOOGLE_CLIENT_ID` = Web OAuth client).  
Email/имя берутся из claims токена, не из произвольного body.

Ответ:
```json
{
  "access_token": "...",
  "refresh_token": "...",
  "user": {
    "id": "uuid",
    "email": "a@b.c",
    "display_name": "Женя",
    "avatar_url": "",
    "is_guest": false
  }
}
```

### `POST /v1/auth/refresh`
```json
{ "refresh_token": "..." }
```
→ тот же shape, что у google (новая пара токенов).

### `POST /v1/auth/logout`
Bearer + опционально `{ "refresh_token": "..." }` → `204`.

### `POST /v1/auth/dev`
Только если `ALLOW_DEV_AUTH=true` и `APP_ENV!=production`. На проде → `404`.

---

## 2. Profile

### `GET /v1/me` → user
В ответе владельцу: `phone_hash` + `phone_e164` (для отображения в профиле). Чужим аккаунтам e164 не отдаём через friends.

### `PATCH /v1/me`
```json
{ "display_name": "Женя", "avatar_url": "https://...", "phone_hash": "sha256hex...", "phone_e164": "+79001234567" }
```
`phone_hash` — SHA-256 (`pepper:normalizedPhone`), нужен для `contacts/sync` / mutual friends.  
`phone_e164` — канон для админки и UI профиля владельца.  
`email_hash` — SHA-256 (`pepper:normalizedEmail`) от email аккаунта; выставляется при логине, для матча по книге email-контактов.

### `DELETE /v1/me` → полное удаление аккаунта и данных → `204`

---

## 3. Contacts & friends

### `POST /v1/contacts/sync`
На сервер **только хеши** телефонов и email из книги (SHA-256 + pepper — см. PRIVACY_MODEL).
```json
{ "hashes": ["abc...", "def..."] }
```
Ответ:
```json
{
  "matches": [
    {
      "user_id": "uuid",
      "display_name": "Анна",
      "avatar_url": "",
      "phone_hash": "abc...",
      "email_hash": "def...",
      "mutual": true,
      "grant": "full",
      "today_hint": "free"
    }
  ]
}
```
Матч: `User.phone_hash` **или** `User.email_hash` ∈ hashes. Mutual — взаимно есть phone/email идентификатор в `contact_hashes`.  
`today_hint`: `free` \| `busy` \| `unknown` \| `null`.

### `GET /v1/friends`
Список mutual-контактов (тот же item, что match).

### `PUT /v1/visibility/default`
```json
{ "level": "free_busy" }
```
`level`: `full` \| `free_busy` \| `none` — дефолт для новых друзей.

### `PUT /v1/visibility/grants/{user_id}`
```json
{ "level": "full" }
```

---

## 4. Events (ядро календаря)

### `GET /v1/me/events?from=&to=`
Интервал обязателен (`from`/`to` — UTC datetime или date).  
Ответ: `{ "events": [ Event ] }`

**Event**
```json
{
  "id": "uuid",
  "owner_id": "uuid",
  "start_at": "2026-12-02T15:00:00Z",
  "end_at": "2026-12-02T16:30:00Z",
  "occupancy": "free",
  "visibility": "friends",
  "title": "Свободен",
  "note": "можно центр",
  "created_at": "...",
  "updated_at": "..."
}
```

### `POST /v1/me/events`
Тело без `id` / `owner_id` — как поля Event выше (обязательны `start_at`, `end_at`, `occupancy`).

### `PATCH /v1/me/events/{event_id}`
Частичное обновление тех же полей (включая imported busy).  
`title`/`note` сохраняются при следующем `sync-busy` (upsert по `external_key`).  
Occupancy `meeting` нельзя создать/снять через PATCH.

### `DELETE /v1/me/events/{event_id}` → `204`
Удаляет любое своё событие (включая imported). Если слот ещё есть в device calendar — следующий `sync-busy` создаст его снова.

### `POST /v1/me/events/sync-busy`
Импорт занятости (GROWTH #1). Upsert по `(source, external_key)`: обновляет `start_at`/`end_at`/`occupancy=busy`, **сохраняет** `title`/`note`/`visibility`. Орфаны с тем же `source` и `start_at < to` удаляются. Ручные события без `source` не трогает. Лимит окна — **62** календарных дня (текущий месяц + следующий).
```json
{
  "from": "2026-12-01T00:00:00Z",
  "to": "2027-01-01T00:00:00Z",
  "source": "device_calendar",
  "blocks": [
    {
      "start_at": "2026-12-05T09:00:00Z",
      "end_at": "2026-12-05T10:30:00Z",
      "external_key": "cal:1:evt:99"
    }
  ]
}
```
→ `{ "deleted": 3, "created": 1, "source": "device_calendar" }` (`created` = только новые inserts).  
Новые блоки: `occupancy=busy`, `visibility=free_busy`, пустые title/note. `source`: `device_calendar` | `google_calendar`. Макс. 62 дня, ≤500 blocks.

### `GET /v1/users/{user_id}/events?from=&to=`
Чужие события с учётом grant + visibility (поля могут быть урезаны).

---

## 5. Day notes

Заметка на день — не event.

### `GET /v1/me/days?from=&to=`
```json
{
  "days": [
    { "date": "2026-12-02", "note": "вечером свободен" }
  ]
}
```
Пустые заметки можно не отдавать.

### `PUT /v1/me/days/{date}/note`
```json
{ "note": "вечером свободен" }
```
→ `{ "date", "note" }`  
Пустая строка = очистить.

### `GET /v1/users/{user_id}/days?from=&to=`
Только при `grant=full` (иначе `note` пустой / дни без note).

---

## 6. Common window (общее окно)

### `POST /v1/common-window`
Ищет пересечение **effective free** (free минус busy/meeting, в т.ч. imported). Находит пересечение `occupancy=free` у меня и выбранных друзей (нужен `grant` ≥ `free_busy`).
```json
{
  "friend_ids": ["uuid", "uuid"],
  "days": 7,
  "min_duration_minutes": 45
}
```
→ `{ "windows": [ { "start_at", "end_at", "duration_minutes", "participant_ids", "grants", "partial", "source_events": [ { "user_id", "event_id", "occupancy" } ] } ] }`  
Топ-3 окна, отсортированные по длительности/скорости.

### `POST /v1/common-window/propose`
```json
{
  "friend_ids": ["uuid"],
  "start_at": "2026-12-05T16:00:00Z",
  "end_at": "2026-12-05T18:00:00Z",
  "body": "Давайте встретимся?"
}
```
Семантика на друга:
- **L2** `on_their_free` — у друга есть covering free → proposal + comment на их слот + `proposal_created` push
- **L1** `on_my_free` — иначе создаём/берём мой free (`common_window_invite`) и зовём друга на него

→ `{ "host_event_id": "uuid|null", "targets": [ { "friend_id", "mode", "event_id", "proposal_id?", "comment_id?", "notification_id?" } ] }`

---

## 7. Comments & proposals

### `GET /v1/comments?target_type=&target_key=`
- `target_type=event`, `target_key=<event_id>`
- `target_type=day`, `target_key=<YYYY-MM-DD>` (+ опционально `owner_id` для чужого дня)

```json
{
  "comments": [
    {
      "id": "uuid",
      "target_type": "event",
      "target_key": "uuid",
      "author_id": "uuid",
      "author_name": "Анна",
      "body": "давай в 19:30",
      "created_at": "...",
      "is_mine": false
    }
  ]
}
```

### `POST /v1/comments`
```json
{
  "target_type": "event",
  "target_key": "uuid",
  "body": "давай в 19:30",
  "as_proposal": true
}
```
- На `occupancy=free` + `as_proposal=true` → создаётся **proposal** (`proposed`).
- Иначе обычный комментарий.

### Proposals

### `GET /v1/me/proposals?status=proposed`
(лента входящих предложений по своим FREE-событиям)

### `POST /v1/proposals/{proposal_id}/confirm`
Владелец FREE-события → событие становится `meeting`, proposal `confirmed`.

### `POST /v1/proposals/{proposal_id}/decline`
→ `declined`.

**Proposal**
```json
{
  "id": "uuid",
  "event_id": "uuid",
  "comment_id": "uuid",
  "author_id": "uuid",
  "author_name": "Анна",
  "body": "давай в 19:30",
  "status": "proposed",
  "created_at": "..."
}
```

### `POST /v1/events/{event_id}/join`
Только для `occupancy=meeting` → участник.
```json
{
  "id": "uuid",
  "event_id": "uuid",
  "display_name": "Женя",
  "joined_at": "...",
  "is_me": true
}
```

### `GET /v1/events/{event_id}/participants`
Список участников meeting.

---

## 8. Notifications

### `GET /v1/notifications?unread_only=false`
```json
{
  "notifications": [
    {
      "id": "uuid",
      "type": "proposal_created",
      "payload": { "proposal_id": "...", "event_id": "..." },
      "is_read": false,
      "created_at": "..."
    }
  ]
}
```

Типы (минимум): `proposal_created`, `proposal_confirmed`, `proposal_declined`, `comment_created`, `meeting_joined`, `common_window_invite`.

### `POST /v1/notifications/read`
```json
{ "ids": ["uuid"] }
```
Пустой `ids` = прочитать все → `{ "updated": 3 }`.

### Push (FCM)

Клиент после логина регистрирует токен:

### `PUT /v1/me/device-token`
```json
{ "token": "<fcm_token>", "platform": "android" }
```
→ `{ "ok": true }` (upsert по token).

### `DELETE /v1/me/device-token?token=<fcm_token>`
→ `{ "ok": true }`

Сервер шлёт FCM HTTP v1 при `comment_created` / `proposal_created` (и остальных social-типах) владельцу слота.  
Нужны env: `FCM_PROJECT_ID` + service account (`FCM_SERVICE_ACCOUNT_FILE` или `FCM_SERVICE_ACCOUNT_JSON`). Без них — только in-app список.

---

## 9. Admin (служебное)

Веб-панель: `http://157.228.191.207/admin`  
Вход: `ADMIN_TOKEN` из `backend/.env` (не коммитить).

JSON:
- `GET /v1/admin/users?q=&filter=&sort=` — список (+ поиск email/имя/id/телефон, фильтр, сортировка)
- `GET /v1/admin/users/{id}` — карточка (avatar, phone_e164, google_sub, hashes, stats)
- `DELETE /v1/admin/users/{id}` — удаление аккаунта (HTML: `POST /admin/users/{id}/delete`)

HTML `/admin`: аватар, id, email, телефон, тип входа, поиск и фильтры.

`PATCH /v1/me` принимает опциональный `phone_e164`; в `UserOut` владельцу он тоже отдаётся (профиль).

Auth: заголовок `X-Admin-Token: …` или cookie после формы логина.

---

## 10. Health (без auth)

### `GET /health` → `{ "status", "env", "db" }`

---

## Маппинг со старого клиентского `CalendarApi`

| Было | Стало |
|------|--------|
| `GET /v1/calendar/month` | `GET /v1/me/events?from&to` + `GET /v1/me/days?from&to` (клиент группирует) |
| `GET /v1/calendar/days/{date}` | events за день + day note + comments |
| `POST /v1/calendar/slots` | `POST /v1/me/events` |
| `DELETE /v1/calendar/slots/{id}` | `DELETE /v1/me/events/{id}` |
| `PUT /v1/calendar/days/{date}/note` | `PUT /v1/me/days/{date}/note` |
| `GET/POST .../comments` (calendar) | `GET/POST /v1/comments` |
| `.../proposals/{id}/confirm\|decline` | то же под `/v1/proposals/...` |
| `POST .../meetings/join` | `POST /v1/events/{id}/join` |
| чужой месяц/день | `GET /v1/users/{id}/events` (+ days) |

---

## Порядок реализации на бэке

1. Auth (google stub + refresh + me + delete)  
2. Events CRUD + days notes  
3. Contacts sync + friends + grants  
4. Comments + proposals + join  
5. Notifications  
6. Подключить Android Retrofit под этот контракт  

Dev-стенд уже живёт на VPS; ручки ниже `/v1` будем наращивать по этому файлу.
