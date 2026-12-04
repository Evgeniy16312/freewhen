"""Admin panel: registered users overview (token-protected)."""

from __future__ import annotations

import secrets
from datetime import datetime
from typing import Literal
from uuid import UUID

from fastapi import APIRouter, Depends, Form, HTTPException, Query, Request, status
from fastapi.responses import HTMLResponse, RedirectResponse, Response
from pydantic import BaseModel
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.auth_service import delete_account
from app.contact_hash import format_phone_ru, hash_phone_variants, normalize_phone, to_e164
from app.db import get_db
from app.models import ContactHash, Event, User, VisibilityGrant
from app.settings import settings

router = APIRouter(tags=["admin"])

COOKIE_NAME = "fw_admin_token"

SortKey = Literal[
    "created_desc",
    "created_asc",
    "updated_desc",
    "name_asc",
    "email_asc",
    "events_desc",
    "contacts_desc",
]
FilterKey = Literal["all", "with_phone", "without_phone", "google", "password", "guest"]


def _configured_token() -> str:
    token = (settings.admin_token or "").strip()
    if not token:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="ADMIN_TOKEN is not configured",
        )
    return token


def _extract_token(request: Request, query_token: str | None) -> str | None:
    header = request.headers.get("X-Admin-Token")
    if header and header.strip():
        return header.strip()
    if query_token and query_token.strip():
        return query_token.strip()
    cookie = request.cookies.get(COOKIE_NAME)
    if cookie and cookie.strip():
        return cookie.strip()
    auth = request.headers.get("Authorization") or ""
    if auth.lower().startswith("bearer "):
        return auth[7:].strip()
    return None


def require_admin(
    request: Request,
    token: str | None = Query(default=None),
) -> None:
    expected = _configured_token()
    provided = _extract_token(request, token)
    if not provided or not secrets.compare_digest(provided, expected):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Unauthorized")


def _auth_kind(user: User) -> str:
    if user.is_guest:
        return "guest"
    if user.google_sub:
        return "google"
    if user.password_hash:
        return "password"
    return "unknown"


class AdminUserRow(BaseModel):
    id: UUID
    email: str
    display_name: str
    avatar_url: str
    is_guest: bool
    auth_kind: str
    has_phone: bool
    phone_e164: str | None
    phone_display: str | None
    phone_hash: str | None
    phone_hash_prefix: str | None
    google_sub: str | None
    has_password: bool
    default_visibility: str
    created_at: datetime | None
    updated_at: datetime | None
    events_count: int
    contacts_count: int
    grants_out: int
    grants_in: int


class AdminUsersResponse(BaseModel):
    total: int
    matched: int
    with_phone: int
    google_count: int
    password_count: int
    guest_count: int
    q: str = ""
    filter: str = "all"
    sort: str = "created_desc"
    users: list[AdminUserRow]


class AdminUserDetail(AdminUserRow):
    email_hash: str | None
    recent_events: list[dict]
    sample_contact_hashes: list[str]


def _user_stats(db: Session) -> dict[UUID, dict[str, int]]:
    events = dict(
        db.execute(
            select(Event.owner_id, func.count()).group_by(Event.owner_id),
        ).all(),
    )
    contacts = dict(
        db.execute(
            select(ContactHash.user_id, func.count()).group_by(ContactHash.user_id),
        ).all(),
    )
    grants_out = dict(
        db.execute(
            select(VisibilityGrant.owner_id, func.count()).group_by(VisibilityGrant.owner_id),
        ).all(),
    )
    grants_in = dict(
        db.execute(
            select(VisibilityGrant.viewer_id, func.count()).group_by(VisibilityGrant.viewer_id),
        ).all(),
    )
    keys = set(events) | set(contacts) | set(grants_out) | set(grants_in)
    return {
        key: {
            "events_count": int(events.get(key, 0)),
            "contacts_count": int(contacts.get(key, 0)),
            "grants_out": int(grants_out.get(key, 0)),
            "grants_in": int(grants_in.get(key, 0)),
        }
        for key in keys
    }


