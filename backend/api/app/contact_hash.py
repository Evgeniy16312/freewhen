"""Хеши контактов — тот же pepper/алгоритм, что ContactHasher на Android."""

from __future__ import annotations

import hashlib

DEV_PEPPER = "freewhen-dev-pepper"


def normalize_email(raw: str) -> str:
    return (raw or "").strip().lower()


def hash_email(raw: str, pepper: str = DEV_PEPPER) -> str | None:
    normalized = normalize_email(raw)
    if not normalized or "@" not in normalized:
        return None
    payload = f"{pepper}:{normalized}".encode("utf-8")
    return hashlib.sha256(payload).hexdigest()
