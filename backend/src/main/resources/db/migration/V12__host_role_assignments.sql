-- Host role: door staff accounts linked to an organizer organization, assigned per event.

CREATE TABLE event_host_assignments (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    host_user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    event_id        UUID NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    assigned_by_id  UUID NOT NULL REFERENCES users (id),
    assigned_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    revoked_at      TIMESTAMPTZ
);

CREATE UNIQUE INDEX uq_event_host_active ON event_host_assignments (host_user_id, event_id) WHERE revoked_at IS NULL;

CREATE INDEX idx_event_host_assignments_host ON event_host_assignments (host_user_id) WHERE revoked_at IS NULL;
CREATE INDEX idx_event_host_assignments_event ON event_host_assignments (event_id) WHERE revoked_at IS NULL;

CREATE TABLE host_activation_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    used        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_host_activation_tokens_user ON host_activation_tokens (user_id);
