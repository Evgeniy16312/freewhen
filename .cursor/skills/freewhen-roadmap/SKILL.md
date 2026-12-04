---
name: freewhen-roadmap
description: >-
  FreeWhen/MyTime project roadmap: done vs todo for Android MP, backend API,
  VPS deploy. Use when continuing FreeWhen work, backend, auth, calendar API,
  Android networking, or when finishing a task that changes project progress.
  Always read before planning; update checkboxes after completing work.
---

# FreeWhen roadmap

## Agent rules (обязательно)

1. **Перед работой** — прочитай этот файл, `docs/FEATURES.md` и `docs/API.md`.
2. **После завершения задачи** — обнови чекбоксы здесь (`[ ]` → `[x]`), дату `Updated`, коротко допиши заметку в «Changelog»; синхронизируй статус фич/ручек в `docs/FEATURES.md` (и контракт в `docs/API.md` при изменении API).
3. Контракт API: **вариант B** — ресурс `event` (не `calendar/slots`). JSON **snake_case**.
4. Бэкенд: **Python FastAPI + Postgres**, Docker на VPS.
5. Не коммить секреты (`.env`, пароли VPS, SSH-ключи).

Каталог продукта: [`docs/FEATURES.md`](../../../docs/FEATURES.md) — что умеет МП, какие ручки за что.

## Infra / VPS

- [x] VPS FirstByte Москва `157.228.191.207` (1 vCPU / 1 GB / ~189 ₽)
- [x] Docker + Compose на AlmaLinux 8
- [x] Deploy path: `/opt/freewhen/backend`
- [x] Health: `http://157.228.191.207/health`
- [x] Swagger: `http://157.228.191.207/docs`
- [x] Admin panel: `http://157.228.191.207/admin` (`ADMIN_TOKEN`)
- [x] Admin: удаление аккаунтов (`DELETE /v1/admin/users/{id}` + кнопка в HTML)
- [x] Admin: богатый профиль (avatar/id/email/phone_e164), поиск + фильтры/сортировка
- [ ] Домен + HTTPS
- [ ] Сменить root-пароль VPS (светился в чате)

**SSH (локально у разработчика):** ключ `~/.ssh/freewhen_vps` → `root@157.228.191.207`

## Backend API

Контракт: [`docs/API.md`](../../../docs/API.md)  
Код: [`backend/`](../../../backend/)

### Auth / profile

- [x] `POST /v1/auth/dev` (`ALLOW_DEV_AUTH=true` на стенде для DevDebug one-tap)
- [x] `POST /v1/auth/register` + `POST /v1/auth/login` (пароль 8–72, буква+цифра)
- [x] `POST /v1/auth/google` + реальная verify `id_token` (`GOOGLE_CLIENT_ID`)
- [x] `POST /v1/auth/refresh` (ротация)
- [x] `POST /v1/auth/logout`
- [x] `GET /v1/me`
- [x] `PATCH /v1/me` (имя, avatar_url, phone_hash)
- [x] `DELETE /v1/me`

### Events / days

- [x] `GET/POST /v1/me/events`, `PATCH/DELETE /v1/me/events/{id}`
- [x] `GET /v1/users/{id}/events` (grant + visibility strip)
- [x] `GET /v1/me/days`, `PUT /v1/me/days/{date}/note`
- [x] `GET /v1/users/{id}/days` (только grant=full)

### Contacts / friends

- [x] `POST /v1/contacts/sync` (хеши phone+email → matches, mutual, grant, today_hint)
- [x] `GET /v1/friends`
- [x] Friend match по `email_hash` аккаунта (не только телефон)
- [x] `PUT /v1/visibility/default`
- [x] `PUT /v1/visibility/grants/{user_id}`

### Social

- [x] Comments `GET/POST /v1/comments`
- [x] Proposals confirm/decline + list
- [x] Meeting join + participants
- [x] Notifications list + mark read
- [x] FCM push: `PUT /v1/me/device-token` + send on comment/proposal (нужен Firebase project + service account на VPS)
- [x] Common window: `POST /v1/common-window` + `/propose` (L2 on their free / L1 invite to my free)

