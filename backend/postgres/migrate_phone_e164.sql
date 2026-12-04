-- Plain phone for admin panel (search/display). Not returned in public UserOut.
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_e164 TEXT;
