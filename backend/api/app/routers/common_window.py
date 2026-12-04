"""Common free-window finder + multi-propose (L2 preferred, L1 fallback)."""

from __future__ import annotations

from datetime import datetime, time, timedelta, timezone
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.db import get_db
from app.fcm import notify_user_devices
from app.models import Comment, Event, Notification, Proposal, User, VisibilityGrant
from app.security import current_user

router = APIRouter(tags=["common-window"])

GRANT_RANK = {"none": 0, "free_busy": 1, "full": 2}
MIN_DURATION_DEFAULT = 45
TOP_N = 3


class CommonWindowRequest(BaseModel):
    friend_ids: list[UUID] = Field(min_length=1, max_length=20)
    days: int = Field(default=7, ge=1, le=14)
    min_duration_minutes: int = Field(default=MIN_DURATION_DEFAULT, ge=15, le=24 * 60)


class SourceEventOut(BaseModel):
    user_id: UUID
    event_id: UUID
    occupancy: str = "free"


class CommonWindowOut(BaseModel):
    start_at: datetime
    end_at: datetime
    duration_minutes: int
    participant_ids: list[UUID]
    grants: dict[str, str]
    partial: bool
    source_events: list[SourceEventOut]


class CommonWindowResponse(BaseModel):
    windows: list[CommonWindowOut]


class ProposeCommonWindowRequest(BaseModel):
    friend_ids: list[UUID] = Field(min_length=1, max_length=20)
    start_at: datetime
    end_at: datetime
    body: str = Field(default="", max_length=2000)


class ProposeTargetOut(BaseModel):
    friend_id: UUID
    mode: str  # on_their_free | on_my_free
    event_id: UUID
    proposal_id: UUID | None = None
    comment_id: UUID | None = None
    notification_id: UUID | None = None


class ProposeCommonWindowResponse(BaseModel):
    host_event_id: UUID | None = None
    targets: list[ProposeTargetOut]


def _aware(dt: datetime) -> datetime:
    if dt.tzinfo is None:
        return dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc)


def _grant(db: Session, *, owner_id: UUID, viewer_id: UUID) -> str:
    if owner_id == viewer_id:
        return "full"
    row = db.get(VisibilityGrant, (owner_id, viewer_id))
    return row.level if row else "none"


def _require_friend_access(db: Session, *, me: User, friend_id: UUID) -> str:
    if friend_id == me.id:
        raise HTTPException(status_code=400, detail="Cannot include yourself")
    level = _grant(db, owner_id=friend_id, viewer_id=me.id)
    if GRANT_RANK.get(level, 0) < GRANT_RANK["free_busy"]:
        raise HTTPException(status_code=403, detail=f"No calendar access to {friend_id}")
    return level


def _free_events(
    db: Session,
    *,
    owner_id: UUID,
    start: datetime,
    end: datetime,
) -> list[Event]:
    rows = db.scalars(
        select(Event).where(
            Event.owner_id == owner_id,
            Event.occupancy == "free",
            Event.start_at < end,
            Event.end_at > start,
        ),
    ).all()
    # Skip private slots for non-owner viewers — caller must only request accessible owners,
    # but private free should not participate in shared windows when viewer != owner.
    return list(rows)


def _blocking_events(
    db: Session,
    *,
    owner_id: UUID,
    start: datetime,
    end: datetime,
) -> list[Event]:
    """Busy + meeting (incl. device/Google import) that blocks common free windows."""
    rows = db.scalars(
        select(Event).where(
            Event.owner_id == owner_id,
            Event.occupancy.in_(("busy", "meeting")),
            Event.start_at < end,
            Event.end_at > start,
        ),
    ).all()
    return list(rows)


def _intervals_from_events(events: list[Event]) -> list[tuple[datetime, datetime, Event]]:
    out: list[tuple[datetime, datetime, Event]] = []
    for ev in events:
        a, b = _aware(ev.start_at), _aware(ev.end_at)
        if b > a:
            out.append((a, b, ev))
    out.sort(key=lambda x: x[0])
    return out


