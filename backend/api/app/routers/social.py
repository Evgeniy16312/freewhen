from datetime import date
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.db import get_db
from app.fcm import notify_user_devices
from app.models import (
    Comment,
    Event,
    MeetingParticipant,
    Notification,
    Proposal,
    User,
    VisibilityGrant,
)
from app.security import current_user

router = APIRouter(tags=["social"])

GRANT_RANK = {"none": 0, "free_busy": 1, "full": 2}


class CommentOut(BaseModel):
    id: UUID
    target_type: str
    target_key: str
    author_id: UUID
    author_name: str
    body: str
    created_at: object
    is_mine: bool


class CommentsResponse(BaseModel):
    comments: list[CommentOut]


class CreateCommentRequest(BaseModel):
    target_type: str
    target_key: str
    body: str = Field(min_length=1, max_length=2000)
    as_proposal: bool = False
    owner_id: UUID | None = None


class ProposalOut(BaseModel):
    id: UUID
    event_id: UUID
    comment_id: UUID | None
    author_id: UUID
    author_name: str
    body: str
    status: str
    created_at: object


class ProposalsResponse(BaseModel):
    proposals: list[ProposalOut]


class ParticipantOut(BaseModel):
    id: UUID
    event_id: UUID
    display_name: str
    joined_at: object
    is_me: bool


class ParticipantsResponse(BaseModel):
    participants: list[ParticipantOut]


class NotificationOut(BaseModel):
    id: UUID
    type: str
    payload: dict
    is_read: bool
    created_at: object


class NotificationsResponse(BaseModel):
    notifications: list[NotificationOut]


class ReadNotificationsRequest(BaseModel):
    ids: list[UUID] = Field(default_factory=list)


class ReadNotificationsResponse(BaseModel):
    updated: int


def _grant_level(db: Session, *, owner_id: UUID, viewer_id: UUID) -> str:
    if owner_id == viewer_id:
        return "full"
    grant = db.get(VisibilityGrant, (owner_id, viewer_id))
    return grant.level if grant else "none"


def _require_calendar_access(db: Session, *, owner_id: UUID, viewer: User, min_level: str = "free_busy") -> str:
    level = _grant_level(db, owner_id=owner_id, viewer_id=viewer.id)
    if GRANT_RANK.get(level, 0) < GRANT_RANK.get(min_level, 0):
        raise HTTPException(status_code=403, detail="No access")
    return level


def _event_or_404(db: Session, event_id: UUID) -> Event:
    event = db.get(Event, event_id)
    if event is None:
        raise HTTPException(status_code=404, detail="Event not found")
    return event


def _notify(db: Session, *, user_id: UUID, type_: str, payload: dict) -> Notification:
    row = Notification(user_id=user_id, type=type_, payload=payload)
    db.add(row)
    db.flush()
    return row


def _push_after_commit(
    db: Session,
    *,
    user_id: UUID,
    type_: str,
    payload: dict,
    notification_id: UUID | None,
) -> None:
    """Best-effort FCM; never fails the HTTP request."""
    try:
        notify_user_devices(
            db,
            user_id=user_id,
            type_=type_,
            payload=payload,
            notification_id=notification_id,
        )
    except Exception:  # noqa: BLE001
        # Logged inside fcm; keep API response successful.
        pass


def _comment_out(db: Session, comment: Comment, me: User) -> CommentOut:
    author = db.get(User, comment.author_id)
    return CommentOut(
        id=comment.id,
        target_type=comment.target_type,
        target_key=comment.target_key,
        author_id=comment.author_id,
        author_name=(author.display_name if author else "") or (author.email if author else "User"),
        body=comment.body,
        created_at=comment.created_at,
        is_mine=comment.author_id == me.id,
    )


def _proposal_out(db: Session, proposal: Proposal) -> ProposalOut:
    author = db.get(User, proposal.author_id)
    return ProposalOut(
        id=proposal.id,
        event_id=proposal.event_id,
        comment_id=proposal.comment_id,
        author_id=proposal.author_id,
        author_name=(author.display_name if author else "") or (author.email if author else "User"),
        body=proposal.body,
        status=proposal.status,
        created_at=proposal.created_at,
    )