def _to_row(user: User, stats: dict[str, int]) -> AdminUserRow:
    phone_hash = user.phone_hash
    phone_e164 = user.phone_e164
    return AdminUserRow(
        id=user.id,
        email=user.email,
        display_name=user.display_name or "",
        avatar_url=user.avatar_url or "",
        is_guest=bool(user.is_guest),
        auth_kind=_auth_kind(user),
        has_phone=bool(phone_hash or phone_e164),
        phone_e164=phone_e164,
        phone_display=format_phone_ru(phone_e164),
        phone_hash=phone_hash,
        phone_hash_prefix=(phone_hash[:12] + "…") if phone_hash else None,
        google_sub=user.google_sub,
        has_password=bool(user.password_hash),
        default_visibility=user.default_visibility,
        created_at=user.created_at,
        updated_at=user.updated_at,
        events_count=stats.get("events_count", 0),
        contacts_count=stats.get("contacts_count", 0),
        grants_out=stats.get("grants_out", 0),
        grants_in=stats.get("grants_in", 0),
    )


def _matches_query(user: User, q: str) -> bool:
    needle = (q or "").strip().lower()
    if not needle:
        return True
    haystacks = [
        str(user.id).lower(),
        (user.email or "").lower(),
        (user.display_name or "").lower(),
        (user.google_sub or "").lower(),
        (user.phone_e164 or "").lower(),
        (user.phone_hash or "").lower(),
        (user.email_hash or "").lower(),
    ]
    if any(needle in item for item in haystacks):
        return True

    phone_digits = normalize_phone(needle)
    if phone_digits:
        e164 = to_e164(needle)
        if e164 and user.phone_e164 and e164 == user.phone_e164:
            return True
        if user.phone_e164 and phone_digits in normalize_phone(user.phone_e164):
            return True
        if user.phone_hash:
            variants = {h.lower() for h in hash_phone_variants(needle)}
            if user.phone_hash.lower() in variants:
                return True
    return False


def _matches_filter(user: User, filt: str) -> bool:
    kind = _auth_kind(user)
    has_phone = bool(user.phone_hash or user.phone_e164)
    if filt == "with_phone":
        return has_phone
    if filt == "without_phone":
        return not has_phone
    if filt == "google":
        return kind == "google"
    if filt == "password":
        return kind == "password"
    if filt == "guest":
        return kind == "guest"
    return True


def _sort_rows(rows: list[AdminUserRow], sort: str) -> list[AdminUserRow]:
    if sort == "created_asc":
        return sorted(rows, key=lambda r: r.created_at or datetime.min)
    if sort == "updated_desc":
        return sorted(rows, key=lambda r: r.updated_at or datetime.min, reverse=True)
    if sort == "name_asc":
        return sorted(rows, key=lambda r: (r.display_name or r.email).lower())
    if sort == "email_asc":
        return sorted(rows, key=lambda r: r.email.lower())
    if sort == "events_desc":
        return sorted(rows, key=lambda r: r.events_count, reverse=True)
    if sort == "contacts_desc":
        return sorted(rows, key=lambda r: r.contacts_count, reverse=True)
    # created_desc default
    return sorted(rows, key=lambda r: r.created_at or datetime.min, reverse=True)


def _list_users(
    db: Session,
    q: str = "",
    filt: FilterKey = "all",
    sort: SortKey = "created_desc",
) -> AdminUsersResponse:
    users = db.scalars(select(User)).all()
    stats = _user_stats(db)
    all_rows = [_to_row(user, stats.get(user.id, {})) for user in users]
    filtered_users = [
        user
        for user in users
        if _matches_query(user, q) and _matches_filter(user, filt)
    ]
    rows = _sort_rows(
        [_to_row(user, stats.get(user.id, {})) for user in filtered_users],
        sort,
    )
    return AdminUsersResponse(
        total=len(all_rows),
        matched=len(rows),
        with_phone=sum(1 for row in all_rows if row.has_phone),
        google_count=sum(1 for row in all_rows if row.auth_kind == "google"),
        password_count=sum(1 for row in all_rows if row.auth_kind == "password"),
        guest_count=sum(1 for row in all_rows if row.auth_kind == "guest"),
        q=q,
        filter=filt,
        sort=sort,
        users=rows,
    )