def _subtract_blocking(
    free: list[tuple[datetime, datetime, Event]],
    blocking: list[tuple[datetime, datetime, Event]],
) -> list[tuple[datetime, datetime, Event]]:
    """Punch busy/meeting holes out of free intervals (busy-sync must win)."""
    if not free:
        return []
    if not blocking:
        return free
    result = list(free)
    for b0, b1, _ in blocking:
        nxt: list[tuple[datetime, datetime, Event]] = []
        for a0, a1, ev in result:
            if b1 <= a0 or b0 >= a1:
                nxt.append((a0, a1, ev))
                continue
            if a0 < b0:
                nxt.append((a0, b0, ev))
            if b1 < a1:
                nxt.append((b1, a1, ev))
        result = nxt
        if not result:
            return []
    return result


def _effective_free_intervals(
    db: Session,
    *,
    owner_id: UUID,
    start: datetime,
    end: datetime,
    free_events: list[Event],
) -> list[tuple[datetime, datetime, Event]]:
    free = _intervals_from_events(free_events)
    blocking = _intervals_from_events(
        _blocking_events(db, owner_id=owner_id, start=start, end=end),
    )
    return _subtract_blocking(free, blocking)


def _window_blocked(
    db: Session,
    *,
    owner_id: UUID,
    start: datetime,
    end: datetime,
) -> bool:
    return bool(_blocking_events(db, owner_id=owner_id, start=start, end=end))


def _intersect_many(
    sets: list[list[tuple[datetime, datetime, Event]]],
) -> list[tuple[datetime, datetime, list[Event]]]:
    if not sets:
        return []
    acc: list[tuple[datetime, datetime, list[Event]]] = [
        (s, e, [ev]) for s, e, ev in sets[0]
    ]
    for nxt in sets[1:]:
        merged: list[tuple[datetime, datetime, list[Event]]] = []
        i = j = 0
        left = list(acc)
        right = [(s, e, [ev]) for s, e, ev in nxt]
        while i < len(left) and j < len(right):
            a0, a1, aevs = left[i]
            b0, b1, bevs = right[j]
            start = max(a0, b0)
            end = min(a1, b1)
            if start < end:
                merged.append((start, end, aevs + bevs))
            if a1 <= b1:
                i += 1
            else:
                j += 1
        acc = merged
        if not acc:
            return []
    return acc


