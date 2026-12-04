from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    app_env: str = "production"
    database_url: str
    jwt_secret: str
    contact_hash_pepper: str = "dev-pepper"
    admin_token: str = ""
    # OAuth 2.0 Web Client ID (тот же, что GOOGLE_WEB_CLIENT_ID в Android).
    google_client_id: str = ""
    # Разрешить POST /v1/auth/dev (только локально). На проде всегда false.
    allow_dev_auth: bool = False
    access_token_ttl_minutes: int = 60 * 24 * 7
    refresh_token_ttl_days: int = 60
    # FCM HTTP v1 (optional). Without these, in-app notifications still work.
    fcm_project_id: str = ""
    # Absolute path inside the container, e.g. /run/secrets/fcm-service-account.json
    fcm_service_account_file: str = ""
    # Inline JSON alternative to the file (prefer file on VPS).
    fcm_service_account_json: str = ""


settings = Settings()
