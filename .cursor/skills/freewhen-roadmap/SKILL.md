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

1. **Перед работой** — прочитай этот файл и `docs/API.md`.
2. **После завершения задачи** — обнови чекбоксы здесь (`[ ]` → `[x]`), дату `Updated`, коротко допиши заметку в «Changelog».
3. Контракт API: **вариант B** — ресурс `event` (не `calendar/slots`). JSON **snake_case**.
4. Бэкенд: **Python FastAPI + Postgres**, Docker на VPS.
5. Не коммить секреты (`.env`, пароли VPS, SSH-ключи).

## Infra / VPS

- [x] VPS FirstByte Москва `157.228.191.207` (1 vCPU / 1 GB / ~189 ₽)
- [x] Docker + Compose на AlmaLinux 8
- [x] Deploy path: `/opt/freewhen/backend`
- [x] Health: `http://157.228.191.207/health`
- [x] Swagger: `http://157.228.191.207/docs`
- [ ] Домен + HTTPS
- [ ] Сменить root-пароль VPS (светился в чате)

**SSH (локально у разработчика):** ключ `~/.ssh/freewhen_vps` → `root@157.228.191.207`

## Backend API

Контракт: [`docs/API.md`](../../../docs/API.md)  
Код: [`backend/`](../../../backend/)

### Auth / profile

- [x] `POST /v1/auth/dev`
- [x] `POST /v1/auth/google` (stub без Google verify)
- [x] `POST /v1/auth/refresh` (ротация)
- [x] `POST /v1/auth/logout`
- [x] `GET /v1/me`
- [x] `PATCH /v1/me` (имя, avatar_url, phone_hash)
- [x] `DELETE /v1/me`
- [ ] Реальная верификация Google `id_token` (`GOOGLE_CLIENT_ID`)

### Events / days

- [x] `GET/POST /v1/me/events`, `PATCH/DELETE /v1/me/events/{id}`
- [x] `GET /v1/users/{id}/events` (grant + visibility strip)
- [x] `GET /v1/me/days`, `PUT /v1/me/days/{date}/note`
- [x] `GET /v1/users/{id}/days` (только grant=full)

### Contacts / friends

- [x] `POST /v1/contacts/sync` (хеши → matches, mutual, grant, today_hint)
- [x] `GET /v1/friends`
- [x] `PUT /v1/visibility/default`
- [x] `PUT /v1/visibility/grants/{user_id}`

### Social

- [x] Comments `GET/POST /v1/comments`
- [x] Proposals confirm/decline + list
- [x] Meeting join + participants
- [x] Notifications list + mark read

## Android MP

- [x] Multimodule MyAuchan-style client
- [x] Auth UI + Google Credential Manager / dev skip
- [x] Calendar / friends / feed / profile UI
- [x] Profile stats (свободно/занято сегодня) + локальная аватарка
- [x] Base URL → VPS `http://157.228.191.207/` + cleartext + Bearer interceptor
- [x] `AuthApi` + `AuthRepositoryImpl` ходит в `/v1/auth/*` и `/v1/me`
- [x] `EventsApi` + create/delete/dayNote + pull sync своего календаря с сервера
- [x] Contacts sync уже бьёт в API (matches с сервера)
- [x] Убраны Room seed/mock данные (`CalendarSeedData`)
- [x] Comments / proposals / join / notifications → `SocialApi` + сервер
- [x] Чужой календарь viewer через `GET /v1/users/{id}/events` (+ days), cache по `ownerId`
- [ ] UI/флоу регистрации своего `phone_hash` (чтобы матчинг друзей работал end-to-end)
- [ ] Refresh-token interceptor (авто-обновление 401)

## Product / release leftovers

- [ ] Signing key + AAB для RuStore
- [ ] Скриншоты / иконка 512
- [ ] Публикация RuStore

## Changelog

| Date | Note |
|------|------|
| 2026-12-03 | Skill создан. VPS + Docker up. Auth/profile API на проде. Контракт B в docs/API.md. |
| 2026-12-03 | Android auth → VPS. Events + day notes CRUD на бэке задеплоены. |
| 2026-12-03 | Contacts/friends/grants на бэке. Android calendar create/delete/note + pull sync events. |
| 2026-12-03 | Social API (comments/proposals/join/notifications) на VPS. Android без моков: Room cache + реальные ручки, friend viewer по ownerId. |
| 2026-12-03 | Dev-кнопка «Войти тестовым аккаунтом» → tester@freewhen.app (реальные JWT). Legacy guest-access сессии сбрасываются. |

Updated: 2026-12-03