def _rank_windows(
    windows: list[tuple[datetime, datetime, list[Event]]],
    *,
    min_minutes: int,
) -> list[tuple[datetime, datetime, list[Event]]]:
    scored: list[tuple[int, datetime, datetime, list[Event]]] = []
    for start, end, evs in windows:
        minutes = int((end - start).total_seconds() // 60)
        if minutes < min_minutes:
            continue
        scored.append((minutes, start, end, evs))
    # Prefer longer, then earlier.
    scored.sort(key=lambda x: (-x[0], x[1]))
    return [(s, e, evs) for _, s, e, evs in scored[:TOP_N]]


def _fully_covers(ev: Event, start: datetime, end: datetime) -> bool:
    a, b = _aware(ev.start_at), _aware(ev.end_at)
    return a <= start and b >= end


def _find_covering_free(events: list[Event], start: datetime, end: datetime) -> Event | None:
    """Return free event that fully covers [start,end], else None."""
    start, end = _aware(start), _aware(end)
    for ev in events:
        if _fully_covers(ev, start, end):
            return ev
    return None


def _ensure_host_free(
    db: Session,
    *,
    me: User,
    start: datetime,
    end: datetime,
) -> Event:
    start, end = _aware(start), _aware(end)
    if _window_blocked(db, owner_id=me.id, start=start, end=end):
        raise HTTPException(
            status_code=400,
            detail="Host has busy time in this window",
        )
    existing = _find_covering_free(
        _free_events(db, owner_id=me.id, start=start, end=end),
        start,
        end,
    )
    if existing is not None and _aware(existing.start_at) <= start and _aware(existing.end_at) >= end:
        return existing
    event = Event(
        owner_id=me.id,
        start_at=start,
        end_at=end,
        occupancy="free",
        visibility="friends",
        title="",
        note="",
    )
    db.add(event)
    db.flush()
    return event


def _notify_and_push(
    db: Session,
    *,
    user_id: UUID,
    type_: str,
    payload: dict,
) -> Notification:
    row = Notification(user_id=user_id, type=type_, payload=payload)
    db.add(row)
    db.flush()
    return row


@router.post("/v1/common-window", response_model=CommonWindowResponse)
def find_common_windows(
    body: CommonWindowRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> CommonWindowResponse:
    friend_ids = list(dict.fromkeys(body.friend_ids))
    grants: dict[UUID, str] = {}
    for fid in friend_ids:
        grants[fid] = _require_friend_access(db, me=user, friend_id=fid)

    now = datetime.now(timezone.utc)
    range_start = datetime.combine(now.date(), time.min, tzinfo=timezone.utc)
    range_end = range_start + timedelta(days=body.days)

    me_events = [
        ev
        for ev in _free_events(db, owner_id=user.id, start=range_start, end=range_end)
        if ev.visibility != "private"
    ]
    sets: list[list[tuple[datetime, datetime, Event]]] = [
        _effective_free_intervals(
            db,
            owner_id=user.id,
            start=range_start,
            end=range_end,
            free_events=me_events,
        ),
    ]
    friend_events: dict[UUID, list[Event]] = {}
    for fid in friend_ids:
        events = _free_events(db, owner_id=fid, start=range_start, end=range_end)
        # Viewer cannot use owner's private free slots.
        events = [ev for ev in events if ev.visibility != "private" or fid == user.id]
        friend_events[fid] = events
        sets.append(
            _effective_free_intervals(
                db,
                owner_id=fid,
                start=range_start,
                end=range_end,
                free_events=events,
            ),
        )

    raw = _intersect_many(sets)
    top = _rank_windows(raw, min_minutes=body.min_duration_minutes)

    windows: list[CommonWindowOut] = []
    for start, end, contrib in top:
        # Map contributing events to users (dedupe by user, prefer covering).
        by_user: dict[UUID, Event] = {}
        for ev in contrib:
            prev = by_user.get(ev.owner_id)
            if prev is None:
                by_user[ev.owner_id] = ev
            else:
                # Prefer longer coverage of [start,end]
                def cover(e: Event) -> int:
                    a, b = _aware(e.start_at), _aware(e.end_at)
                    return int((min(b, end) - max(a, start)).total_seconds())

                if cover(ev) > cover(prev):
                    by_user[ev.owner_id] = ev

        # Ensure we attribute friends even if merge lost an id — re-find
        for fid in friend_ids:
            if fid not in by_user:
                if _window_blocked(db, owner_id=fid, start=start, end=end):
                    continue
                found = _find_covering_free(friend_events.get(fid, []), start, end)
                if found is not None:
                    by_user[fid] = found
        if user.id not in by_user:
            if not _window_blocked(db, owner_id=user.id, start=start, end=end):
                found = _find_covering_free(me_events, start, end)
                if found is not None:
                    by_user[user.id] = found

        partial = any(grants[fid] == "free_busy" for fid in friend_ids)
        grant_map = {str(fid): grants[fid] for fid in friend_ids}
        sources = [
            SourceEventOut(user_id=uid, event_id=ev.id, occupancy="free")
            for uid, ev in by_user.items()
        ]
        windows.append(
            CommonWindowOut(
                start_at=start,
                end_at=end,
                duration_minutes=int((end - start).total_seconds() // 60),
                participant_ids=[user.id, *friend_ids],
                grants=grant_map,
                partial=partial,
                source_events=sources,
            ),
        )

    return CommonWindowResponse(windows=windows)


@router.post(
    "/v1/common-window/propose",
    response_model=ProposeCommonWindowResponse,
    status_code=status.HTTP_201_CREATED,
)
def propose_common_window(
    body: ProposeCommonWindowRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ProposeCommonWindowResponse:
    text = (body.body or "").strip() or "Давайте встретимся в это время?"
    start, end = _aware(body.start_at), _aware(body.end_at)
    if end <= start:
        raise HTTPException(status_code=400, detail="Invalid time range")
    if (end - start) < timedelta(minutes=15):
        raise HTTPException(status_code=400, detail="Window too short")

    friend_ids = list(dict.fromkeys(body.friend_ids))
    for fid in friend_ids:
        _require_friend_access(db, me=user, friend_id=fid)

    range_pad_start = start - timedelta(hours=1)
    range_pad_end = end + timedelta(hours=1)

    host_event: Event | None = None
    targets: list[ProposeTargetOut] = []
    push_jobs: list[Notification] = []

    for fid in friend_ids:
        their_free = _free_events(db, owner_id=fid, start=range_pad_start, end=range_pad_end)
        their_free = [ev for ev in their_free if ev.visibility != "private"]
        # L2 only when their free fully covers and imported/manual busy does not.
        their_event = None
        if not _window_blocked(db, owner_id=fid, start=start, end=end):
            their_event = _find_covering_free(their_free, start, end)

        if their_event is not None:
            # L2 — proposal on their free slot
            comment = Comment(
                target_type="event",
                target_key=str(their_event.id),
                owner_id=None,
                author_id=user.id,
                body=text,
            )
            db.add(comment)
            db.flush()
            proposal = Proposal(
                event_id=their_event.id,
                comment_id=comment.id,
                author_id=user.id,
                body=text,
                status="proposed",
            )
            db.add(proposal)
            db.flush()
            notif = _notify_and_push(
                db,
                user_id=fid,
                type_="proposal_created",
                payload={
                    "proposal_id": str(proposal.id),
                    "event_id": str(their_event.id),
                    "comment_id": str(comment.id),
                    "target_type": "event",
                    "target_key": str(their_event.id),
                    "author_name": user.display_name or user.email,
                    "body": text,
                    "start_at": start.isoformat().replace("+00:00", "Z"),
                    "end_at": end.isoformat().replace("+00:00", "Z"),
                },
            )
            push_jobs.append(notif)
            targets.append(
                ProposeTargetOut(
                    friend_id=fid,
                    mode="on_their_free",
                    event_id=their_event.id,
                    proposal_id=proposal.id,
                    comment_id=comment.id,
                    notification_id=notif.id,
                ),
            )
        else:
            # L1 — invite to my free window
            if host_event is None:
                host_event = _ensure_host_free(db, me=user, start=start, end=end)
            notif = _notify_and_push(
                db,
                user_id=fid,
                type_="common_window_invite",
                payload={
                    "event_id": str(host_event.id),
                    "target_type": "event",
                    "target_key": str(host_event.id),
                    "author_name": user.display_name or user.email,
                    "body": text,
                    "start_at": start.isoformat().replace("+00:00", "Z"),
                    "end_at": end.isoformat().replace("+00:00", "Z"),
                },
            )
            push_jobs.append(notif)
            targets.append(
                ProposeTargetOut(
                    friend_id=fid,
                    mode="on_my_free",
                    event_id=host_event.id,
                    notification_id=notif.id,
                ),
            )

    queued = [
        (j.user_id, j.type, dict(j.payload or {}), j.id) for j in push_jobs
    ]
    db.commit()
    for user_id, type_, payload, nid in queued:
        try:
            notify_user_devices(
                db,
                user_id=user_id,
                type_=type_,
                payload=payload,
                notification_id=nid,
            )
        except Exception:  # noqa: BLE001
            pass

    return ProposeCommonWindowResponse(
        host_event_id=host_event.id if host_event is not None else None,
        targets=targets,
    )
