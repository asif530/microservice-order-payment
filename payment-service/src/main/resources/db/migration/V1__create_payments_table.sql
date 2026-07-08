CREATE TABLE payments (
    id                      UUID                        PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id                UUID,
    user_id                 UUID                        NOT NULL,
    amount                  NUMERIC(10, 2)              NOT NULL,
    currency                VARCHAR(3)                  NOT NULL DEFAULT 'USD',
    status                  VARCHAR(20)                 NOT NULL DEFAULT 'PENDING',
    vendor_transaction_id   VARCHAR(255)                UNIQUE,
    error_message           VARCHAR(500),
    last_four_digits        VARCHAR(4),
    card_holder_name        VARCHAR(255),
    created_at              TIMESTAMP WITH TIME ZONE    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP WITH TIME ZONE    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payments_order_id ON payments (order_id);
CREATE INDEX idx_payments_user_id  ON payments (user_id);
CREATE INDEX idx_payments_status   ON payments (status);
