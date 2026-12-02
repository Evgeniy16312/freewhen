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

## Основные эндпоинты

| Метод | Путь | Описание |
|------|------|----------|
| GET | `/health` | health + DB |
| POST | `/v1/auth/dev` | временный вход для разработки |
| POST | `/v1/auth/google` | stub Google (без verify) |
| GET | `/v1/me` | текущий пользователь |
| POST | `/v1/contacts/sync` | sync контактов (пока пустой match) |
| GET | `/v1/notifications` | уведомления |

## Память

Postgres ограничен `shared_buffers=64MB`, контейнеры с `mem_limit=256m`.
