# Pre-ship / MR checklist (FreeWhen)

Быстрый проход **перед** `git commit`, `git push`, деплоем API и сборкой APK.  
Агент обязан прогнать его сам (rule `freewhen-pre-ship.mdc`), не ждать «проверь ещё раз».

Легенда: ✅ ok · ⚠️ риск (починить или явно зафиксировать) · ❌ блокер (не шипить)

---

## 0. Scope (30 сек)

- [ ] Понятно, **что** меняется для пользователя / API
- [ ] Diff только по задаче — нет случайных файлов, секретов (`.env`, ключи, `google-services` лишнего)
- [ ] Доки синхронизированы (`FEATURES.md` / `API.md` / roadmap skill) — см. `freewhen-docs.mdc`

---

## 1. Архитектура Android (блокеры)

- [ ] `feature` **не** тянет `:data` / Retrofit / DTO / Room
- [ ] DTO только в network/data; domain чистый
- [ ] UI ← UiModel из mapper; Compose не знает domain-репозитории
- [ ] MVI: ViewModel = фасад Intent→delegate; логика в IntentDelegate; Reducer чистый
- [ ] Сеть/корутины через `launchRequest` / Either — не голый `scope.launch` + try/catch в UI
- [ ] Навигация только через **Effect**, не `NavController` из Composable-колбэков бизнес-логики
- [ ] Строки в `strings.xml` (RU), отступы `Size.dp*`, не хардкод англ. в UI

## 2. Баги и гонки (часто ломает прод)

- [ ] Нет wipe/replace данных при ошибке чтения (fail ≠ empty)
- [ ] Sync/import под mutex / без гонки enable↔soft-sync
- [ ] Учёт userId сессии (pref/token не текут на другой аккаунт)
- [ ] TTL/кэш: force только там, где нужно; resume не долбит API без нужды
- [ ] Instant/TZ/DST: окна по **calendar days**, не «+N часов» вслепую
- [ ] После create/update/delete локальный кэш согласован с сервером (не затрёт sync)
- [ ] Imported busy: title/note не затираются sync; PATCH/DELETE поведение совпадает с `API.md`

## 3. Backend / API

- [ ] snake_case, ресурс `event`, контракт = `docs/API.md`
- [ ] Auth на всех приватных ручках; чужие данные только через grant
- [ ] Валидация диапазонов/enum; осмысленные 4xx
- [ ] Нет утечки `phone_e164` / внутренних полей чужим
- [ ] Миграции/совместимость: старый клиент не падает без нужды

## 4. Стиль и поддерживаемость

- [ ] Имена/слой как в соседнем коде; без god-файлов «заодно»
- [ ] Нет мёртвого кода, закомментированных кусков, `TODO` без тикета/смысла в роадмапе
- [ ] Ошибки → `ErrorCodes` + RU strings через `ErrorMessageResolver`
- [ ] Логи без ПДн/токенов
- [ ] Python: типы/зависимости как в существующих routers

## 5. Проверки перед шипом

| Шаг | Команда / действие | Когда |
|-----|-------------------|--------|
| Compile | `./gradlew :app:compileDevDebugKotlin` (или затронутые модули) | любой Android diff |
| API smoke | `curl` health + затронутая ручка на VPS | после deploy backend |
| Deploy | rsync/scp + `docker compose up -d --build api` | если менялся `backend/` |
| Docs | FEATURES + API + skill | смысловой diff |
| Commit | только по просьбе пользователя; message = **why** | |
| Push / APK / TG | только по просьбе пользователя | |

---

## 6. Отчёт агента (в чат, коротко)

Перед commit/push/deploy напиши 3–6 пунктов:

1. Что проверил по чеклисту (архитектура / гонки / API / compile)
2. Что поправил в этом же проходе (если нашёл)
3. Оставшиеся ⚠️ (если есть) — почему не блокер
4. Доки обновлены: да/нет + какие файлы

Не ок: «вроде всё хорошо» без пунктов.  
Не ок: пуш/деплой при ❌ блокере.

Updated: 2026-12-05
