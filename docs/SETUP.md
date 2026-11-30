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

### Dev-логин (каркас)

- Экран auth стартует первым
- Телефон: любой ≥ 11 символов (например `+79001234567`)
- Код OTP: `123456` (заглушка в `AuthRepositoryImpl`)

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

Появится в `backend/` на фазе 1. Пока клиент может работать на fake/local repository.