def _user_detail(db: Session, user_id: UUID) -> AdminUserDetail:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status_code=404, detail="User not found")
    stats = _user_stats(db).get(user.id, {})
    row = _to_row(user, stats)
    recent = db.scalars(
        select(Event).where(Event.owner_id == user.id).order_by(Event.start_at.desc()).limit(10),
    ).all()
    sample_hashes = db.scalars(
        select(ContactHash.phone_hash).where(ContactHash.user_id == user.id).limit(8),
    ).all()
    return AdminUserDetail(
        **row.model_dump(),
        email_hash=user.email_hash,
        recent_events=[
            {
                "id": str(item.id),
                "start_at": item.start_at.isoformat() if item.start_at else None,
                "end_at": item.end_at.isoformat() if item.end_at else None,
                "occupancy": item.occupancy,
                "visibility": item.visibility,
                "title": item.title,
            }
            for item in recent
        ],
        sample_contact_hashes=list(sample_hashes),
    )


@router.get("/v1/admin/users", response_model=AdminUsersResponse)
def admin_list_users(
    _: None = Depends(require_admin),
    db: Session = Depends(get_db),
    q: str = Query(default=""),
    filter: FilterKey = Query(default="all"),
    sort: SortKey = Query(default="created_desc"),
) -> AdminUsersResponse:
    return _list_users(db, q=q, filt=filter, sort=sort)


@router.get("/v1/admin/users/{user_id}", response_model=AdminUserDetail)
def admin_user_detail(
    user_id: UUID,
    _: None = Depends(require_admin),
    db: Session = Depends(get_db),
) -> AdminUserDetail:
    return _user_detail(db, user_id)


@router.delete("/v1/admin/users/{user_id}", status_code=status.HTTP_204_NO_CONTENT)
def admin_delete_user(
    user_id: UUID,
    _: None = Depends(require_admin),
    db: Session = Depends(get_db),
) -> Response:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status_code=404, detail="User not found")
    delete_account(db, user)
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/admin/login", response_class=HTMLResponse)
def admin_login_page(error: str | None = None) -> HTMLResponse:
    err = f'<p class="err">{error}</p>' if error else ""
    return HTMLResponse(_LOGIN_HTML.replace("{{ERROR}}", err))


@router.post("/admin/login")
def admin_login(token: str = Form(...)) -> RedirectResponse:
    expected = _configured_token()
    if not secrets.compare_digest(token.strip(), expected):
        return RedirectResponse(url="/admin/login?error=Неверный+токен", status_code=303)
    response = RedirectResponse(url="/admin", status_code=303)
    response.set_cookie(
        COOKIE_NAME,
        token.strip(),
        httponly=True,
        samesite="lax",
        max_age=60 * 60 * 24 * 14,
    )
    return response


@router.get("/admin/logout")
def admin_logout() -> RedirectResponse:
    response = RedirectResponse(url="/admin/login", status_code=303)
    response.delete_cookie(COOKIE_NAME)
    return response


def _avatar_html(url: str, name: str, size: int = 40) -> str:
    letter = (name.strip()[:1] or "?").upper()
    if url.startswith("http://") or url.startswith("https://"):
        return (
            f'<img class="avatar" src="{_esc(url)}" alt="" width="{size}" height="{size}" '
            f'referrerpolicy="no-referrer" loading="lazy"/>'
        )
    return f'<span class="avatar letter" style="width:{size}px;height:{size}px">{_esc(letter)}</span>'


def _auth_badge(kind: str) -> str:
    labels = {
        "google": ("Google", "badge google"),
        "password": ("Email/пароль", "badge password"),
        "guest": ("Гость", "badge guest"),
        "unknown": ("—", "badge"),
    }
    label, cls = labels.get(kind, labels["unknown"])
    return f'<span class="{cls}">{label}</span>'


