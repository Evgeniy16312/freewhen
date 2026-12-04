# FreeWhen backend

Лёгкий API для VPS 1 ГБ: FastAPI + Postgres 16 (Docker Compose).

## На сервере

```bash
cd /opt/freewhen/backend
cp .env.example .env   # заполнить секреты
docker compose up -d --build
curl http://127.0.0.1/health
```

Публично: `http://<IP>/health`, docs: `http://<IP>/docs`.

## Push (FCM)

1. Firebase Console → создать/открыть проект → добавить Android apps (`com.freewhen.app`, `.dev`, `.debug` suffixes).
2. Скачать `google-services.json` → `android/app/google-services.json`.
3. Project settings → Service accounts → Generate new private key →  
   `cp …json backend/secrets/fcm-service-account.json`
4. В `.env`: `FCM_PROJECT_ID=<firebase project id>`
5. `docker compose up -d --build` + SQL `postgres/migrate_device_tokens.sql` на существующем volume.

## Основные эндпоинты

| Метод | Путь | Описание |
|------|------|----------|
| GET | `/health` | health + DB |
| POST | `/v1/auth/dev` | временный вход для разработки |
| POST | `/v1/auth/google` | Google id_token verify |
| GET | `/v1/me` | текущий пользователь |
| PUT | `/v1/me/device-token` | регистрация FCM токена |
| POST | `/v1/contacts/sync` | sync контактов |
| GET | `/v1/notifications` | уведомления |

## Память

Postgres ограничен `shared_buffers=64MB`, контейнеры с `mem_limit=256m`.
