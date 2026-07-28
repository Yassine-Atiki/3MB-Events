-- Remove refund management (feature discontinued).

UPDATE registrations SET status = 'CANCELLED' WHERE status = 'REFUNDED';
UPDATE tickets SET status = 'CANCELLED' WHERE status = 'REFUNDED';

DROP TABLE IF EXISTS refund_requests CASCADE;