def _phone_cell(user: AdminUserRow) -> str:
    if user.phone_display:
        return (
            f'<div class="ok">{_esc(user.phone_display)}</div>'
            f'<div class="muted mono">{_esc(user.phone_e164 or "")}</div>'
        )
    if user.has_phone:
        return (
            '<div class="warn">номер не сохранён</div>'
            f'<div class="muted">hash <code>{_esc(user.phone_hash_prefix or "")}</code></div>'
            '<div class="muted tiny">появится после следующего сохранения телефона в приложении</div>'
        )
    return '<span class="warn">нет телефона</span>'


@router.get("/admin", response_class=HTMLResponse)
def admin_panel(
    request: Request,
    db: Session = Depends(get_db),
    token: str | None = Query(default=None),
    deleted: str | None = Query(default=None),
    q: str = Query(default=""),
    filter: FilterKey = Query(default="all"),
    sort: SortKey = Query(default="created_desc"),
) -> HTMLResponse:
    try:
        require_admin(request, token)
    except HTTPException:
        return RedirectResponse(url="/admin/login", status_code=303)

    payload = _list_users(db, q=q, filt=filter, sort=sort)
    rows_html = []
    for user in payload.users:
        created = user.created_at.strftime("%Y-%m-%d %H:%M") if user.created_at else "—"
        updated = user.updated_at.strftime("%Y-%m-%d %H:%M") if user.updated_at else "—"
        name = user.display_name or "—"
        label_js = _esc_js(user.display_name or user.email)
        google_line = (
            f'<div class="muted tiny">google_sub <code>{_esc((user.google_sub or "")[:24])}…</code></div>'
            if user.google_sub and len(user.google_sub) > 24
            else (
                f'<div class="muted tiny">google_sub <code>{_esc(user.google_sub)}</code></div>'
                if user.google_sub
                else ""
            )
        )
        rows_html.append(
            f"""
            <tr>
              <td class="user-cell">
                <div class="user-row">
                  {_avatar_html(user.avatar_url, name)}
                  <div>
                    <a href="/admin/users/{user.id}"><strong>{_esc(name)}</strong></a>
                    {_auth_badge(user.auth_kind)}
                    <div class="muted">{_esc(user.email)}</div>
                    <div class="muted tiny mono">id {_esc(str(user.id))}</div>
                    {google_line}
                  </div>
                </div>
              </td>
              <td>{_phone_cell(user)}</td>
              <td>
                <div>события <strong>{user.events_count}</strong></div>
                <div class="muted">контакты {user.contacts_count}</div>
                <div class="muted">гранты {user.grants_out}/{user.grants_in}</div>
                <div class="muted tiny">visibility {_esc(user.default_visibility)}</div>
              </td>
              <td>
                <div>{created}</div>
                <div class="muted tiny">обновлён {updated}</div>
              </td>
              <td>
                <form method="post" action="/admin/users/{user.id}/delete"
                      onsubmit="return confirm('Удалить аккаунт «{label_js}»? Это необратимо.');">
                  <button type="submit" class="danger">Удалить</button>
                </form>
              </td>
            </tr>
            """,
        )
    flash = (
        '<div class="flash ok">Аккаунт удалён</div>'
        if deleted == "1"
        else ""
    )
    filter_options = [
        ("all", "Все"),
        ("with_phone", "С телефоном"),
        ("without_phone", "Без телефона"),
        ("google", "Google"),
        ("password", "Email/пароль"),
        ("guest", "Гости"),
    ]
    sort_options = [
        ("created_desc", "Сначала новые"),
        ("created_asc", "Сначала старые"),
        ("updated_desc", "Недавно обновлённые"),
        ("name_asc", "По имени A→Z"),
        ("email_asc", "По email A→Z"),
        ("events_desc", "По событиям"),
        ("contacts_desc", "По контактам"),
    ]
    filter_html = "".join(
        f'<option value="{value}" {"selected" if payload.filter == value else ""}>{label}</option>'
        for value, label in filter_options
    )
    sort_html = "".join(
        f'<option value="{value}" {"selected" if payload.sort == value else ""}>{label}</option>'
        for value, label in sort_options
    )
    body = _PANEL_HTML
    replacements = {
        "{{TOTAL}}": str(payload.total),
        "{{MATCHED}}": str(payload.matched),
        "{{WITH_PHONE}}": str(payload.with_phone),
        "{{GOOGLE}}": str(payload.google_count),
        "{{PASSWORD}}": str(payload.password_count),
        "{{GUEST}}": str(payload.guest_count),
        "{{Q}}": _esc(payload.q),
        "{{FILTER_OPTIONS}}": filter_html,
        "{{SORT_OPTIONS}}": sort_html,
        "{{FLASH}}": flash,
        "{{ROWS}}": "\n".join(rows_html)
        or '<tr><td colspan="5">Никого не найдено — сбросьте поиск/фильтр</td></tr>',
    }
    for key, value in replacements.items():
        body = body.replace(key, value)
    return HTMLResponse(body)


