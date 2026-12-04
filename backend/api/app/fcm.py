"""FCM HTTP v1 sender. No-op until FCM_PROJECT_ID + service account are configured."""

from __future__ import annotations

import json
import logging
from functools import lru_cache
from typing import Any
from uuid import UUID

import google.auth.transport.requests
import requests
from google.oauth2 import service_account
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.models import DeviceToken
from app.settings import settings

logger = logging.getLogger(__name__)

_FCM_SCOPE = "https://www.googleapis.com/auth/firebase.messaging"

_TITLES = {
    "comment_created": "Новый комментарий",
    "proposal_created": "Новое предложение",
    "proposal_confirmed": "Встреча подтверждена",
    "proposal_declined": "Предложение отклонено",
    "meeting_joined": "Участник присоединился",
    "common_window_invite": "Общее окно",
}


def push_copy(type_: str, payload: dict[str, Any]) -> tuple[str, str]:
    author = str(payload.get("author_name") or payload.get("display_name") or "").strip()
    text = str(payload.get("body") or "").strip()
    title = _TITLES.get(type_, "MyTime")
    if type_ in {"comment_created", "proposal_created", "common_window_invite"}:
        body = ": ".join(p for p in (author, text) if p) or title
    elif type_ == "proposal_confirmed":
        body = text or "Предложение принято"
    elif type_ == "proposal_declined":
        body = text or "Отклонено"
    elif type_ == "meeting_joined":
        body = author or "Новый участник"
    else:
        body = text or author or title
    return title, body


@lru_cache(maxsize=1)
def _credentials() -> service_account.Credentials | None:
    raw = (settings.fcm_service_account_json or "").strip()
    path = (settings.fcm_service_account_file or "").strip()
    if not settings.fcm_project_id.strip():
        return None
    try:
        if raw:
            info = json.loads(raw)
            return service_account.Credentials.from_service_account_info(
                info,
                scopes=[_FCM_SCOPE],
            )
        if path:
            return service_account.Credentials.from_service_account_file(
                path,
                scopes=[_FCM_SCOPE],
            )
    except Exception:  # noqa: BLE001
        logger.exception("FCM credentials load failed")
    return None


def fcm_enabled() -> bool:
    return _credentials() is not None


def _access_token() -> str | None:
    creds = _credentials()
    if creds is None:
        return None
    if not creds.valid:
        creds.refresh(google.auth.transport.requests.Request())
    return creds.token


def _send_one(*, token: str, title: str, body: str, data: dict[str, str]) -> str:
    """Returns ok | dead | error."""
    project_id = settings.fcm_project_id.strip()
    access = _access_token()
    if not project_id or not access:
        return "error"

    url = f"https://fcm.googleapis.com/v1/projects/{project_id}/messages:send"
    payload = {
        "message": {
            "token": token,
            "notification": {"title": title, "body": body},
            "data": data,
            "android": {
                "priority": "HIGH",
                "notification": {
                    "channel_id": "freewhen_events",
                    "notification_priority": "PRIORITY_DEFAULT",
                },
            },
        },
    }
    try:
        resp = requests.post(
            url,
            headers={
                "Authorization": f"Bearer {access}",
                "Content-Type": "application/json; UTF-8",
            },
            json=payload,
            timeout=8,
        )
    except Exception:  # noqa: BLE001
        logger.exception("FCM send network error")
        return "error"

    if resp.status_code == 200:
        return "ok"

    text = resp.text.lower()
    if resp.status_code in {400, 404} and any(
        s in text
        for s in (
            "unregistered",
            "not-found",
            "invalid-argument",
            "registration-token",
            "third-party-auth-error",
        )
    ):
        logger.info("FCM dropping dead token (%s)", resp.status_code)
        return "dead"

    logger.warning("FCM send failed %s: %s", resp.status_code, resp.text[:300])
    return "error"


def notify_user_devices(
    db: Session,
    *,
    user_id: UUID,
    type_: str,
    payload: dict[str, Any],
    notification_id: UUID | None = None,
) -> None:
    if not fcm_enabled():
        return

    title, body = push_copy(type_, payload)
    data = {str(k): str(v) for k, v in payload.items() if v is not None}
    data["type"] = type_
    if notification_id is not None:
        data["notification_id"] = str(notification_id)

    tokens = list(
        db.scalars(select(DeviceToken).where(DeviceToken.user_id == user_id)).all(),
    )
    if not tokens:
        return

    dirty = False
    for row in tokens:
        result = _send_one(token=row.token, title=title, body=body, data=data)
        if result == "dead":
            db.delete(row)
            dirty = True
    if dirty:
        try:
            db.commit()
        except Exception:  # noqa: BLE001
            db.rollback()
