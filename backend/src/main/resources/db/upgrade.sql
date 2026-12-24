-- For an EXISTING eventzone database created from an older schema.sql / seed.sql.
-- Safe to run more than once; it does not delete or replace any of your data.
--
--   psql -U postgres -d eventzone -f backend/src/main/resources/db/upgrade.sql

BEGIN;

ALTER TABLE booking ADD COLUMN IF NOT EXISTS created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE TABLE IF NOT EXISTS revoked_tokens (
    token_id varchar(36) PRIMARY KEY,
    expires_at timestamptz NOT NULL
);

-- The old seed had a placeholder instead of a real BCrypt hash, so nobody could log in.
-- Only those placeholder rows are changed. Demo password (local use only): Password@123
UPDATE users
SET password_hash = '$2a$10$HId6RXHLbIjXCPFoYP87OOLQm0lbcoY0Okg8Ymi0BYSLJ61mbu9tK'
WHERE password_hash = '$2a$10$hash';

COMMIT;