@router.get("/admin/users/{user_id}", response_class=HTMLResponse)
def admin_user_page(
    user_id: UUID,
    request: Request,
    db: Session = Depends(get_db),
    token: str | None = Query(default=None),
) -> HTMLResponse:
    try:
        require_admin(request, token)
    except HTTPException:
        return RedirectResponse(url="/admin/login", status_code=303)

    detail = _user_detail(db, user_id)
    events_html = "".join(
        f"<li><code>{_esc(ev['occupancy'])}</code> {_esc(ev.get('title') or 'без названия')} "
        f"<span class='muted'>{_esc(str(ev.get('start_at') or ''))}</span></li>"
        for ev in detail.recent_events
    ) or "<li class='muted'>событий нет</li>"
    contacts_html = "".join(f"<li><code>{_esc(h)}</code></li>" for h in detail.sample_contact_hashes) or (
        "<li class='muted'>контакты ещё не синхронизировали</li>"
    )
    created = detail.created_at.strftime("%Y-%m-%d %H:%M") if detail.created_at else "—"
    updated = detail.updated_at.strftime("%Y-%m-%d %H:%M") if detail.updated_at else "—"
    phone_block = (
        f"<strong>{_esc(detail.phone_display or detail.phone_e164 or '—')}</strong>"
        if detail.phone_e164
        else (
            '<span class="warn">plain-номер ещё не сохранён</span>'
            if detail.has_phone
            else '<span class="warn">нет телефона</span>'
        )
    )
    avatar = _avatar_html(detail.avatar_url, detail.display_name or detail.email, size=72)
    body = _DETAIL_HTML
    replacements = {
        "{{NAME}}": _esc(detail.display_name or "—"),
        "{{NAME_JS}}": _esc_js(detail.display_name or detail.email),
        "{{EMAIL}}": _esc(detail.email),
        "{{ID}}": str(detail.id),
        "{{AVATAR}}": avatar,
        "{{AUTH}}": _auth_badge(detail.auth_kind),
        "{{PHONE_BLOCK}}": phone_block,
        "{{PHONE_E164}}": _esc(detail.phone_e164 or "—"),
        "{{PHONE_HASH}}": _esc(detail.phone_hash or "—"),
        "{{EMAIL_HASH}}": _esc(detail.email_hash or "—"),
        "{{GOOGLE_SUB}}": _esc(detail.google_sub or "—"),
        "{{HAS_PASSWORD}}": "да" if detail.has_password else "нет",
        "{{AVATAR_URL}}": _esc(detail.avatar_url or "—"),
        "{{EVENTS}}": str(detail.events_count),
        "{{CONTACTS}}": str(detail.contacts_count),
        "{{GRANTS}}": f"{detail.grants_out} исходящих / {detail.grants_in} входящих",
        "{{CREATED}}": created,
        "{{UPDATED}}": updated,
        "{{VIS}}": _esc(detail.default_visibility),
        "{{EVENTS_LIST}}": events_html,
        "{{CONTACTS_LIST}}": contacts_html,
    }
    for key, value in replacements.items():
        body = body.replace(key, value)
    return HTMLResponse(body)


