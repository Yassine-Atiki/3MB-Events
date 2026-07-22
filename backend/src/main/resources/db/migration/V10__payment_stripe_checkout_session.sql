ALTER TABLE payment_intents
    ADD COLUMN IF NOT EXISTS stripe_checkout_session_id VARCHAR(255);

CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_intents_stripe_checkout_session_id
    ON payment_intents (stripe_checkout_session_id)
    WHERE stripe_checkout_session_id IS NOT NULL;
