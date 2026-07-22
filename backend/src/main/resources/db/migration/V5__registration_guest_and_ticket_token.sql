-- Pass 1–2: guest registration data + ticket access tokens (no participant User accounts).

-- Clear dependent data that still referenced participant users (safe for local/demo reset).
DELETE FROM tickets;
DELETE FROM payment_intents;
DELETE FROM refund_requests;
DELETE FROM registrations;

-- Registrations: drop user_id, add guest participant columns
ALTER TABLE registrations DROP CONSTRAINT IF EXISTS registrations_user_id_fkey;
DROP INDEX IF EXISTS idx_registrations_user_id;
ALTER TABLE registrations DROP COLUMN IF EXISTS user_id;

ALTER TABLE registrations
    ADD COLUMN participant_first_name VARCHAR(255) NOT NULL DEFAULT 'Guest',
    ADD COLUMN participant_last_name VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN participant_email VARCHAR(255) NOT NULL DEFAULT 'guest@example.com',
    ADD COLUMN participant_phone VARCHAR(255);

ALTER TABLE registrations
    ALTER COLUMN participant_first_name DROP DEFAULT,
    ALTER COLUMN participant_last_name DROP DEFAULT,
    ALTER COLUMN participant_email DROP DEFAULT;

CREATE INDEX idx_registrations_participant_email ON registrations (participant_email);

-- Tickets: drop owner_user_id, add opaque access_token
ALTER TABLE tickets DROP CONSTRAINT IF EXISTS tickets_owner_user_id_fkey;
DROP INDEX IF EXISTS idx_tickets_owner_user_id;
ALTER TABLE tickets DROP COLUMN IF EXISTS owner_user_id;

ALTER TABLE tickets
    ADD COLUMN access_token VARCHAR(64) NOT NULL DEFAULT '';

-- Existing rows were deleted; drop temporary default if any survive and enforce uniqueness
UPDATE tickets SET access_token = REPLACE(gen_random_uuid()::text, '-', '') WHERE access_token = '';
ALTER TABLE tickets ALTER COLUMN access_token DROP DEFAULT;
ALTER TABLE tickets ADD CONSTRAINT uq_tickets_access_token UNIQUE (access_token);