@router.post("/admin/users/{user_id}/delete")
def admin_delete_user_form(
    user_id: UUID,
    request: Request,
    db: Session = Depends(get_db),
    token: str | None = Query(default=None),
) -> RedirectResponse:
    try:
        require_admin(request, token)
    except HTTPException:
        return RedirectResponse(url="/admin/login", status_code=303)

    user = db.get(User, user_id)
    if user is None:
        return RedirectResponse(url="/admin", status_code=303)
    delete_account(db, user)
    return RedirectResponse(url="/admin?deleted=1", status_code=303)


def _esc(value: str) -> str:
    return (
        value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
    )


def _esc_js(value: str) -> str:
    return (
        value.replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\r", " ")
        .replace("\n", " ")
    )


_LOGIN_HTML = """<!doctype html>
<html lang="ru">
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <title>MyTime Admin</title>
  <style>
    :root { color-scheme: light; --ink:#1c2418; --line:#d7ddd2; --bg:#f4f1ea; --olive:#4f6b43; --danger:#a33; }
    body { margin:0; font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, sans-serif; background:linear-gradient(180deg,#efeae0,#f7f5f0); color:var(--ink); }
    .wrap { max-width:420px; margin:12vh auto; padding:24px; background:#fff; border:1px solid var(--line); border-radius:16px; box-shadow:0 10px 40px rgba(0,0,0,.06); }
    h1 { margin:0 0 8px; font-size:1.4rem; }
    p { color:#556; }
    input { width:100%; box-sizing:border-box; padding:12px 14px; border:1px solid var(--line); border-radius:10px; font-size:1rem; }
    button { margin-top:12px; width:100%; padding:12px; border:0; border-radius:10px; background:var(--olive); color:#fff; font-weight:600; cursor:pointer; }
    .err { color:var(--danger); }
  </style>
</head>
<body>
  <div class="wrap">
    <h1>MyTime Admin</h1>
    <p>Вход по админ-токену. Здесь видно, кто зарегистрировался в приложении.</p>
    {{ERROR}}
    <form method="post" action="/admin/login">
      <input type="password" name="token" placeholder="ADMIN_TOKEN" required autofocus/>
      <button type="submit">Войти</button>
    </form>
  </div>
</body>
</html>
"""