## Android MP

- [x] Multimodule MyAuchan-style client
- [x] Auth UI + Google Credential Manager (без mock/skip даже в DevDebug)
- [x] Calendar / friends / feed / profile UI
- [x] Profile stats (свободно/занято сегодня) + локальная аватарка
- [x] Base URL → VPS `http://157.228.191.207/` + cleartext + Bearer interceptor
- [x] `AuthApi` + `AuthRepositoryImpl` ходит в `/v1/auth/*` и `/v1/me`
- [x] `EventsApi` + create/update/delete/dayNote + pull sync своего календаря с сервера
- [x] Contacts sync уже бьёт в API (matches с сервера)
- [x] Убраны Room seed/mock данные (`CalendarSeedData`)
- [x] Comments / proposals / join / notifications → `SocialApi` + сервер
- [x] Чужой календарь viewer через `GET /v1/users/{id}/events` (+ days), cache по `ownerId`
- [x] UI/флоу регистрации своего `phone_hash` (dev-форма email/имя/телефон → `/v1/auth/dev` + `PATCH /v1/me`)
- [x] Auth UX: Google primary (имя/email/аватар из Google, дефолты), телефон опционально в профиле; dev — повторный вход только email
- [x] Logout в профиле (`POST /v1/auth/logout` + локальный wipe → экран входа)
- [x] Live sync календаря: TTL 20s + force для чужого; pull-to-refresh month/day/friends; refresh on resume
- [x] Style B UI: DS-примитивы + все основные экраны (month/day/friends/feed/thread/profile/auth)
- [x] Ошибки через animated snackbar (3с, slide/fade), не inline Text
- [x] Удалённый/протухший аккаунт: boot `GET /v1/me` + 401 → wipe → экран входа (без краша)
- [x] Friends: «пригласить» → share ссылки на TG-канал MyTime Builds (последняя APK)
- [x] FCM client: token → API, MessagingService, POST_NOTIFICATIONS (нужен `google-services.json`)
- [x] Common window MVP: Friends hero A + entry C, picker E, top-3 H, propose L (L2→L1)
- [ ] Push deep link → тред слота (common_window / proposal)
- [ ] Refresh-token interceptor (авто-обновление 401)

## Product growth

Живой чеклист аудитории/delight: [`docs/GROWTH_CHECKLIST.md`](../../../docs/GROWTH_CHECKLIST.md)  
Сейчас в работе: **#2** invite без МП + deep link ([`GROWTH_CHECKLIST.md`](../../../docs/GROWTH_CHECKLIST.md)).  
#1 busy-sync MVP — **done**.

## Product / release leftovers

