from fastapi import APIRouter, Body, Depends, Response, status
from fastapi.security import HTTPAuthorizationCredentials
from sqlalchemy.orm import Session

from app.auth_service import (
    get_or_create_dev_user,
    get_or_create_google_user,
    issue_tokens,
    logout_user,
    rotate_refresh_token,
)
from app.db import get_db
from app.schemas import (
    AuthResponse,
    DevAuthRequest,
    GoogleAuthRequest,
    LogoutRequest,
    RefreshRequest,
)
from app.security import bearer, optional_user_id

router = APIRouter(prefix="/v1/auth", tags=["auth"])


@router.post("/google", response_model=AuthResponse)
def auth_google(body: GoogleAuthRequest, db: Session = Depends(get_db)) -> AuthResponse:
    """
    Регистрация / вход через Google.
    Пока stub: id_token не верифицируется у Google (добавим GOOGLE_CLIENT_ID позже).
    Если передать email/display_name — создадим/привяжем аккаунт стабильно.
    """
    user = get_or_create_google_user(
        db,
        id_token=body.id_token,
        email=body.email,
        display_name=body.display_name,
    )
    return issue_tokens(db, user)


@router.post("/dev", response_model=AuthResponse)
def auth_dev(body: DevAuthRequest, db: Session = Depends(get_db)) -> AuthResponse:
    """Временный вход для разработки МП до Google verify."""
    user = get_or_create_dev_user(
        db,
        email=body.email,
        display_name=body.display_name,
    )
    return issue_tokens(db, user)


@router.post("/refresh", response_model=AuthResponse)
def auth_refresh(body: RefreshRequest, db: Session = Depends(get_db)) -> AuthResponse:
    return rotate_refresh_token(db, body.refresh_token)


@router.post("/logout", status_code=status.HTTP_204_NO_CONTENT)
def auth_logout(
    body: LogoutRequest | None = Body(default=None),
    db: Session = Depends(get_db),
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer),
) -> Response:
    user_id = optional_user_id(credentials)
    refresh = body.refresh_token if body else None
    if refresh is None and user_id is None:
        return Response(status_code=status.HTTP_204_NO_CONTENT)
    logout_user(db, user_id=user_id, refresh_token=refresh)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