_PANEL_HTML = """<!doctype html>
<html lang="ru">
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <title>MyTime Admin — пользователи</title>
  <style>
    :root { --ink:#1c2418; --line:#d7ddd2; --bg:#f4f1ea; --olive:#4f6b43; --ok:#2f6b3c; --warn:#9a6b16; --danger:#a33; }
    body { margin:0; font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, sans-serif; background:var(--bg); color:var(--ink); }
    header { display:flex; justify-content:space-between; align-items:center; gap:12px; padding:18px 20px; background:#fff; border-bottom:1px solid var(--line); }
    h1 { margin:0; font-size:1.25rem; }
    a { color:var(--olive); text-decoration:none; }
    .stats { display:flex; gap:12px; flex-wrap:wrap; padding:16px 20px 8px; }
    .card { background:#fff; border:1px solid var(--line); border-radius:12px; padding:14px 16px; min-width:120px; }
    .card strong { display:block; font-size:1.35rem; }
    .toolbar { display:flex; flex-wrap:wrap; gap:10px; align-items:end; padding:8px 20px 16px; }
    .toolbar label { display:flex; flex-direction:column; gap:4px; font-size:.85rem; color:#556; }
    .toolbar input, .toolbar select { min-width:180px; padding:10px 12px; border:1px solid var(--line); border-radius:10px; font-size:.95rem; background:#fff; color:var(--ink); }
    .toolbar input[name=q] { min-width:260px; }
    .toolbar button, .toolbar a.btn { padding:10px 14px; border:0; border-radius:10px; background:var(--olive); color:#fff; font-weight:600; cursor:pointer; text-decoration:none; display:inline-block; }
    .toolbar a.btn.ghost { background:#fff; color:var(--olive); border:1px solid var(--line); }
    .wrap { padding:0 20px 28px; overflow:auto; }
    table { width:100%; border-collapse:collapse; background:#fff; border:1px solid var(--line); border-radius:12px; overflow:hidden; }
    th, td { text-align:left; padding:12px 14px; border-bottom:1px solid var(--line); vertical-align:top; }
    th { font-size:.85rem; color:#556; background:#fafaf7; }
    .muted { color:#667; font-size:.9rem; }
    .tiny { font-size:.78rem; }
    .mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; }
    .ok { color:var(--ok); font-weight:600; }
    .warn { color:var(--warn); font-weight:600; }
    code { font-size:.78rem; background:#f0eee8; padding:1px 6px; border-radius:6px; }
    button.danger { border:0; background:#f6e4e2; color:var(--danger); font-weight:600; padding:8px 12px; border-radius:8px; cursor:pointer; }
    button.danger:hover { background:#efd2ce; }
    .flash { margin:0 20px 12px; padding:12px 14px; border-radius:10px; background:#e7f3ea; color:var(--ok); font-weight:600; }
    .user-row { display:flex; gap:12px; align-items:flex-start; }
    .avatar { border-radius:12px; object-fit:cover; background:#e7ebd9; flex:0 0 auto; }
    .avatar.letter { display:inline-flex; align-items:center; justify-content:center; font-weight:700; color:var(--olive); }
    .badge { display:inline-block; margin-left:6px; padding:2px 8px; border-radius:999px; font-size:.72rem; font-weight:700; background:#eee; color:#555; vertical-align:middle; }
    .badge.google { background:#e8f0fe; color:#1a73e8; }
    .badge.password { background:#e7f3ea; color:#2f6b3c; }
    .badge.guest { background:#f3efe4; color:#7a6a3a; }
  </style>
</head>
<body>
  <header>
    <h1>Зарегистрированные пользователи</h1>
    <div><a href="/admin">Сбросить</a> · <a href="/admin/logout">Выйти</a></div>
  </header>
  <div class="stats">
    <div class="card"><strong>{{TOTAL}}</strong>всего</div>
    <div class="card"><strong>{{MATCHED}}</strong>в выборке</div>
    <div class="card"><strong>{{WITH_PHONE}}</strong>с телефоном</div>
    <div class="card"><strong>{{GOOGLE}}</strong>Google</div>
    <div class="card"><strong>{{PASSWORD}}</strong>email/пароль</div>
    <div class="card"><strong>{{GUEST}}</strong>гости</div>
  </div>
  <form class="toolbar" method="get" action="/admin">
    <label>Поиск
      <input type="search" name="q" value="{{Q}}" placeholder="email, имя, id, телефон, google_sub"/>
    </label>
    <label>Фильтр
      <select name="filter">{{FILTER_OPTIONS}}</select>
    </label>
    <label>Сортировка
      <select name="sort">{{SORT_OPTIONS}}</select>
    </label>
    <button type="submit">Применить</button>
    <a class="btn ghost" href="/admin">Сбросить</a>
  </form>
  {{FLASH}}
  <div class="wrap">
    <table>
      <thead>
        <tr>
          <th>Профиль</th>
          <th>Телефон</th>
          <th>Активность</th>
          <th>Даты</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        {{ROWS}}
      </tbody>
    </table>
  </div>
</body>
</html>
"""

