from datetime import date, datetime, time, timedelta, timezone
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from pydantic import BaseModel, Field
from sqlalchemy import and_, delete, select
from sqlalchemy.orm import Session

from app.db import get_db
from app.models import DayNote, Event, User, VisibilityGrant
from app.security import current_user

router = APIRouter(tags=["events"])

ALLOWED_OCCUPANCY = {"free", "busy", "meeting"}
ALLOWED_VISIBILITY = {"friends", "free_busy", "private"}
GRANT_RANK = {"none": 0, "free_busy": 1, "full": 2}
VIS_RANK = {"private": 0, "free_busy": 1, "friends": 2}


class EventOut(BaseModel):
    id: UUID
    owner_id: UUID
    start_at: datetime
    end_at: datetime
    occupancy: str
    visibility: str
    title: str = ""
    note: str = ""
    created_at: datetime | None = None
    updated_at: datetime | None = None


class EventsResponse(BaseModel):
    events: list[EventOut]


class CreateEventRequest(BaseModel):
    start_at: datetime
    end_at: datetime
    occupancy: str = Field(default="free")
    visibility: str = Field(default="friends")
    title: str = ""
    note: str = ""


class PatchEventRequest(BaseModel):
    start_at: datetime | None = None
    end_at: datetime | None = None
    occupancy: str | None = None
    visibility: str | None = None
    title: str | None = None
    note: str | None = None


class BusyBlockIn(BaseModel):
    start_at: datetime
    end_at: datetime
    external_key: str = Field(min_length=1, max_length=512)


class SyncBusyRequest(BaseModel):
    """Replace imported busy blocks for [from, to) from a given source."""

    from_: datetime = Field(alias="from")
    to: datetime
    source: str = Field(default="device_calendar", min_length=1, max_length=64)
    blocks: list[BusyBlockIn] = Field(default_factory=list, max_length=500)

    model_config = {"populate_by_name": True}


class SyncBusyResponse(BaseModel):
    deleted: int
    created: int
    source: str


ALLOWED_BUSY_SOURCES = {"device_calendar", "google_calendar"}


class DayNoteOut(BaseModel):
    date: date
    note: str


class DaysResponse(BaseModel):
    days: list[DayNoteOut]


class SetDayNoteRequest(BaseModel):
    note: str = ""


def _aware(dt: datetime) -> datetime:
    if dt.tzinfo is None:
        return dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc)


def _parse_bound(raw: str, *, end: bool) -> datetime:
    value = raw.strip()
    if len(value) == 10 and value[4] == "-" and value[7] == "-":
        day = date.fromisoformat(value)
        if end:
            return datetime.combine(day, time(23, 59, 59), tzinfo=timezone.utc)
        return datetime.combine(day, time(0, 0, 0), tzinfo=timezone.utc)
    return _aware(datetime.fromisoformat(value.replace("Z", "+00:00")))


def _validate_enums(occupancy: str, visibility: str) -> None:
    if occupancy not in ALLOWED_OCCUPANCY:
        raise HTTPException(status_code=400, detail="Invalid occupancy")
    if visibility not in ALLOWED_VISIBILITY:
        raise HTTPException(status_code=400, detail="Invalid visibility")


def _to_out(event: Event, *, strip_details: bool = False) -> EventOut:
    return EventOut(
        id=event.id,
        owner_id=event.owner_id,
        start_at=event.start_at,
        end_at=event.end_at,
        occupancy=event.occupancy if not (strip_details and event.occupancy == "meeting") else "busy",
        visibility="free_busy" if strip_details else event.visibility,
        title="" if strip_details else event.title,
        note="" if strip_details else event.note,
        created_at=event.created_at,
        updated_at=event.updated_at,
    )


def _effective_visibility(slot_vis: str, grant: str) -> str:
    # More restrictive wins.
    grant_ceiling = {
        "full": "friends",
        "free_busy": "free_busy",
        "none": "private",
    }.get(grant, "private")
    if VIS_RANK[slot_vis] <= VIS_RANK[grant_ceiling]:
        return slot_vis
    return grant_ceiling


def _list_events(
    db: Session,
    *,
    owner_id: UUID,
    start: datetime,
    end: datetime,
) -> list[Event]:
    return list(
        db.scalars(
            select(Event)
            .where(
                Event.owner_id == owner_id,
                Event.start_at < end,
                Event.end_at > start,
            )
            .order_by(Event.start_at.asc()),
        ).all(),
    )


