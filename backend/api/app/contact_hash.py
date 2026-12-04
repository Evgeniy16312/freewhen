"""Хеши контактов — тот же pepper/алгоритм, что ContactHasher на Android."""

from __future__ import annotations

import hashlib
import re

DEV_PEPPER = "freewhen-dev-pepper"


def normalize_email(raw: str) -> str:
    return (raw or "").strip().lower()


def hash_email(raw: str, pepper: str = DEV_PEPPER) -> str | None:
    normalized = normalize_email(raw)
    if not normalized or "@" not in normalized:
        return None
    payload = f"{pepper}:{normalized}".encode("utf-8")
    return hashlib.sha256(payload).hexdigest()


def normalize_phone(raw: str) -> str:
    digits = re.sub(r"\D+", "", raw or "")
    if digits.startswith("00"):
        digits = digits[2:]
    if len(digits) == 11 and digits.startswith("8"):
        return "7" + digits[1:]
    if len(digits) == 10:
        return "7" + digits
    return digits


def to_e164(raw: str) -> str | None:
    canonical = normalize_phone(raw)
    if len(canonical) == 11 and canonical.startswith("7"):
        return f"+{canonical}"
    return None


def hash_phone(raw: str, pepper: str = DEV_PEPPER) -> str | None:
    canonical = normalize_phone(raw)
    if not canonical:
        return None
    payload = f"{pepper}:{canonical}".encode("utf-8")
    return hashlib.sha256(payload).hexdigest()


def hash_phone_variants(raw: str, pepper: str = DEV_PEPPER) -> list[str]:
    canonical = normalize_phone(raw)
    if not canonical:
        return []
    forms = {canonical}
    if len(canonical) == 11 and canonical.startswith("7"):
        forms.add(canonical[1:])
        forms.add("8" + canonical[1:])
    if len(canonical) == 10:
        forms.add("7" + canonical)
        forms.add("8" + canonical)
    out: list[str] = []
    for form in forms:
        payload = f"{pepper}:{form}".encode("utf-8")
        out.append(hashlib.sha256(payload).hexdigest())
    return list(dict.fromkeys(out))


def format_phone_ru(e164: str | None) -> str | None:
    if not e164:
        return None
    digits = re.sub(r"\D+", "", e164)
    if len(digits) == 11 and digits.startswith("7"):
        n = digits[1:]
        return f"+7 ({n[0:3]}) {n[3:6]} {n[6:8]} {n[8:10]}"
    return e164
