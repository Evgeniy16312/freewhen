-- Busy import from device / Google calendars (GROWTH #1).
ALTER TABLE events ADD COLUMN IF NOT EXISTS source TEXT NOT NULL DEFAULT '';
ALTER TABLE events ADD COLUMN IF NOT EXISTS external_key TEXT;

CREATE INDEX IF NOT EXISTS ix_events_owner_source
  ON events (owner_id, source)
  WHERE source <> '';
