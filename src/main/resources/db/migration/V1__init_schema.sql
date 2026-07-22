CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    role VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL,
    organization VARCHAR(255),
    phone VARCHAR(255),
    avatar_url TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    last_login_at TIMESTAMPTZ
);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE password_reset_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE categories (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255) NOT NULL UNIQUE,
    icon VARCHAR(255),
    description TEXT
);

CREATE TABLE venues (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(255) NOT NULL,
    postal_code VARCHAR(255),
    country VARCHAR(255) NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    capacity INTEGER,
    description TEXT
);

CREATE TABLE events (
    id UUID PRIMARY KEY,
    slug VARCHAR(255) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    short_description VARCHAR(255) NOT NULL,
    cover_image_url VARCHAR(255),
    status VARCHAR(255) NOT NULL,
    category_id UUID NOT NULL REFERENCES categories (id),
    venue_id UUID NOT NULL REFERENCES venues (id),
    organizer_id UUID NOT NULL REFERENCES users (id),
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,
    city VARCHAR(255) NOT NULL,
    capacity INTEGER NOT NULL,
    visibility VARCHAR(255) NOT NULL,
    price_from NUMERIC(12, 2) NOT NULL,
    is_free BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE ticket_types (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES events (id),
    name VARCHAR(255) NOT NULL,
    kind VARCHAR(255) NOT NULL,
    price NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    quantity_total INTEGER NOT NULL,
    quantity_sold INTEGER NOT NULL,
    sale_start_at TIMESTAMPTZ,
    sale_end_at TIMESTAMPTZ,
    max_per_order INTEGER,
    description TEXT
);

CREATE TABLE registrations (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES events (id),
    user_id UUID NOT NULL REFERENCES users (id),
    ticket_type_id UUID NOT NULL REFERENCES ticket_types (id),
    status VARCHAR(255) NOT NULL,
    quantity INTEGER NOT NULL,
    total_price NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    checked_in_at TIMESTAMPTZ
);

CREATE TABLE tickets (
    id UUID PRIMARY KEY,
    ticket_type_id UUID NOT NULL REFERENCES ticket_types (id),
    registration_id UUID NOT NULL REFERENCES registrations (id),
    event_id UUID NOT NULL REFERENCES events (id),
    owner_user_id UUID NOT NULL REFERENCES users (id),
    status VARCHAR(255) NOT NULL,
    qr_code VARCHAR(255) NOT NULL UNIQUE,
    seat_label VARCHAR(255),
    issued_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ
);

CREATE TABLE payment_intents (
    id UUID PRIMARY KEY,
    registration_id UUID NOT NULL REFERENCES registrations (id),
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(255) NOT NULL,
    client_secret VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE refund_requests (
    id UUID PRIMARY KEY,
    registration_id UUID NOT NULL REFERENCES registrations (id),
    user_id UUID NOT NULL REFERENCES users (id),
    event_id UUID NOT NULL REFERENCES events (id),
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(255) NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ,
    admin_note TEXT
);

CREATE TABLE audit_log_entries (
    id UUID PRIMARY KEY,
    actor_user_id UUID NOT NULL REFERENCES users (id),
    actor_name VARCHAR(255) NOT NULL,
    action VARCHAR(255) NOT NULL,
    target_type VARCHAR(255) NOT NULL,
    target_id VARCHAR(255) NOT NULL,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);
CREATE INDEX idx_password_reset_tokens_user_id ON password_reset_tokens (user_id);
CREATE INDEX idx_password_reset_tokens_expires_at ON password_reset_tokens (expires_at);
CREATE INDEX idx_events_category_id ON events (category_id);
CREATE INDEX idx_events_venue_id ON events (venue_id);
CREATE INDEX idx_events_organizer_id ON events (organizer_id);
CREATE INDEX idx_events_status ON events (status);
CREATE INDEX idx_events_visibility ON events (visibility);
CREATE INDEX idx_events_start_at ON events (start_at);
CREATE INDEX idx_events_city ON events (city);
CREATE INDEX idx_ticket_types_event_id ON ticket_types (event_id);
CREATE INDEX idx_registrations_event_id ON registrations (event_id);
CREATE INDEX idx_registrations_user_id ON registrations (user_id);
CREATE INDEX idx_registrations_ticket_type_id ON registrations (ticket_type_id);
CREATE INDEX idx_registrations_status ON registrations (status);
CREATE INDEX idx_registrations_created_at ON registrations (created_at);
CREATE INDEX idx_tickets_ticket_type_id ON tickets (ticket_type_id);
CREATE INDEX idx_tickets_registration_id ON tickets (registration_id);
CREATE INDEX idx_tickets_event_id ON tickets (event_id);
CREATE INDEX idx_tickets_owner_user_id ON tickets (owner_user_id);
CREATE INDEX idx_tickets_status ON tickets (status);
CREATE INDEX idx_payment_intents_registration_id ON payment_intents (registration_id);
CREATE INDEX idx_payment_intents_status ON payment_intents (status);
CREATE INDEX idx_payment_intents_created_at ON payment_intents (created_at);
CREATE INDEX idx_refund_requests_registration_id ON refund_requests (registration_id);
CREATE INDEX idx_refund_requests_user_id ON refund_requests (user_id);
CREATE INDEX idx_refund_requests_event_id ON refund_requests (event_id);
CREATE INDEX idx_refund_requests_status ON refund_requests (status);
CREATE INDEX idx_refund_requests_requested_at ON refund_requests (requested_at);
CREATE INDEX idx_audit_log_entries_actor_user_id ON audit_log_entries (actor_user_id);
CREATE INDEX idx_audit_log_entries_target_type_target_id ON audit_log_entries (target_type, target_id);
CREATE INDEX idx_audit_log_entries_created_at ON audit_log_entries (created_at);
