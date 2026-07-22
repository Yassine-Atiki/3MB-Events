ALTER TABLE registrations
    ADD COLUMN IF NOT EXISTS source VARCHAR(20) NOT NULL DEFAULT 'PUBLIC';

UPDATE registrations SET source = 'PUBLIC' WHERE source IS NULL OR source = '';
