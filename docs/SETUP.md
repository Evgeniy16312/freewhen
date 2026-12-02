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

| Variant | applicationId | Пропуск входа | Google |
| --- | --- | --- | --- |
| `devDebug` | `com.freewhen.app.dev.debug` | да | stub, если нет client id; иначе реальный Sign-In |
| `prodDebug` | `com.freewhen.app.debug` | нет | только реальный Google Sign-In |
| `prodRelease` | `com.freewhen.app` | нет | только реальный Google Sign-In |

В Android Studio: Build Variants → `devDebug` для ежедневной разработки, `prodRelease` для RuStore.

### Google Sign-In (Gmail)

1. Google Cloud Console → OAuth 2.0 Client ID типа **Web application** (это `serverClientId` для Credential Manager).
2. Добавь в `android/local.properties` (файл в git не попадает):

```properties
GOOGLE_WEB_CLIENT_ID=123456789-xxxx.apps.googleusercontent.com
```

3. В том же проекте создай OAuth Client **Android** с package name `com.freewhen.app` / `com.freewhen.app.dev` / `*.debug` и SHA-1 debug/upload keystore.

Без `GOOGLE_WEB_CLIENT_ID` на **dev** кнопка «Войти через Google» создаёт локальный stub-аккаунт `dev.user@gmail.com`. На **prod** без client id вход покажет ошибку настройки.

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
