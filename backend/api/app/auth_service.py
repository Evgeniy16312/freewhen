from datetime import datetime, timedelta, timezone
from uuid import UUID

from fastapi import HTTPException, status
from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from app.contact_hash import hash_email
from app.google_verify import verify_google_id_token
from app.models import RefreshToken, User
from app.password_hash import hash_password, verify_password
from app.password_policy import validate_password
from app.schemas import AuthResponse, UserOut
from app.security import create_access_token, create_refresh_token, hash_token
from app.settings import settings


def _ensure_email_hash(user: User) -> None:
    computed = hash_email(user.email)
    if computed and user.email_hash != computed:
        user.email_hash = computed


def to_user_out(user: User) -> UserOut:
    return UserOut(
        id=user.id,
        email=user.email,
        display_name=user.display_name,
        avatar_url=user.avatar_url,
        is_guest=user.is_guest,
        phone_hash=user.phone_hash,
        phone_e164=user.phone_e164,
        default_visibility=user.default_visibility,
    )


def issue_tokens(db: Session, user: User) -> AuthResponse:
    _ensure_email_hash(user)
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
    db.refresh(user)
    return AuthResponse(
        access_token=access,
        refresh_token=refresh,
        user=to_user_out(user),
    )


def get_or_create_google_user(
    db: Session,
    *,
    id_token: str,
    email: str | None = None,
    display_name: str | None = None,
) -> User:
    """Вход только после verify Google OIDC id_token. Клиентские email/name — подсказки, не источник истины."""
    claims = verify_google_id_token(id_token)
    google_sub = str(claims["sub"]).strip()
    resolved_email = str(claims["email"]).strip().lower()
    token_name = (claims.get("name") or "").strip()
    hint_name = (display_name or "").strip()
    resolved_name = token_name or hint_name or resolved_email.split("@")[0]
    # email из клиента игнорируем, если отличается от verified claims
    _ = email

    user = db.scalar(select(User).where(User.google_sub == google_sub))
    if user is not None:
        changed = False
        if user.email != resolved_email:
            conflict = db.scalar(
                select(User).where(User.email == resolved_email, User.id != user.id),
            )
            if conflict is not None:
                raise HTTPException(status_code=409, detail="Email already linked to another account")
            user.email = resolved_email
            changed = True
        if not (user.display_name or "").strip() and resolved_name:
            user.display_name = resolved_name
            changed = True
        _ensure_email_hash(user)
        user.is_guest = False
        if changed:
            db.commit()
            db.refresh(user)
        return user

    existing_by_email = db.scalar(select(User).where(User.email == resolved_email))
    if existing_by_email is not None:
        if existing_by_email.google_sub and existing_by_email.google_sub != google_sub:
            raise HTTPException(status_code=409, detail="Email already linked to another account")
        existing_by_email.google_sub = google_sub
        if not (existing_by_email.display_name or "").strip() and resolved_name:
            existing_by_email.display_name = resolved_name
        existing_by_email.is_guest = False
        _ensure_email_hash(existing_by_email)
        db.commit()
        db.refresh(existing_by_email)
        return existing_by_email

    user = User(
        email=resolved_email,
        display_name=resolved_name,
        google_sub=google_sub,
        email_hash=hash_email(resolved_email),
        is_guest=False,
    )
    db.add(user)
    db.commit()
    db.refresh(user)
    return user


def register_with_password(
    db: Session,
    *,
    email: str,
    password: str,
    display_name: str | None,
) -> User:
    normalized = email.strip().lower()
    if "@" not in normalized:
        raise HTTPException(status_code=400, detail="Invalid email")
    password = validate_password(password)
    existing = db.scalar(select(User).where(User.email == normalized))
    if existing is not None:
        raise HTTPException(status_code=409, detail="Этот email уже зарегистрирован")
    name = (display_name or "").strip() or normalized.split("@")[0]
    user = User(
        email=normalized,
        display_name=name,
        password_hash=hash_password(password),
        email_hash=hash_email(normalized),
        is_guest=False,
    )
    db.add(user)
    db.commit()
    db.refresh(user)
    return user


def login_with_password(db: Session, *, email: str, password: str) -> User:
    normalized = email.strip().lower()
    user = db.scalar(select(User).where(User.email == normalized))
    if user is None or not verify_password(password, user.password_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Неверный email или пароль",
        )
    user.is_guest = False
    _ensure_email_hash(user)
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
            email_hash=hash_email(normalized),
            is_guest=False,
        )
        db.add(user)
        db.commit()
        db.refresh(user)
        return user
    changed = False
    if display_name.strip() and user.display_name != display_name.strip():
        user.display_name = display_name.strip()
        changed = True
    if not user.email_hash:
        user.email_hash = hash_email(normalized)
        changed = True
    if changed:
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
