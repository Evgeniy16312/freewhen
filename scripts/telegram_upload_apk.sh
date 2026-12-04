#!/usr/bin/env bash
# Upload a FreeWhen/MyTime APK (or AAB) to the Telegram builds channel.
#
# Required env:
#   TELEGRAM_BOT_TOKEN  — from @BotFather
#   TELEGRAM_CHAT_ID    — channel id like -100xxxxxxxxxx (bot must be admin)
#
# Optional:
#   CAPTION             — message caption (default: auto from file + git)
#   APK_PATH            — path to artifact (default: latest app-dev-debug.apk)
#
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEFAULT_APK="$ROOT/android/app/build/outputs/apk/dev/debug/app-dev-debug.apk"
APK_PATH="${APK_PATH:-${1:-$DEFAULT_APK}}"

if [[ -z "${TELEGRAM_BOT_TOKEN:-}" || -z "${TELEGRAM_CHAT_ID:-}" ]]; then
  echo "Set TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID (bot must be channel admin)." >&2
  exit 1
fi

if [[ ! -f "$APK_PATH" ]]; then
  echo "Artifact not found: $APK_PATH" >&2
  echo "Build first, e.g.: (cd android && ./gradlew :app:assembleDevDebug)" >&2
  exit 1
fi

SIZE="$(du -h "$APK_PATH" | awk '{print $1}')"
NAME="$(basename "$APK_PATH")"
SHA="$(cd "$ROOT" && git rev-parse --short HEAD 2>/dev/null || echo unknown)"
BRANCH="$(cd "$ROOT" && git rev-parse --abbrev-ref HEAD 2>/dev/null || echo unknown)"
DATE="$(date '+%Y-%m-%d %H:%M')"

CAPTION="${CAPTION:-MyTime build
• file: ${NAME} (${SIZE})
• git: ${BRANCH}@${SHA}
• when: ${DATE}}"

echo "Uploading ${NAME} → chat ${TELEGRAM_CHAT_ID}..."
RESP="$(curl -sS -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/sendDocument" \
  -F "chat_id=${TELEGRAM_CHAT_ID}" \
  -F "document=@${APK_PATH}" \
  -F "caption=${CAPTION}" \
  -F "disable_notification=false")"

echo "$RESP" | python3 -c '
import json,sys
d=json.load(sys.stdin)
if not d.get("ok"):
    print("Telegram API error:", d, file=sys.stderr)
    sys.exit(1)
msg=d["result"]
print("OK message_id=", msg.get("message_id"), "chat=", msg.get("chat",{}).get("title") or msg.get("chat",{}).get("id"))
'
