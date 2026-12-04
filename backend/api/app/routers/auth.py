from fastapi import APIRouter, Body, Depends, HTTPException, Response, status
from fastapi.security import HTTPAuthorizationCredentials
from sqlalchemy.orm import Session

from app.auth_service import (
    get_or_create_dev_user,
    get_or_create_google_user,
    issue_tokens,
    login_with_password,
    logout_user,
    register_with_password,
    rotate_refresh_token,
)
from app.db import get_db
from app.schemas import (
    AuthResponse,
    DevAuthRequest,
    GoogleAuthRequest,
    LoginRequest,
    LogoutRequest,
    RefreshRequest,
    RegisterRequest,
)
from app.security import bearer, optional_user_id
from app.settings import settings

router = APIRouter(prefix="/v1/auth", tags=["auth"])


@router.post("/google", response_model=AuthResponse)
def auth_google(body: GoogleAuthRequest, db: Session = Depends(get_db)) -> AuthResponse:
    """Регистрация / вход через Google. id_token проверяется у Google (GOOGLE_CLIENT_ID)."""
    user = get_or_create_google_user(
        db,
        id_token=body.id_token,
        email=body.email,
        display_name=body.display_name,
    )
    return issue_tokens(db, user)


@router.post("/register", response_model=AuthResponse)
def auth_register(body: RegisterRequest, db: Session = Depends(get_db)) -> AuthResponse:
    """Регистрация email + пароль (стандартная валидация пароля)."""
    user = register_with_password(
        db,
        email=body.email,
        password=body.password,
        display_name=body.display_name,
    )
    return issue_tokens(db, user)


@router.post("/login", response_model=AuthResponse)
def auth_login(body: LoginRequest, db: Session = Depends(get_db)) -> AuthResponse:
    """Вход email + пароль."""
    user = login_with_password(db, email=body.email, password=body.password)
    return issue_tokens(db, user)


@router.post("/dev", response_model=AuthResponse)
def auth_dev(body: DevAuthRequest, db: Session = Depends(get_db)) -> AuthResponse:
    """Dev-вход без Google. Включается флагом ALLOW_DEV_AUTH (на проде по умолчанию false)."""
    if not settings.allow_dev_auth:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not found")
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
