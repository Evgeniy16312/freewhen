"""Admin panel: registered users overview (token-protected)."""

from __future__ import annotations

import secrets
from datetime import datetime
from uuid import UUID

from fastapi import APIRouter, Depends, Form, HTTPException, Query, Request, status
from fastapi.responses import HTMLResponse, RedirectResponse
from pydantic import BaseModel
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.db import get_db
from app.models import ContactHash, Event, User, VisibilityGrant
from app.settings import settings

router = APIRouter(tags=["admin"])

COOKIE_NAME = "fw_admin_token"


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


class AdminUserRow(BaseModel):
    id: UUID
    email: str
    display_name: str
    is_guest: bool
    has_phone: bool
    phone_hash_prefix: str | None
    default_visibility: str
    created_at: datetime | None
    events_count: int
    contacts_count: int
    grants_out: int
    grants_in: int


class AdminUsersResponse(BaseModel):
    total: int
    with_phone: int
    users: list[AdminUserRow]


class AdminUserDetail(AdminUserRow):
    phone_hash: str | None
    avatar_url: str
    google_sub: str | None
    updated_at: datetime | None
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
    phone = user.phone_hash
    return AdminUserRow(
        id=user.id,
        email=user.email,
        display_name=user.display_name or "",
        is_guest=bool(user.is_guest),
        has_phone=bool(phone),
        phone_hash_prefix=(phone[:12] + "…") if phone else None,
        default_visibility=user.default_visibility,
        created_at=user.created_at,
        events_count=stats.get("events_count", 0),
        contacts_count=stats.get("contacts_count", 0),
        grants_out=stats.get("grants_out", 0),
        grants_in=stats.get("grants_in", 0),
    )


def _list_users(db: Session) -> AdminUsersResponse:
    users = db.scalars(select(User).order_by(User.created_at.desc())).all()
    stats = _user_stats(db)
    rows = [_to_row(user, stats.get(user.id, {})) for user in users]
    return AdminUsersResponse(
        total=len(rows),
        with_phone=sum(1 for row in rows if row.has_phone),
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
        phone_hash=user.phone_hash,
        avatar_url=user.avatar_url or "",
        google_sub=user.google_sub,
        updated_at=user.updated_at,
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
        sample_contact_hashes=[f"{h[:12]}…" for h in sample_hashes],
    )


@router.get("/v1/admin/users", response_model=AdminUsersResponse)
def admin_list_users(
    _: None = Depends(require_admin),
    db: Session = Depends(get_db),
) -> AdminUsersResponse:
    return _list_users(db)


@router.get("/v1/admin/users/{user_id}", response_model=AdminUserDetail)
def admin_user_detail(
    user_id: UUID,
    _: None = Depends(require_admin),
    db: Session = Depends(get_db),
) -> AdminUserDetail:
    return _user_detail(db, user_id)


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


