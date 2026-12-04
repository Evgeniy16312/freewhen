from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field


class UserOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: UUID
    email: str
    display_name: str
    avatar_url: str = ""
    is_guest: bool = False
    phone_hash: str | None = None
    # Own number for profile UI (caller is the account owner via /me / auth).
    phone_e164: str | None = None
    default_visibility: str = "free_busy"


class AuthResponse(BaseModel):
    access_token: str
    refresh_token: str
    user: UserOut


class GoogleAuthRequest(BaseModel):
    id_token: str = Field(min_length=1)
    # Optional hints until real Google token verify is wired.
    email: str | None = None
    display_name: str | None = None


class DevAuthRequest(BaseModel):
    email: str = Field(min_length=3)
    display_name: str = "Dev User"


class RegisterRequest(BaseModel):
    email: str = Field(min_length=3, max_length=254)
    password: str = Field(min_length=1, max_length=128)
    display_name: str | None = Field(default=None, max_length=80)


class LoginRequest(BaseModel):
    email: str = Field(min_length=3, max_length=254)
    password: str = Field(min_length=1, max_length=128)


class RefreshRequest(BaseModel):
    refresh_token: str = Field(min_length=10)


class LogoutRequest(BaseModel):
    refresh_token: str | None = None


class PatchMeRequest(BaseModel):
    display_name: str | None = Field(default=None, min_length=1, max_length=80)
    avatar_url: str | None = Field(default=None, max_length=2048)
    phone_hash: str | None = Field(default=None, min_length=16, max_length=128)
    # Stored for admin + returned to owner in UserOut for profile display.
    phone_e164: str | None = Field(default=None, max_length=20)


class UpsertDeviceTokenRequest(BaseModel):
    token: str = Field(min_length=20, max_length=4096)
    platform: str = Field(default="android", max_length=32)


class DeviceTokenResponse(BaseModel):
    ok: bool = True


class HealthResponse(BaseModel):
    status: str
    env: str
    db: str
