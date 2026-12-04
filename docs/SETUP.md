# Setup окружения

## Нужно установить

1. **Android Studio** — https://developer.android.com/studio (SDK + эмулятор)
2. **JDK 17** (Temurin / Studio JBR 17). JDK 25 из свежего Android Studio для Gradle 8.9 не подходит — укажи JDK 17 в Settings → Build → Gradle → Gradle JDK
3. **Git**, **GitHub CLI (`gh`)**

`android/local.properties` создаётся локально (sdk.dir) и в git не попадает.

## Открыть проект

1. Android Studio → Open → `android/`
2. Sync Gradle (модули подтянутся из `settings.gradle.kts`)
3. Создать эмулятор (API 34+) или подключить устройство с USB debugging
4. Run конфигурацию `app`

### Flavors: `dev` и `prod`

| Variant | applicationId | Вход |
| --- | --- | --- |
| `devDebug` | `com.freewhen.app.dev.debug` | Google / email+пароль / кнопка «Тестовый аккаунт (dev)» |
| `prodDebug` | `com.freewhen.app.debug` | Google / email+пароль |
| `prodRelease` | `com.freewhen.app` | Google / email+пароль |

В **DevDebug** есть one-tap вход на `tester@freewhen.app` через `POST /v1/auth/dev` (нужен `ALLOW_DEV_AUTH=true` на API). Stub Google **отключён**.

В Android Studio: Build Variants → `devDebug` для ежедневной разработки, `prodRelease` для RuStore.

### Google Sign-In (Gmail)

1. [Google Cloud Console](https://console.cloud.google.com/apis/credentials) → OAuth 2.0 Client ID типа **Web application** (это `serverClientId` для Credential Manager).
2. Тот же Client ID добавь:
   - в `android/local.properties` (не в git):
```properties
GOOGLE_WEB_CLIENT_ID=123456789-xxxx.apps.googleusercontent.com
```
   - на VPS в `/opt/freewhen/backend/.env` как `GOOGLE_CLIENT_ID=...` (и `docker compose up -d --build api`).
3. В том же проекте создай OAuth Client **Android** для каждого package + SHA-1:
   - `com.freewhen.app.dev.debug` — debug SHA-1 (обычно `~/.android/debug.keystore`, пароль `android`)
   - `com.freewhen.app` — upload/release SHA-1

Без `GOOGLE_WEB_CLIENT_ID` кнопка входа покажет ошибку настройки (stub больше нет).

## Подпись релиза

1. Создать upload keystore **вне репозитория**:
   ```bash
   keytool -genkeypair -v -keystore freewhen-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias freewhen
   ```
2. Скопировать `android/keystore.properties.example` → `android/keystore.properties` и заполнить пути/пароли (`keystore.properties` в `.gitignore`).
3. В `app/build.gradle.kts` уже есть `signingConfigs.release` — подхватится, если файл существует.
4. Сборка: `./gradlew :app:bundleRelease` или `:app:assembleRelease`.

## GitHub

```bash
gh auth login
gh repo view Evgeniy16312/freewhen
```

**Не используйте recovery codes GitHub как способ логина в CLI** и не кладите их в проект. Если коды светились в чате — сгенерируйте новые в GitHub → Settings → Password and authentication.

## Backend

Код: `backend/` (FastAPI + Postgres, Docker Compose).

Прод-VPS (FirstByte, Москва):

- API: `http://157.228.191.207/`
- Health: `http://157.228.191.207/health`
- Swagger: `http://157.228.191.207/docs`
- На сервере: `/opt/freewhen/backend` → `docker compose up -d --build`

Пока без HTTPS/домена. Клиент пока может работать на локальном repository; сеть подключим следующим шагом.
