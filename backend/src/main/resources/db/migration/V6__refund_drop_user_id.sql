-- Pass 3: refunds no longer tied to a User account (organizer-initiated).

DELETE FROM refund_requests;

ALTER TABLE refund_requests DROP CONSTRAINT IF EXISTS refund_requests_user_id_fkey;
DROP INDEX IF EXISTS idx_refund_requests_user_id;
ALTER TABLE refund_requests DROP COLUMN IF EXISTS user_id;
