from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.auth_service import delete_account, to_user_out
from app.contact_hash import to_e164
from app.db import get_db
from app.models import DeviceToken, User
from app.schemas import DeviceTokenResponse, PatchMeRequest, UpsertDeviceTokenRequest, UserOut
from app.security import current_user

router = APIRouter(prefix="/v1", tags=["me"])


@router.get("/me", response_model=UserOut)
def get_me(user: User = Depends(current_user)) -> UserOut:
    return to_user_out(user)


@router.put("/me/device-token", response_model=DeviceTokenResponse)
def upsert_device_token(
    body: UpsertDeviceTokenRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> DeviceTokenResponse:
    token = body.token.strip()
    if not token:
        raise HTTPException(status_code=400, detail="Empty token")
    platform = (body.platform or "android").strip().lower() or "android"

    existing = db.scalar(select(DeviceToken).where(DeviceToken.token == token))
    now = datetime.now(timezone.utc)
    if existing is not None:
        existing.user_id = user.id
        existing.platform = platform
        existing.updated_at = now
    else:
        db.add(
            DeviceToken(
                user_id=user.id,
                token=token,
                platform=platform,
                updated_at=now,
            ),
        )
    db.commit()
    return DeviceTokenResponse(ok=True)


@router.delete("/me/device-token", response_model=DeviceTokenResponse)
def delete_device_token(
    token: str = Query(min_length=20, max_length=4096),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> DeviceTokenResponse:
    value = token.strip()
    row = db.scalar(
        select(DeviceToken).where(
            DeviceToken.token == value,
            DeviceToken.user_id == user.id,
        ),
    )
    if row is not None:
        db.delete(row)
        db.commit()
    return DeviceTokenResponse(ok=True)


@router.patch("/me", response_model=UserOut)
def patch_me(
    body: PatchMeRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> UserOut:
    if body.display_name is not None:
        user.display_name = body.display_name.strip()
    if body.avatar_url is not None:
        user.avatar_url = body.avatar_url.strip()
    if body.phone_hash is not None:
        phone_hash = body.phone_hash.strip().lower()
        if phone_hash:
            existing = db.scalar(
                select(User).where(User.phone_hash == phone_hash, User.id != user.id),
            )
            if existing is not None:
                raise HTTPException(
                    status_code=409,
                    detail="Этот телефон уже привязан к другому аккаунту",
                )
            user.phone_hash = phone_hash
            e164 = to_e164(body.phone_e164) if body.phone_e164 else None
            user.phone_e164 = e164
        else:
            user.phone_hash = None
            user.phone_e164 = None
    elif body.phone_e164 is not None:
        user.phone_e164 = to_e164(body.phone_e164)
    db.commit()
    db.refresh(user)
    return to_user_out(user)


@router.delete("/me", status_code=status.HTTP_204_NO_CONTENT)
def delete_me(
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> Response:
    delete_account(db, user)
    return Response(status_code=status.HTTP_204_NO_CONTENT)
