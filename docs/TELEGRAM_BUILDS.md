# Канал сборок MyTime (Telegram)

Куда складываем APK/AAB текущей МП: канал **MyTime Builds**.

Invite: `https://t.me/+cFLOVrc_A6w2MmRi`  
Бот: `@apk_my_time_bot` (админ, Post messages)  
`chat_id`: `-1005782915462` (хранить в `~/.freewhen/telegram.env`, не в git)

## 1. Создать канал (один раз)

В Telegram:

1. Меню → **New Channel** / «Новый канал»
2. Название: `MyTime Builds`
3. Описание: `Внутренние сборки MyTime / FreeWhen (dev APK). Не публичный стор.`
4. Тип: **Private** (пока только свои)
5. Добавить себя как владельца

Скопируй ссылку-приглашение или `@username`, если сделаешь публичным.

## 2. Бот для выгрузки

1. Открой [@BotFather](https://t.me/BotFather) → `/newbot`
2. Имя: `MyTime Builds Bot`, username например `mytime_builds_bot`
3. Сохрани **token** (`123456:ABC...`)
4. В канале: **Administrators** → Add Admin → выбери бота  
   Права минимум: **Post messages** (+ опционально Edit)
5. Узнай `chat_id` канала:
   - напиши любое сообщение в канал;
   - открой в браузере:  
     `https://api.telegram.org/bot<TOKEN>/getUpdates`  
   - или добавь [@userinfobot](https://t.me/userinfobot) / перешли пост боту `@RawDataBot` — в ответе будет `-100...`

## 3. Локальные секреты (не в git)

В `~/.freewhen/telegram.env` (или любой путь вне репо):

```bash
export TELEGRAM_BOT_TOKEN='...'
export TELEGRAM_CHAT_ID='-100...'
```

`source ~/.freewhen/telegram.env` перед выгрузкой.

## 4. Собрать и залить

```bash
cd android && ./gradlew :app:assembleDevDebug
cd ..
source ~/.freewhen/telegram.env
./scripts/telegram_upload_apk.sh
```

Или явный путь:

```bash
APK_PATH=android/app/build/outputs/apk/dev/debug/app-dev-debug.apk \
  ./scripts/telegram_upload_apk.sh
```

Для prod later:

```bash
# после assembleProdRelease / AAB
APK_PATH=android/app/build/outputs/apk/prod/release/app-prod-release.apk \
  CAPTION='MyTime prodRelease' \
  ./scripts/telegram_upload_apk.sh
```

Лимит Bot API на документ: **50 MB**. Наш `devDebug` ~20 MB — ок.

## 5. Что пишем в подписи

Скрипт сам добавляет: имя файла, размер, `branch@sha`, дату.