def _participant_out(db: Session, row: MeetingParticipant, me: User) -> ParticipantOut:
    user = db.get(User, row.user_id)
    return ParticipantOut(
        id=row.id,
        event_id=row.event_id,
        display_name=(user.display_name if user else "") or (user.email if user else "User"),
        joined_at=row.joined_at,
        is_me=row.user_id == me.id,
    )


def _resolve_comment_target(
    db: Session,
    *,
    me: User,
    target_type: str,
    target_key: str,
    owner_id: UUID | None,
) -> tuple[str, str, UUID | None, Event | None]:
    kind = target_type.strip().lower()
    if kind not in {"event", "day"}:
        raise HTTPException(status_code=400, detail="Invalid target_type")

    if kind == "event":
        try:
            event_id = UUID(target_key)
        except ValueError as exc:
            raise HTTPException(status_code=400, detail="Invalid event id") from exc
        event = _event_or_404(db, event_id)
        level = _require_calendar_access(db, owner_id=event.owner_id, viewer=me, min_level="full")
        if event.visibility == "private" and event.owner_id != me.id:
            raise HTTPException(status_code=403, detail="Private event")
        if level == "free_busy" and event.owner_id != me.id:
            raise HTTPException(status_code=403, detail="Comments require full grant")
        return "event", str(event.id), event.owner_id, event

    try:
        day = date.fromisoformat(target_key)
    except ValueError as exc:
        raise HTTPException(status_code=400, detail="Invalid day key") from exc
    day_owner = owner_id or me.id
    _require_calendar_access(db, owner_id=day_owner, viewer=me, min_level="full")
    return "day", day.isoformat(), day_owner, None