- [ ] Signing key + AAB для RuStore
- [ ] Скриншоты / иконка 512
- [ ] Публикация RuStore
- [ ] Домен + HTTPS (см. GROWTH #5)

## Changelog

| Date | Note |
|------|------|
| 2026-12-03 | Skill создан. VPS + Docker up. Auth/profile API на проде. Контракт B в docs/API.md. |
| 2026-12-03 | Android auth → VPS. Events + day notes CRUD на бэке задеплоены. |
| 2026-12-03 | Contacts/friends/grants на бэке. Android calendar create/delete/note + pull sync events. |
| 2026-12-03 | Social API (comments/proposals/join/notifications) на VPS. Android без моков: Room cache + реальные ручки, friend viewer по ownerId. |
| 2026-12-03 | Dev-кнопка «Войти тестовым аккаунтом» → tester@freewhen.app (реальные JWT). Legacy guest-access сессии сбрасываются. |
| 2026-12-04 | DevDebug: форма email/имя/телефон → свой аккаунт через `/v1/auth/dev` + `phone_hash` для contacts sync между устройствами. |
| 2026-12-04 | Профиль: «Выйти» — logout на сервере + wipe, переход на экран входа. |
| 2026-12-04 | Fix logout crash: Room wipe на IO; сессию чистим до clearAllTables → остаёмся на экране входа. |
| 2026-12-04 | Профиль: счётчики free/busy за 7 дней; createEvent под syncMutex (не стирается sync'ом). |
| 2026-12-04 | UX видимости слота: «Статус» vs «Что видят друзья» (все детали / только статус / скрыто) + подсказка. |
| 2026-12-04 | Admin panel `/admin`: список юзеров, телефон/события/контакты sync, карточка пользователя. |
| 2026-12-04 | Регистрация: маска телефона +7 + ровно 10 цифр (вставка тоже нормализуется в E.164). |
| 2026-12-04 | Calendar live sync: TTL 20s, force для viewer, pull-to-refresh + ON_RESUME на month/day/friends. |
| 2026-12-04 | Sync UX: Room кэш сразу + фон sync; @Transaction replace; soft resume; без шиммер-прыжков. |
| 2026-12-04 | Create slot sheet Timeline (B): шапка Готово, ось времени + TimePicker, visibility list. |
| 2026-12-04 | DayScreen + FriendsScreen → Style B DS (NavHeader/SheetHeader/SlotCard/PersonRow и др.), без локальных UI-примитивов. |
| 2026-12-04 | Style B на все экраны: DS-примитивы + month/day/friends/feed/thread/profile/auth, строки/инсеты. |
| 2026-12-04 | Auth: Google primary (профиль из Google + дефолты), телефон/имя правятся в профиле; dev login — email-only на повторный вход. |
| 2026-12-04 | Профиль: аватар только из edit-диалога. Friends sync: матч по phone_hash и email_hash аккаунта. |
| 2026-12-04 | Убраны mock/dev-вход; Google id_token verify на API; DevDebug только реальный Google Sign-In. |
| 2026-12-04 | Email/пароль: register+login, валидация 8–72 / буква+цифра; UI рядом с Google. |
| 2026-12-04 | Style B доведён по мокапу на все экраны: text bottom nav, month chip→сегодня, day timeline+slot meta, friends/feed/thread/profile/auth, theme row. |
| 2026-12-04 | DevDebug: кнопка «Тестовый аккаунт (dev)» → tester@freewhen.app; ALLOW_DEV_AUTH=true на VPS. |
| 2026-12-04 | Main topBar под status/cutout + иконки theme/sync/filter/edit; макеты bottom nav в tmp. |
| 2026-12-04 | Bottom nav B Dock: cream-капсула, olive-pill selected, outline icons Calendar/People/Bell/Person. |
| 2026-12-04 | Dock icons IC·04: DateRange / Diversity3 / Campaign / AccountCircle. |
| 2026-12-04 | Day B·Hero: glass topBar, hero-дата, note-card, empty CTA, comments entry + accent badge ring. |
| 2026-12-04 | Thread: fix double IME (adjustNothing + consumeInsets); glass topBar; empty state; composer у клавиатуры. |
| 2026-12-04 | Заметки: ImeAction.Done сохраняет/закрывает клавиатуру (день + слот), кнопка «Сохранить» на day note. |
| 2026-12-04 | Toolbar: отступ 10dp title←back; иконки 40dp (без IconButton min-size), шрифт как был. |
| 2026-12-04 | Profile hero 03: glass card + olive CTA «Добавить телефон» (если нет phone_hash). |
| 2026-12-04 | Settings 02: секции + glass group + solid «Удалить»; «Выйти» olive; confirm dialog danger. |
| 2026-12-04 | Create slot 03: full-screen форма вместо bottom sheet; sticky «Сохранить» над IME. |
| 2026-12-04 | Google OAuth Console: Web + Android DevDebug clients, GOOGLE_WEB_CLIENT_ID локально/на VPS, test user Turin.163@gmail.com. |
| 2026-12-04 | Google Sign-In: fallback GetSignInWithGoogleOption при NoCredentialException (Credential Manager). |
| 2026-12-04 | Профиль: телефон маской +7 (XXX) XXX XX XX; поле в edit только если ещё не задан. |
| 2026-12-04 | phone_hash already taken: свой hash → только local digits; 409 по-русски; освободили mail.ru hash. |
| 2026-12-04 | i18n ошибок: ErrorCodes + strings в core:common (RU), ErrorMessageResolver во всех UI mappers. |
| 2026-12-04 | Admin: удаление аккаунтов (list/detail + DELETE API). Ошибки → FreeWhenErrorSnackbar 3с. |
| 2026-12-04 | Admin UX: avatar/id/email/phone_e164, поиск, фильтры (phone/auth), сортировка; PATCH phone_e164. |
| 2026-12-04 | 401/удалённый аккаунт: validate boot session + UnauthorizedInterceptor → auth, без краша. |
| 2026-12-04 | Fix PATCH /v1/me: `.lowercase()` → `.lower()` (500 при сохранении телефона). |
| 2026-12-04 | Friends sync: читать MSISDN с SIM → phone_hash identity + READ_PHONE_NUMBERS. |
| 2026-12-04 | Friends invite: share текста + ссылки `t.me/+cFLOVrc_A6w2MmRi` (канал сборок). |
| 2026-12-04 | Профиль: можно сменить телефон (поле больше не скрывается после первой привязки); SIM не перетирает ручной номер. |
| 2026-12-04 | `/v1/me` отдаёт `phone_e164` владельцу → профиль показывает активный номер, а не только локальный кэш. |
| 2026-12-04 | FCM push на комментарий/proposal: device_tokens + PUT /v1/me/device-token + Android MessagingService. |
| 2026-12-04 | Firebase project phoneauthentication-9290b: 4 Android apps + google-services.json + SA на VPS, fcm_enabled=true. |
| 2026-12-05 | Common window MVP: API compute+propose (L2/L1), Friends hero A + C, picker E, results H, propose L. |
| 2026-12-05 | Common window: L2 только при полном cover free; smoke find/propose/403 на VPS; Android Instant parse fail-safe. |
| 2026-12-05 | GROWTH_CHECKLIST.md: приоритеты аудитории #1–10; старт #1 busy-sync MVP. |
| 2026-12-05 | #1 busy-sync: `POST /v1/me/events/sync-busy` + device calendar import + Settings toggle. |
| 2026-12-05 | #1 closed: soft sync on foreground/resume (TTL 20m) + Settings hint. Next: GROWTH #2. |
| 2026-12-05 | #1 review fixes: calendar read try/catch, stable merge keys, TTL+mutex, disable after clear. |
| 2026-12-05 | #1 2nd pass: no wipe on calendar read failure; cancel/visible filters + OEM fallback; enable UI rollback. |
| 2026-12-05 | #1 3rd pass: sync-busy clears start_at<to (no stale past); DST calendar-day window; soft-fail TTL; OEM proj fallback. |
| 2026-12-05 | #1 4th pass: wipe by source (not only busy); PATCH imported → 400; range limit by calendar days. |
| 2026-12-05 | #1 5th pass: busy-sync pref per userId + clear on LocalDataWiper (no leak across accounts). |
| 2026-12-05 | #1 hard pass: enable/disable under mutex; token snapshot; all-day TZ; Room overlap; common-window−busy; DELETE 400; UI lock. |
| 2026-12-05 | UI i18n: today_hint free/busy/unknown → RU; chips full/status; common-window без «free»; FCM/errors в strings. |
| 2026-12-05 | Busy window: полный текущий месяц + следующий в последнюю неделю; sync-busy upsert (title/note); PATCH/DELETE imported; Day edit UI. |
| 2026-12-05 | `docs/FEATURES.md`: живой каталог фич МП + ручек API; ссылки из README/API/skill. |
| 2026-12-05 | Rule `freewhen-docs.mdc`: после фичи/правки обязательно обновлять FEATURES/API/roadmap. |
| 2026-12-05 | Rule `freewhen-pre-ship.mdc` + `docs/MR_REVIEW_CHECKLIST.md`: review до commit/push/deploy. |

Updated: 2026-12-05