@router.get("/admin", response_class=HTMLResponse)
def admin_panel(
    request: Request,
    db: Session = Depends(get_db),
    token: str | None = Query(default=None),
) -> HTMLResponse:
    try:
        require_admin(request, token)
    except HTTPException:
        return RedirectResponse(url="/admin/login", status_code=303)

    payload = _list_users(db)
    rows_html = []
    for user in payload.users:
        created = user.created_at.strftime("%Y-%m-%d %H:%M") if user.created_at else "—"
        phone_badge = (
            f'<span class="ok">телефон есть</span> <code>{user.phone_hash_prefix}</code>'
            if user.has_phone
            else '<span class="warn">нет телефона</span>'
        )
        guest = ' <span class="muted">гость</span>' if user.is_guest else ""
        rows_html.append(
            f"""
            <tr>
              <td>
                <a href="/admin/users/{user.id}"><strong>{_esc(user.display_name or "—")}</strong></a>{guest}<br/>
                <span class="muted">{_esc(user.email)}</span>
              </td>
              <td>{phone_badge}</td>
              <td>{user.events_count}</td>
              <td>{user.contacts_count}</td>
              <td>{user.grants_out}/{user.grants_in}</td>
              <td>{created}</td>
            </tr>
            """,
        )
    body = _PANEL_HTML.replace("{{TOTAL}}", str(payload.total))
    body = body.replace("{{WITH_PHONE}}", str(payload.with_phone))
    body = body.replace("{{ROWS}}", "\n".join(rows_html) or '<tr><td colspan="6">Пока нет пользователей</td></tr>')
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
    body = _DETAIL_HTML
    replacements = {
        "{{NAME}}": _esc(detail.display_name or "—"),
        "{{EMAIL}}": _esc(detail.email),
        "{{ID}}": str(detail.id),
        "{{PHONE}}": _esc(detail.phone_hash or "—"),
        "{{HAS_PHONE}}": "да" if detail.has_phone else "нет",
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


def _esc(value: str) -> str:
    return (
        value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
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
    :root { --ink:#1c2418; --line:#d7ddd2; --bg:#f4f1ea; --olive:#4f6b43; --ok:#2f6b3c; --warn:#9a6b16; }
    body { margin:0; font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, sans-serif; background:var(--bg); color:var(--ink); }
    header { display:flex; justify-content:space-between; align-items:center; gap:12px; padding:18px 20px; background:#fff; border-bottom:1px solid var(--line); }
    h1 { margin:0; font-size:1.25rem; }
    a { color:var(--olive); text-decoration:none; }
    .stats { display:flex; gap:12px; flex-wrap:wrap; padding:16px 20px; }
    .card { background:#fff; border:1px solid var(--line); border-radius:12px; padding:14px 16px; min-width:140px; }
    .card strong { display:block; font-size:1.4rem; }
    .wrap { padding:0 20px 28px; overflow:auto; }
    table { width:100%; border-collapse:collapse; background:#fff; border:1px solid var(--line); border-radius:12px; overflow:hidden; }
    th, td { text-align:left; padding:12px 14px; border-bottom:1px solid var(--line); vertical-align:top; }
    th { font-size:.85rem; color:#556; background:#fafaf7; }
    .muted { color:#667; font-size:.9rem; }
    .ok { color:var(--ok); font-weight:600; }
    .warn { color:var(--warn); font-weight:600; }
    code { font-size:.8rem; background:#f0eee8; padding:1px 6px; border-radius:6px; }
  </style>
</head>
<body>
  <header>
    <h1>Зарегистрированные пользователи</h1>
    <div><a href="/admin">Обновить</a> · <a href="/admin/logout">Выйти</a></div>
  </header>
  <div class="stats">
    <div class="card"><strong>{{TOTAL}}</strong>всего</div>
    <div class="card"><strong>{{WITH_PHONE}}</strong>с телефоном</div>
  </div>
  <div class="wrap">
    <table>
      <thead>
        <tr>
          <th>Пользователь</th>
          <th>Телефон для поиска</th>
          <th>События</th>
          <th>Контакты sync</th>
          <th>Гранты out/in</th>
          <th>Регистрация</th>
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
    :root { --ink:#1c2418; --line:#d7ddd2; --bg:#f4f1ea; --olive:#4f6b43; }
    body { margin:0; font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, sans-serif; background:var(--bg); color:var(--ink); }
    header, main { max-width:900px; margin:0 auto; padding:20px; }
    a { color:var(--olive); }
    .card { background:#fff; border:1px solid var(--line); border-radius:14px; padding:16px; margin-bottom:14px; }
    .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(180px,1fr)); gap:10px; }
    .muted { color:#667; }
    code { word-break:break-all; background:#f0eee8; padding:1px 6px; border-radius:6px; }
    ul { margin:8px 0 0; padding-left:18px; }
  </style>
</head>
<body>
  <header>
    <p><a href="/admin">← ко всем пользователям</a></p>
    <h1>{{NAME}}</h1>
    <p class="muted">{{EMAIL}}</p>
  </header>
  <main>
    <div class="card grid">
      <div><div class="muted">id</div><code>{{ID}}</code></div>
      <div><div class="muted">телефон привязан</div><strong>{{HAS_PHONE}}</strong></div>
      <div><div class="muted">события</div><strong>{{EVENTS}}</strong></div>
      <div><div class="muted">хешей контактов</div><strong>{{CONTACTS}}</strong></div>
      <div><div class="muted">гранты</div><strong>{{GRANTS}}</strong></div>
      <div><div class="muted">видимость по умолчанию</div><strong>{{VIS}}</strong></div>
      <div><div class="muted">создан</div>{{CREATED}}</div>
      <div><div class="muted">обновлён</div>{{UPDATED}}</div>
    </div>
    <div class="card">
      <div class="muted">phone_hash</div>
      <code>{{PHONE}}</code>
    </div>
    <div class="card">
      <h3>Последние события</h3>
      <ul>{{EVENTS_LIST}}</ul>
    </div>
    <div class="card">
      <h3>Пример хешей из sync контактов</h3>
      <ul>{{CONTACTS_LIST}}</ul>
    </div>
  </main>
</body>
</html>
"""
