# Setup окружения

## Нужно установить

1. **Android Studio** (Ladybug/最新 стабильная) — https://developer.android.com/studio  
   В комплекте: JDK 17, Android SDK, эмулятор.
2. **Git**
3. **GitHub CLI (`gh`)** — для работы с репозиторием

На момент создания репозитория на машине `java` / Android Studio в PATH могли отсутствовать — открой проект через Android Studio, она подтянет SDK.

## Открыть проект

1. Android Studio → Open → `android/`
2. Sync Gradle
3. Создать эмулятор (API 34+) или подключить устройство с USB debugging
4. Run `app`

## Подпись релиза (позже)

1. Создать upload keystore **вне репозитория**
2. `android/keystore.properties` в `.gitignore` (уже игнорируем секреты)
3. Настроить `signingConfigs` в `app/build.gradle.kts`

## GitHub

```bash
gh auth login
gh repo view Evgeniy16312/freewhen
```

**Не используйте recovery codes GitHub как способ логина в CLI** и не кладите их в проект. Если коды светились в чате — сгенерируйте новые в GitHub → Settings → Password and authentication.

## Backend

Появится в `backend/` на фазе 1. Пока клиент может работать на fake/local repository.