@router.get("/v1/comments", response_model=CommentsResponse)
def list_comments(
    target_type: str = Query(...),
    target_key: str = Query(...),
    owner_id: UUID | None = Query(default=None),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> CommentsResponse:
    resolved_type, resolved_key, _, _ = _resolve_comment_target(
        db,
        me=user,
        target_type=target_type,
        target_key=target_key,
        owner_id=owner_id,
    )
    query = select(Comment).where(
        Comment.target_type == resolved_type,
        Comment.target_key == resolved_key,
    )
    if resolved_type == "day":
        day_owner = owner_id or user.id
        query = query.where(Comment.owner_id == day_owner)
    rows = db.scalars(query.order_by(Comment.created_at.asc())).all()
    return CommentsResponse(comments=[_comment_out(db, row, user) for row in rows])


@router.post("/v1/comments", response_model=CommentOut, status_code=status.HTTP_201_CREATED)
def create_comment(
    body: CreateCommentRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> CommentOut:
    text = body.body.strip()
    if not text:
        raise HTTPException(status_code=400, detail="Empty body")

    resolved_type, resolved_key, target_owner_id, event = _resolve_comment_target(
        db,
        me=user,
        target_type=body.target_type,
        target_key=body.target_key,
        owner_id=body.owner_id,
    )

    comment = Comment(
        target_type=resolved_type,
        target_key=resolved_key,
        owner_id=target_owner_id if resolved_type == "day" else None,
        author_id=user.id,
        body=text,
    )
    db.add(comment)
    db.flush()

    push_jobs: list[Notification] = []

    if resolved_type == "event" and event is not None:
        if event.occupancy == "free" and event.owner_id != user.id:
            proposal = Proposal(
                event_id=event.id,
                comment_id=comment.id,
                author_id=user.id,
                body=text,
                status="proposed",
            )
            db.add(proposal)
            db.flush()
            push_jobs.append(
                _notify(
                    db,
                    user_id=event.owner_id,
                    type_="proposal_created",
                    payload={
                        "proposal_id": str(proposal.id),
                        "event_id": str(event.id),
                        "comment_id": str(comment.id),
                        "target_type": "event",
                        "target_key": str(event.id),
                        "author_name": user.display_name or user.email,
                        "body": text,
                    },
                ),
            )
        elif event.owner_id != user.id:
            push_jobs.append(
                _notify(
                    db,
                    user_id=event.owner_id,
                    type_="comment_created",
                    payload={
                        "event_id": str(event.id),
                        "comment_id": str(comment.id),
                        "target_type": "event",
                        "target_key": str(event.id),
                        "author_name": user.display_name or user.email,
                        "body": text,
                    },
                ),
            )
    elif resolved_type == "day" and target_owner_id is not None and target_owner_id != user.id:
        push_jobs.append(
            _notify(
                db,
                user_id=target_owner_id,
                type_="comment_created",
                payload={
                    "target_type": "day",
                    "target_key": resolved_key,
                    "comment_id": str(comment.id),
                    "author_name": user.display_name or user.email,
                    "body": text,
                },
            ),
        )

    queued = [
        (job.user_id, job.type, dict(job.payload or {}), job.id)
        for job in push_jobs
    ]
    db.commit()
    db.refresh(comment)
    for user_id, type_, payload, notification_id in queued:
        _push_after_commit(
            db,
            user_id=user_id,
            type_=type_,
            payload=payload,
            notification_id=notification_id,
        )
    return _comment_out(db, comment, user)


@router.get("/v1/events/{event_id}/proposals", response_model=ProposalsResponse)
def list_event_proposals(
    event_id: UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ProposalsResponse:
    event = _event_or_404(db, event_id)
    _require_calendar_access(db, owner_id=event.owner_id, viewer=user, min_level="full")
    rows = db.scalars(
        select(Proposal)
        .where(Proposal.event_id == event.id)
        .order_by(Proposal.created_at.desc()),
    ).all()
    return ProposalsResponse(proposals=[_proposal_out(db, row) for row in rows])


@router.get("/v1/me/proposals", response_model=ProposalsResponse)
def list_my_proposals(
    status_filter: str | None = Query(default="proposed", alias="status"),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ProposalsResponse:
    owned_event_ids = select(Event.id).where(Event.owner_id == user.id)
    query = select(Proposal).where(Proposal.event_id.in_(owned_event_ids))
    if status_filter:
        query = query.where(Proposal.status == status_filter)
    rows = db.scalars(query.order_by(Proposal.created_at.desc())).all()
    return ProposalsResponse(proposals=[_proposal_out(db, row) for row in rows])


@router.post("/v1/proposals/{proposal_id}/confirm", response_model=ProposalOut)
def confirm_proposal(
    proposal_id: UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ProposalOut:
    proposal = db.get(Proposal, proposal_id)
    if proposal is None:
        raise HTTPException(status_code=404, detail="Proposal not found")
    event = _event_or_404(db, proposal.event_id)
    if event.owner_id != user.id:
        raise HTTPException(status_code=403, detail="Only owner can confirm")
    if proposal.status != "proposed":
        raise HTTPException(status_code=400, detail="Proposal is not open")

    proposal.status = "confirmed"
    event.occupancy = "meeting"
    if not event.title.strip():
        event.title = "Встреча"
    if proposal.body and not event.note.strip():
        event.note = proposal.body

    # Owner + author become participants.
    for uid in {user.id, proposal.author_id}:
        existing = db.scalars(
            select(MeetingParticipant).where(
                MeetingParticipant.event_id == event.id,
                MeetingParticipant.user_id == uid,
            ),
        ).first()
        if existing is None:
            db.add(MeetingParticipant(event_id=event.id, user_id=uid))

    job = _notify(
        db,
        user_id=proposal.author_id,
        type_="proposal_confirmed",
        payload={
            "proposal_id": str(proposal.id),
            "event_id": str(event.id),
            "target_type": "event",
            "target_key": str(event.id),
            "body": proposal.body,
        },
    )
    queued = (job.user_id, job.type, dict(job.payload or {}), job.id)
    db.commit()
    db.refresh(proposal)
    _push_after_commit(
        db,
        user_id=queued[0],
        type_=queued[1],
        payload=queued[2],
        notification_id=queued[3],
    )
    return _proposal_out(db, proposal)


@router.post("/v1/proposals/{proposal_id}/decline", response_model=ProposalOut)
def decline_proposal(
    proposal_id: UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ProposalOut:
    proposal = db.get(Proposal, proposal_id)
    if proposal is None:
        raise HTTPException(status_code=404, detail="Proposal not found")
    event = _event_or_404(db, proposal.event_id)
    if event.owner_id != user.id:
        raise HTTPException(status_code=403, detail="Only owner can decline")
    if proposal.status != "proposed":
        raise HTTPException(status_code=400, detail="Proposal is not open")

    proposal.status = "declined"
    job = _notify(
        db,
        user_id=proposal.author_id,
        type_="proposal_declined",
        payload={
            "proposal_id": str(proposal.id),
            "event_id": str(event.id),
            "target_type": "event",
            "target_key": str(event.id),
            "body": proposal.body,
        },
    )
    queued = (job.user_id, job.type, dict(job.payload or {}), job.id)
    db.commit()
    db.refresh(proposal)
    _push_after_commit(
        db,
        user_id=queued[0],
        type_=queued[1],
        payload=queued[2],
        notification_id=queued[3],
    )
    return _proposal_out(db, proposal)


@router.post(
    "/v1/events/{event_id}/join",
    response_model=ParticipantOut,
    status_code=status.HTTP_201_CREATED,
)
def join_meeting(
    event_id: UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ParticipantOut:
    event = _event_or_404(db, event_id)
    if event.occupancy != "meeting":
        raise HTTPException(status_code=400, detail="Join only for meetings")
    _require_calendar_access(db, owner_id=event.owner_id, viewer=user, min_level="full")

    existing = db.scalars(
        select(MeetingParticipant).where(
            MeetingParticipant.event_id == event.id,
            MeetingParticipant.user_id == user.id,
        ),
    ).first()
    if existing is not None:
        return _participant_out(db, existing, user)

    row = MeetingParticipant(event_id=event.id, user_id=user.id)
    db.add(row)
    queued: tuple | None = None
    if event.owner_id != user.id:
        job = _notify(
            db,
            user_id=event.owner_id,
            type_="meeting_joined",
            payload={
                "event_id": str(event.id),
                "target_type": "event",
                "target_key": str(event.id),
                "user_id": str(user.id),
                "display_name": user.display_name or user.email,
            },
        )
        queued = (job.user_id, job.type, dict(job.payload or {}), job.id)
    db.commit()
    db.refresh(row)
    if queued is not None:
        _push_after_commit(
            db,
            user_id=queued[0],
            type_=queued[1],
            payload=queued[2],
            notification_id=queued[3],
        )
    return _participant_out(db, row, user)


@router.get("/v1/events/{event_id}/participants", response_model=ParticipantsResponse)
def list_participants(
    event_id: UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ParticipantsResponse:
    event = _event_or_404(db, event_id)
    _require_calendar_access(db, owner_id=event.owner_id, viewer=user, min_level="full")
    rows = db.scalars(
        select(MeetingParticipant)
        .where(MeetingParticipant.event_id == event.id)
        .order_by(MeetingParticipant.joined_at.asc()),
    ).all()
    return ParticipantsResponse(participants=[_participant_out(db, row, user) for row in rows])


@router.get("/v1/notifications", response_model=NotificationsResponse)
def list_notifications(
    unread_only: bool = Query(default=False),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> NotificationsResponse:
    query = select(Notification).where(Notification.user_id == user.id)
    if unread_only:
        query = query.where(Notification.is_read.is_(False))
    rows = db.scalars(query.order_by(Notification.created_at.desc()).limit(100)).all()
    return NotificationsResponse(
        notifications=[
            NotificationOut(
                id=row.id,
                type=row.type,
                payload=row.payload or {},
                is_read=row.is_read,
                created_at=row.created_at,
            )
            for row in rows
        ],
    )


@router.post("/v1/notifications/read", response_model=ReadNotificationsResponse)
def read_notifications(
    body: ReadNotificationsRequest,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ReadNotificationsResponse:
    query = select(Notification).where(
        Notification.user_id == user.id,
        Notification.is_read.is_(False),
    )
    if body.ids:
        query = query.where(Notification.id.in_(body.ids))
    rows = list(db.scalars(query).all())
    for row in rows:
        row.is_read = True
    db.commit()
    return ReadNotificationsResponse(updated=len(rows))
