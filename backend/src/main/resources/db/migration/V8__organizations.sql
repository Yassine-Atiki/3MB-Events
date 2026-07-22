-- Pass 6: Organization entity + user.organization_id tenant scoping.

CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE users
    ADD COLUMN organization_id UUID REFERENCES organizations (id);

-- Migrate distinct non-empty organization text values into organizations, then link users.
INSERT INTO organizations (id, name, slug, created_at)
SELECT gen_random_uuid(),
       trimmed.name,
       LOWER(REGEXP_REPLACE(REGEXP_REPLACE(trimmed.name, '[^a-zA-Z0-9]+', '-', 'g'), '(^-|-$)', '', 'g'))
           || '-' || SUBSTRING(REPLACE(gen_random_uuid()::text, '-', '') FROM 1 FOR 8),
       NOW()
FROM (
    SELECT DISTINCT TRIM(organization) AS name
    FROM users
    WHERE organization IS NOT NULL AND TRIM(organization) <> ''
) AS trimmed;

UPDATE users u
SET organization_id = o.id
FROM organizations o
WHERE u.organization IS NOT NULL
  AND TRIM(u.organization) <> ''
  AND o.name = TRIM(u.organization);

CREATE INDEX idx_users_organization_id ON users (organization_id);

-- Keep users.organization as denormalized display cache (synced from org name).
UPDATE users u
SET organization = o.name
FROM organizations o
WHERE u.organization_id = o.id;
