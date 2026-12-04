"""Простая стандартная политика пароля (не «банк-уровень»)."""

from __future__ import annotations

import re

from fastapi import HTTPException

MIN_LEN = 8
MAX_LEN = 72  # bcrypt


def validate_password(password: str) -> str:
    value = password or ""
    if value != value.strip() or any(ch.isspace() for ch in value):
        raise HTTPException(status_code=400, detail="Пароль не должен содержать пробелы")
    if len(value) < MIN_LEN:
        raise HTTPException(
            status_code=400,
            detail=f"Пароль: минимум {MIN_LEN} символов",
        )
    if len(value) > MAX_LEN:
        raise HTTPException(
            status_code=400,
            detail=f"Пароль: максимум {MAX_LEN} символов",
        )
    if not re.search(r"[A-Za-zА-Яа-яЁё]", value):
        raise HTTPException(status_code=400, detail="Пароль: нужна хотя бы одна буква")
    if not re.search(r"\d", value):
        raise HTTPException(status_code=400, detail="Пароль: нужна хотя бы одна цифра")
    return value
