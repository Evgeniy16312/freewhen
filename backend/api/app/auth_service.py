from datetime import datetime, timedelta, timezone
from uuid import UUID

from fastapi import HTTPException, status
from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from app.models import RefreshToken, User
from app.schemas import AuthResponse, UserOut
from app.security import create_access_token, create_refresh_token, hash_token
from app.settings import settings


def to_user_out(user: User) -> UserOut:
    return UserOut(
        id=user.id,
        email=user.email,
        display_name=user.display_name,
        avatar_url=user.avatar_url,
        is_guest=user.is_guest,
        phone_hash=user.phone_hash,
        default_visibility=user.default_visibility,
    )


def issue_tokens(db: Session, user: User) -> AuthResponse:
    access = create_access_token(user.id)
    refresh = create_refresh_token()
    db.add(
        RefreshToken(
            user_id=user.id,
            token_hash=hash_token(refresh),
            expires_at=datetime.now(timezone.utc)
            + timedelta(days=settings.refresh_token_ttl_days),
        ),
    )
    db.commit()
    return AuthResponse(
        access_token=access,
        refresh_token=refresh,
        user=to_user_out(user),
    )


def get_or_create_google_user(
    db: Session,
    *,
    id_token: str,
    email: str | None,
    display_name: str | None,
) -> User:
    token = id_token.strip()
    if not token:
        raise HTTPException(status_code=400, detail="id_token required")

    google_sub = f"stub:{hash_token(token)[:32]}"
    user = db.scalar(select(User).where(User.google_sub == google_sub))
    if user is not None:
        return user

    resolved_email = (email or "").strip().lower()
    if not resolved_email:
        resolved_email = f"google-{hash_token(token)[:10]}@users.freewhen.local"

    existing_by_email = db.scalar(select(User).where(User.email == resolved_email))
    if existing_by_email is not None:
        if existing_by_email.google_sub and existing_by_email.google_sub != google_sub:
            raise HTTPException(status_code=409, detail="Email already linked to another account")
        existing_by_email.google_sub = google_sub
        if display_name:
            existing_by_email.display_name = display_name.strip()
        existing_by_email.is_guest = False
        db.commit()
        db.refresh(existing_by_email)
        return existing_by_email

    user = User(
        email=resolved_email,
        display_name=(display_name or "").strip() or resolved_email.split("@")[0],
        google_sub=google_sub,
        is_guest=False,
    )
    db.add(user)
    db.commit()
    db.refresh(user)
    return user


def get_or_create_dev_user(db: Session, *, email: str, display_name: str) -> User:
    normalized = email.strip().lower()
    if "@" not in normalized:
        raise HTTPException(status_code=400, detail="Invalid email")
    user = db.scalar(select(User).where(User.email == normalized))
    if user is None:
        user = User(
            email=normalized,
            display_name=display_name.strip() or normalized.split("@")[0],
            is_guest=False,
        )
        db.add(user)
        db.commit()
        db.refresh(user)
        return user
    if display_name.strip() and user.display_name != display_name.strip():
        user.display_name = display_name.strip()
        db.commit()
        db.refresh(user)
    return user


def rotate_refresh_token(db: Session, refresh_token: str) -> AuthResponse:
    token_hash = hash_token(refresh_token)
    row = db.scalar(select(RefreshToken).where(RefreshToken.token_hash == token_hash))
    if row is None:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid refresh token")
    if row.expires_at < datetime.now(timezone.utc):
        db.delete(row)
        db.commit()
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Refresh token expired")

    user = db.get(User, row.user_id)
    if user is None:
        db.delete(row)
        db.commit()
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="User not found")

    db.delete(row)
    db.commit()
    return issue_tokens(db, user)


def logout_user(
    db: Session,
    *,
    user_id: UUID | None,
    refresh_token: str | None,
) -> None:
    if refresh_token:
        db.execute(
            delete(RefreshToken).where(RefreshToken.token_hash == hash_token(refresh_token)),
        )
    elif user_id is not None:
        db.execute(delete(RefreshToken).where(RefreshToken.user_id == user_id))
    db.commit()


def delete_account(db: Session, user: User) -> None:
    db.delete(user)
    db.commit()
