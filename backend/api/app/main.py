from fastapi import Depends, FastAPI
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.db import get_db
from app.routers import admin, auth, common_window, events, friends, me, social
from app.schemas import HealthResponse
from app.settings import settings

app = FastAPI(
    title="FreeWhen API",
    version="0.1.0",
    docs_url="/docs",
    redoc_url=None,
)

app.include_router(auth.router)
app.include_router(me.router)
app.include_router(events.router)
app.include_router(friends.router)
app.include_router(social.router)
app.include_router(common_window.router)
app.include_router(admin.router)


@app.get("/health", response_model=HealthResponse)
def health(db: Session = Depends(get_db)) -> HealthResponse:
    try:
        db.execute(text("SELECT 1"))
        db_status = "ok"
    except Exception:  # noqa: BLE001
        db_status = "error"
    return HealthResponse(
        status="ok" if db_status == "ok" else "degraded",
        env=settings.app_env,
        db=db_status,
    )


@app.get("/v1")
def root() -> dict[str, str]:
    return {"service": "freewhen-api", "version": "0.1.0"}
