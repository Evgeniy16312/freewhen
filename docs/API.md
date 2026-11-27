# API draft (черновик)

Base URL: `https://api.freewhen.app/v1` (позже)

Auth: `Authorization: Bearer <access_token>`

## Auth

### `POST /auth/otp/request`

```json
{ "phone": "+79001234567" }
```

### `POST /auth/otp/verify`

```json
{ "phone": "+79001234567", "code": "123456" }
```

Ответ: `{ "accessToken", "refreshToken", "user" }`

## Contacts

### `POST /contacts/sync`

```json
{ "hashes": ["abc...", "def..."] }
```

Ответ: список матчей `{ "userId", "displayName", "avatarUrl?", "mutual": true }`

## Visibility

### `PUT /visibility/default`

```json
{ "level": "free_busy" }
```

### `PUT /visibility/grants/{viewerId}`

```json
{ "level": "full" | "free_busy" | "none" }
```

## Events

### `GET /me/events?from=&to=`

### `POST /me/events`

```json
{
  "startAt": "2026-11-27T16:00:00Z",
  "endAt": "2026-11-27T18:00:00Z",
  "status": "free",
  "visibility": "public_to_friends",
  "title": "Свободен",
  "note": "можно центр"
}
```

### `GET /users/{userId}/events?from=&to=`

Только при наличии grant; поля зависят от уровня видимости.

## Comments

### `GET /events/{eventId}/comments`

### `POST /events/{eventId}/comments`

```json
{ "body": "давай в 19:30", "privateThread": false }
```

### `POST /events/{eventId}/confirm` / `decline`

Владелец подтверждает предложение (из комментария или отдельной сущности proposal — уточним в реализации).

## Notifications

### `GET /notifications`

### `POST /notifications/read`

Черновик будет уточняться в фазе 1–3.
