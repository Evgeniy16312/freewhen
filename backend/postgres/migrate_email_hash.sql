-- Match friends by account email (same pepper as phone hashes on client).
ALTER TABLE users ADD COLUMN IF NOT EXISTS email_hash TEXT;
CREATE UNIQUE INDEX IF NOT EXISTS users_email_hash_key ON users (email_hash)
    WHERE email_hash IS NOT NULL;
