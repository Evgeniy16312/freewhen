from datetime import date, datetime, time, timezone
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy import delete, or_, select
from sqlalchemy.orm import Session

from app.db import get_db
from app.models import ContactHash, Event, User, VisibilityGrant
from app.security import current_user

router = APIRouter(tags=["friends"])

ALLOWED_GRANT = {"full", "free_busy", "none"}


class ContactsSyncRequest(BaseModel):
    hashes: list[str] = Field(default_factory=list)


class ContactMatchOut(BaseModel):
    user_id: UUID
    display_name: str
    avatar_url: str = ""
    phone_hash: str | None = None
    email_hash: str | None = None
    mutual: bool = False
    grant: str = "none"
    today_hint: str | None = None


class ContactsSyncResponse(BaseModel):
    matches: list[ContactMatchOut]


class FriendsResponse(BaseModel):
    friends: list[ContactMatchOut]


class VisibilityLevelRequest(BaseModel):
    level: str


def _today_bounds() -> tuple[datetime, datetime]:
    day = date.today()
    start = datetime.combine(day, time.min, tzinfo=timezone.utc)
    end = datetime.combine(day, time.max, tzinfo=timezone.utc)
    return start, end


def _today_hint(db: Session, user_id: UUID) -> str:
    start, end = _today_bounds()
    events = db.scalars(
        select(Event).where(
            Event.owner_id == user_id,
            Event.start_at < end,
            Event.end_at > start,
        ),
    ).all()
    if not events:
        return "unknown"
    if any(item.occupancy == "free" for item in events):
        return "free"
    if any(item.occupancy in {"busy", "meeting"} for item in events):
        return "busy"
    return "unknown"


def _grant_level(db: Session, *, owner_id: UUID, viewer_id: UUID, fallback: str) -> str:
    grant = db.get(VisibilityGrant, (owner_id, viewer_id))
    if grant is not None:
        return grant.level
    return fallback


def _ensure_default_grant(db: Session, *, owner: User, viewer_id: UUID) -> None:
    existing = db.get(VisibilityGrant, (owner.id, viewer_id))
    if existing is not None:
        return
    level = owner.default_visibility if owner.default_visibility in ALLOWED_GRANT else "free_busy"
    if level == "none":
        return
    db.add(VisibilityGrant(owner_id=owner.id, viewer_id=viewer_id, level=level))


def _identity_hashes(user: User) -> list[str]:
    out: list[str] = []
    if user.phone_hash:
        out.append(user.phone_hash)
    if user.email_hash:
        out.append(user.email_hash)
    return out


def _book_contains_any(db: Session, *, owner_id: UUID, hashes: list[str]) -> bool:
    for item in hashes:
        if db.get(ContactHash, (owner_id, item)) is not None:
            return True
    return False


def _is_mutual(db: Session, *, me: User, other: User) -> bool:
    my_ids = _identity_hashes(me)
    their_ids = _identity_hashes(other)
    if not my_ids or not their_ids:
        return False
    they_have_me = _book_contains_any(db, owner_id=other.id, hashes=my_ids)
    i_have_them = _book_contains_any(db, owner_id=me.id, hashes=their_ids)
    return they_have_me and i_have_them


def _match_out(db: Session, *, me: User, other: User) -> ContactMatchOut:
    mutual = _is_mutual(db, me=me, other=other)
    if mutual:
        _ensure_default_grant(db, owner=other, viewer_id=me.id)
        _ensure_default_grant(db, owner=me, viewer_id=other.id)
    grant = _grant_level(
        db,
        owner_id=other.id,
        viewer_id=me.id,
        fallback="none" if not mutual else other.default_visibility,
    )
    return ContactMatchOut(
        user_id=other.id,
        display_name=other.display_name or other.email,
        avatar_url=other.avatar_url,
        phone_hash=other.phone_hash,
        email_hash=other.email_hash,
        mutual=mutual,
        grant=grant if grant in ALLOWED_GRANT else "none",
        today_hint=_today_hint(db, other.id),
    )


@router.post("/v1/contacts/sync", response_model=ContactsSyncResponse)
def sync_contacts(
    body: ContactsSyncRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ContactsSyncResponse:
    hashes = sorted({item.strip().lower() for item in body.hashes if item and item.strip()})
    # Replace contact book snapshot for this user (phones + emails).
    db.execute(delete(ContactHash).where(ContactHash.user_id == user.id))
    for contact_hash in hashes:
        db.add(ContactHash(user_id=user.id, phone_hash=contact_hash))
    db.commit()

    if not hashes:
        return ContactsSyncResponse(matches=[])

    matched_users = db.scalars(
        select(User).where(
            or_(User.phone_hash.in_(hashes), User.email_hash.in_(hashes)),
            User.id != user.id,
        ),
    ).all()

    matches = [_match_out(db, me=user, other=other) for other in matched_users]
    db.commit()
    matches.sort(key=lambda item: item.display_name.lower())
    return ContactsSyncResponse(matches=matches)


@router.get("/v1/friends", response_model=FriendsResponse)
def list_friends(
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> FriendsResponse:
    grant_rows = db.scalars(
        select(VisibilityGrant).where(
            VisibilityGrant.viewer_id == user.id,
            VisibilityGrant.level != "none",
        ),
    ).all()
    friend_ids = {row.owner_id for row in grant_rows}

    if _identity_hashes(user):
        candidates = db.scalars(
            select(User).where(
                or_(User.phone_hash.is_not(None), User.email_hash.is_not(None)),
                User.id != user.id,
            ),
        ).all()
        for other in candidates:
            if _is_mutual(db, me=user, other=other):
                friend_ids.add(other.id)

    friends: list[ContactMatchOut] = []
    for friend_id in friend_ids:
        other = db.get(User, friend_id)
        if other is None:
            continue
        mutual = _is_mutual(db, me=user, other=other)
        grant = _grant_level(db, owner_id=other.id, viewer_id=user.id, fallback="none")
        if grant == "none" and not mutual:
            continue
        friends.append(
            ContactMatchOut(
                user_id=other.id,
                display_name=other.display_name or other.email,
                avatar_url=other.avatar_url,
                phone_hash=other.phone_hash,
                email_hash=other.email_hash,
                mutual=mutual,
                grant=grant,
                today_hint=_today_hint(db, other.id),
            ),
        )
    friends.sort(key=lambda item: item.display_name.lower())
    return FriendsResponse(friends=friends)


@router.put("/v1/visibility/default")
def set_default_visibility(
    body: VisibilityLevelRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> dict[str, str]:
    level = body.level.strip().lower()
    if level not in ALLOWED_GRANT:
        raise HTTPException(status_code=400, detail="Invalid level")
    user.default_visibility = level
    db.commit()
    return {"level": level}


@router.put("/v1/visibility/grants/{user_id}")
def set_grant(
    user_id: UUID,
    body: VisibilityLevelRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> dict[str, str]:
    level = body.level.strip().lower()
    if level not in ALLOWED_GRANT:
        raise HTTPException(status_code=400, detail="Invalid level")
    if user_id == user.id:
        raise HTTPException(status_code=400, detail="Cannot grant to yourself")
    target = db.get(User, user_id)
    if target is None:
        raise HTTPException(status_code=404, detail="User not found")

    row = db.get(VisibilityGrant, (user.id, user_id))
    if level == "none":
        if row is not None:
            db.delete(row)
            db.commit()
        return {"level": "none"}
    if row is None:
        db.add(VisibilityGrant(owner_id=user.id, viewer_id=user_id, level=level))
    else:
        row.level = level
    db.commit()
    return {"level": level}