@router.get("/v1/me/events", response_model=EventsResponse)
def list_my_events(
    from_: str = Query(alias="from"),
    to: str = Query(alias="to"),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> EventsResponse:
    start = _parse_bound(from_, end=False)
    end = _parse_bound(to, end=True)
    if end <= start:
        raise HTTPException(status_code=400, detail="`to` must be after `from`")
    events = _list_events(db, owner_id=user.id, start=start, end=end)
    return EventsResponse(events=[_to_out(item) for item in events])


@router.post("/v1/me/events", response_model=EventOut, status_code=status.HTTP_201_CREATED)
def create_my_event(
    body: CreateEventRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> EventOut:
    start = _aware(body.start_at)
    end = _aware(body.end_at)
    if end <= start:
        raise HTTPException(status_code=400, detail="end_at must be after start_at")
    _validate_enums(body.occupancy, body.visibility)
    event = Event(
        owner_id=user.id,
        start_at=start,
        end_at=end,
        occupancy=body.occupancy,
        visibility=body.visibility,
        title=body.title.strip(),
        note=body.note.strip(),
        source="",
        external_key=None,
    )
    db.add(event)
    db.commit()
    db.refresh(event)
    return _to_out(event)


@router.post("/v1/me/events/sync-busy", response_model=SyncBusyResponse)
def sync_my_busy(
    body: SyncBusyRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> SyncBusyResponse:
    """Upsert imported busy for a window. Preserves title/note edited by the user."""
    source = body.source.strip()
    if source not in ALLOWED_BUSY_SOURCES:
        raise HTTPException(status_code=400, detail="Unsupported source")
    range_start = _aware(body.from_)
    range_end = _aware(body.to)
    if range_end <= range_start:
        raise HTTPException(status_code=400, detail="`to` must be after `from`")
    # Calendar-day span (DST-safe). Current month + next month ≈ 62 days.
    if (range_end.date() - range_start.date()).days > 62:
        raise HTTPException(status_code=400, detail="Range too long (max 62 days)")

    cleaned: list[tuple[datetime, datetime, str]] = []
    seen_keys: set[str] = set()
    for block in body.blocks:
        start = _aware(block.start_at)
        end = _aware(block.end_at)
        if end <= start:
            continue
        # Clip to requested window.
        start = max(start, range_start)
        end = min(end, range_end)
        if end <= start:
            continue
        key = block.external_key.strip()
        if not key or key in seen_keys:
            continue
        seen_keys.add(key)
        cleaned.append((start, end, key))

    # All imported rows that start before `to` (same wipe scope as before).
    existing = list(
        db.scalars(
            select(Event).where(
                and_(
                    Event.owner_id == user.id,
                    Event.source == source,
                    Event.start_at < range_end,
                ),
            ),
        ).all(),
    )
    by_key: dict[str, Event] = {}
    for row in existing:
        key = (row.external_key or "").strip()
        if key:
            by_key[key] = row

    created = 0
    incoming: set[str] = set()
    for start, end, key in cleaned:
        incoming.add(key)
        prev = by_key.get(key)
        if prev is None:
            db.add(
                Event(
                    owner_id=user.id,
                    start_at=start,
                    end_at=end,
                    occupancy="busy",
                    visibility="free_busy",
                    title="",
                    note="",
                    source=source,
                    external_key=key,
                ),
            )
            created += 1
        else:
            # Device owns times + busy presence; keep user title/note (and visibility if set).
            prev.start_at = start
            prev.end_at = end
            prev.occupancy = "busy"
            if not (prev.visibility or "").strip():
                prev.visibility = "free_busy"
            # title / note / visibility intentionally preserved

    deleted = 0
    for key, row in by_key.items():
        if key not in incoming:
            db.delete(row)
            deleted += 1

    db.commit()
    return SyncBusyResponse(deleted=int(deleted), created=int(created), source=source)


@router.patch("/v1/me/events/{event_id}", response_model=EventOut)
def patch_my_event(
    event_id: UUID,
    body: PatchEventRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> EventOut:
    event = db.get(Event, event_id)
    if event is None or event.owner_id != user.id:
        raise HTTPException(status_code=404, detail="Event not found")
    if body.start_at is not None:
        event.start_at = _aware(body.start_at)
    if body.end_at is not None:
        event.end_at = _aware(body.end_at)
    if event.end_at <= event.start_at:
        raise HTTPException(status_code=400, detail="end_at must be after start_at")
    if body.occupancy is not None or body.visibility is not None:
        occupancy = body.occupancy or event.occupancy
        visibility = body.visibility or event.visibility
        _validate_enums(occupancy, visibility)
        # Meeting occupancy is owned by proposals — don't allow downgrade via PATCH.
        if event.occupancy == "meeting" and occupancy != "meeting":
            raise HTTPException(status_code=400, detail="Meeting occupancy is read-only")
        if occupancy == "meeting" and event.occupancy != "meeting":
            raise HTTPException(status_code=400, detail="Create meetings via proposals")
        event.occupancy = occupancy
        event.visibility = visibility
    if body.title is not None:
        event.title = body.title.strip()
    if body.note is not None:
        event.note = body.note.strip()
    db.commit()
    db.refresh(event)
    return _to_out(event)


@router.delete("/v1/me/events/{event_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_my_event(
    event_id: UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> Response:
    event = db.get(Event, event_id)
    if event is None or event.owner_id != user.id:
        raise HTTPException(status_code=404, detail="Event not found")
    db.delete(event)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/v1/users/{user_id}/events", response_model=EventsResponse)
def list_user_events(
    user_id: UUID,
    from_: str = Query(alias="from"),
    to: str = Query(alias="to"),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> EventsResponse:
    start = _parse_bound(from_, end=False)
    end = _parse_bound(to, end=True)
    if end <= start:
        raise HTTPException(status_code=400, detail="`to` must be after `from`")

    if user_id == user.id:
        events = _list_events(db, owner_id=user.id, start=start, end=end)
        return EventsResponse(events=[_to_out(item) for item in events])

    grant = db.get(VisibilityGrant, (user_id, user.id))
    level = grant.level if grant else "none"
    if level == "none" or GRANT_RANK.get(level, 0) <= 0:
        raise HTTPException(status_code=403, detail="No access to this calendar")

    events = _list_events(db, owner_id=user_id, start=start, end=end)
    result: list[EventOut] = []
    for item in events:
        effective = _effective_visibility(item.visibility, level)
        if effective == "private":
            # Show as busy hole without details.
            result.append(
                EventOut(
                    id=item.id,
                    owner_id=item.owner_id,
                    start_at=item.start_at,
                    end_at=item.end_at,
                    occupancy="busy",
                    visibility="private",
                    title="",
                    note="",
                    created_at=item.created_at,
                    updated_at=item.updated_at,
                ),
            )
        elif effective == "free_busy":
            result.append(_to_out(item, strip_details=True))
        else:
            result.append(_to_out(item))
    return EventsResponse(events=result)


@router.get("/v1/me/days", response_model=DaysResponse)
def list_my_days(
    from_: str = Query(alias="from"),
    to: str = Query(alias="to"),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> DaysResponse:
    start = _parse_bound(from_, end=False).date()
    end = _parse_bound(to, end=True).date()
    rows = db.scalars(
        select(DayNote).where(
            DayNote.owner_id == user.id,
            DayNote.day >= start,
            DayNote.day <= end,
            DayNote.note != "",
        ),
    ).all()
    return DaysResponse(days=[DayNoteOut(date=row.day, note=row.note) for row in rows])


@router.put("/v1/me/days/{day}/note", response_model=DayNoteOut)
def put_my_day_note(
    day: date,
    body: SetDayNoteRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> DayNoteOut:
    note = body.note.strip()
    row = db.get(DayNote, (user.id, day))
    if note == "":
        if row is not None:
            db.delete(row)
            db.commit()
        return DayNoteOut(date=day, note="")
    if row is None:
        row = DayNote(owner_id=user.id, day=day, note=note)
        db.add(row)
    else:
        row.note = note
    db.commit()
    return DayNoteOut(date=day, note=note)


@router.get("/v1/users/{user_id}/days", response_model=DaysResponse)
def list_user_days(
    user_id: UUID,
    from_: str = Query(alias="from"),
    to: str = Query(alias="to"),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> DaysResponse:
    if user_id == user.id:
        return list_my_days(from_=from_, to=to, user=user, db=db)

    grant = db.get(VisibilityGrant, (user_id, user.id))
    level = grant.level if grant else "none"
    if level != "full":
        return DaysResponse(days=[])

    start = _parse_bound(from_, end=False).date()
    end = _parse_bound(to, end=True).date()
    rows = db.scalars(
        select(DayNote).where(
            DayNote.owner_id == user_id,
            DayNote.day >= start,
            DayNote.day <= end,
            DayNote.note != "",
        ),
    ).all()
    return DaysResponse(days=[DayNoteOut(date=row.day, note=row.note) for row in rows])