_DETAIL_HTML = """<!doctype html>
<html lang="ru">
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <title>{{NAME}} — MyTime Admin</title>
  <style>
    :root { --ink:#1c2418; --line:#d7ddd2; --bg:#f4f1ea; --olive:#4f6b43; --danger:#a33; --warn:#9a6b16; }
    body { margin:0; font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, sans-serif; background:var(--bg); color:var(--ink); }
    header, main { max-width:960px; margin:0 auto; padding:20px; }
    a { color:var(--olive); }
    .hero { display:flex; gap:16px; align-items:center; }
    .avatar { border-radius:18px; object-fit:cover; background:#e7ebd9; }
    .avatar.letter { display:inline-flex; align-items:center; justify-content:center; font-weight:700; color:var(--olive); font-size:1.6rem; }
    .card { background:#fff; border:1px solid var(--line); border-radius:14px; padding:16px; margin-bottom:14px; }
    .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(200px,1fr)); gap:10px; }
    .muted { color:#667; }
    .warn { color:var(--warn); font-weight:600; }
    code { word-break:break-all; background:#f0eee8; padding:1px 6px; border-radius:6px; }
    ul { margin:8px 0 0; padding-left:18px; }
    .badge { display:inline-block; margin-left:6px; padding:2px 8px; border-radius:999px; font-size:.75rem; font-weight:700; background:#eee; color:#555; }
    .badge.google { background:#e8f0fe; color:#1a73e8; }
    .badge.password { background:#e7f3ea; color:#2f6b3c; }
    .badge.guest { background:#f3efe4; color:#7a6a3a; }
    .danger-zone { border-color:#efd2ce; }
    button.danger { border:0; background:#a33; color:#fff; font-weight:600; padding:12px 16px; border-radius:10px; cursor:pointer; }
    button.danger:hover { background:#8e2c2c; }
  </style>
</head>
<body>
  <header>
    <p><a href="/admin">← ко всем пользователям</a></p>
    <div class="hero">
      {{AVATAR}}
      <div>
        <h1>{{NAME}} {{AUTH}}</h1>
        <p class="muted">{{EMAIL}}</p>
      </div>
    </div>
  </header>
  <main>
    <div class="card grid">
      <div><div class="muted">id</div><code>{{ID}}</code></div>
      <div><div class="muted">телефон</div>{{PHONE_BLOCK}}</div>
      <div><div class="muted">E.164</div><code>{{PHONE_E164}}</code></div>
      <div><div class="muted">пароль задан</div><strong>{{HAS_PASSWORD}}</strong></div>
      <div><div class="muted">события</div><strong>{{EVENTS}}</strong></div>
      <div><div class="muted">хешей контактов</div><strong>{{CONTACTS}}</strong></div>
      <div><div class="muted">гранты</div><strong>{{GRANTS}}</strong></div>
      <div><div class="muted">видимость по умолчанию</div><strong>{{VIS}}</strong></div>
      <div><div class="muted">создан</div>{{CREATED}}</div>
      <div><div class="muted">обновлён</div>{{UPDATED}}</div>
    </div>
    <div class="card">
      <div class="muted">avatar_url</div>
      <code>{{AVATAR_URL}}</code>
    </div>
    <div class="card">
      <div class="muted">google_sub</div>
      <code>{{GOOGLE_SUB}}</code>
    </div>
    <div class="card">
      <div class="muted">phone_hash</div>
      <code>{{PHONE_HASH}}</code>
    </div>
    <div class="card">
      <div class="muted">email_hash</div>
      <code>{{EMAIL_HASH}}</code>
    </div>
    <div class="card">
      <h3>Последние события</h3>
      <ul>{{EVENTS_LIST}}</ul>
    </div>
    <div class="card">
      <h3>Хеши из sync контактов</h3>
      <ul>{{CONTACTS_LIST}}</ul>
    </div>
    <div class="card danger-zone">
      <h3>Удаление аккаунта</h3>
      <p class="muted">Удалит пользователя и связанные данные (события, контакты, гранты, токены). Действие необратимо.</p>
      <form method="post" action="/admin/users/{{ID}}/delete"
            onsubmit="return confirm('Удалить аккаунт «{{NAME_JS}}»? Это необратимо.');">
        <button type="submit" class="danger">Удалить аккаунт</button>
      </form>
    </div>
  </main>
</body>
</html>
"""
