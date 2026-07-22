-- Pass 4: tokenized public registration link per event.

ALTER TABLE events
    ADD COLUMN public_registration_token VARCHAR(64),
    ADD COLUMN public_registration_enabled BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX uq_events_public_registration_token
    ON events (public_registration_token)
    WHERE public_registration_token IS NOT NULL;
