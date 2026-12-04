# Памятка: сборка и выгрузка в Telegram

Канал: **MyTime Builds** · бот `@apk_my_time_bot`  
Секреты: `~/.freewhen/telegram.env` (не в git)

```bash
source ~/.freewhen/telegram.env
```

Скрипт выгрузки (из корня репо `freewhen/`):

```bash
./scripts/telegram_upload_apk.sh
# или с явным путём:
APK_PATH=путь/к/файлу.apk ./scripts/telegram_upload_apk.sh
```

---

## Dev Debug (ежедневная сборка)

`applicationId`: `com.freewhen.app.dev.debug`  
Есть кнопка тестового входа.

**Собрать:**

```bash
cd android && ./gradlew :app:assembleDevDebug
```

APK: `app/build/outputs/apk/dev/debug/app-dev-debug.apk`

**Собрать и сразу в канал (одна команда из корня репо):**

```bash
source ~/.freewhen/telegram.env && \
  (cd android && ./gradlew :app:assembleDevDebug) && \
  ./scripts/telegram_upload_apk.sh
```

---

## Prod Release (релизная)

`applicationId`: `com.freewhen.app`  
Нужен `android/keystore.properties` + keystore (см. `keystore.properties.example`).

Без keystore Gradle всё равно соберёт APK, но файл будет  
`app-prod-release-unsigned.apk` (на устройство ставится плохо / не для стора).

**Собрать APK:**

```bash
cd android && ./gradlew :app:assembleProdRelease
```

APK (с подписью): `app/build/outputs/apk/prod/release/app-prod-release.apk`  
APK (без keystore): `app/build/outputs/apk/prod/release/app-prod-release-unsigned.apk`

**Собрать AAB (RuStore / Play):**

```bash
cd android && ./gradlew :app:bundleProdRelease
```

AAB: `app/build/outputs/bundle/prodRelease/app-prod-release.aab`

**Собрать APK и сразу в канал:**

```bash
source ~/.freewhen/telegram.env && \
  (cd android && ./gradlew :app:assembleProdRelease) && \
  APK_PATH="$(ls android/app/build/outputs/apk/prod/release/app-prod-release*.apk | head -1)" \
  CAPTION='MyTime prodRelease' \
  ./scripts/telegram_upload_apk.sh
```

---

## Другие полезные варианты

| Задача | Команда |
|--------|---------|
| Dev Release | `./gradlew :app:assembleDevRelease` |
| Prod Debug | `./gradlew :app:assembleProdDebug` |
| Поставить на эмулятор (devDebug) | `./gradlew :app:installDevDebug` |

Все `./gradlew` — из каталога `android/`.

**Сессия / логин:** обычная переустановка — только `adb install -r` или `installDevDebug`.  
Не делать `adb uninstall` / `pm clear` без нужды: они стирают DataStore `auth_session` и получается «логаут».

---

## Если выгрузка падает

1. `source ~/.freewhen/telegram.env` — есть `TELEGRAM_BOT_TOKEN` и `TELEGRAM_CHAT_ID`
2. Бот — админ канала с правом **Post messages**
3. Файл APK/AAB &lt; 50 MB (лимит Bot API)
