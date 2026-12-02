from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    app_env: str = "production"
    database_url: str
    jwt_secret: str
    contact_hash_pepper: str = "dev-pepper"
    access_token_ttl_minutes: int = 60 * 24 * 7
    refresh_token_ttl_days: int = 60


settings = Settings()
