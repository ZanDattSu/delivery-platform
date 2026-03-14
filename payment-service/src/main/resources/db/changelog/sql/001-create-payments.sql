CREATE TYPE payment_status AS ENUM ('PAYMENT_SUCCEEDED', 'PAYMENT_FAILED', 'REFUNDED');

CREATE TYPE payment_method AS ENUM ('CARD', 'QR', 'SPLIT');

CREATE TABLE IF NOT EXISTS payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE,
    amount NUMERIC(19,2) CHECK (amount >= 0),
    payment_status payment_status NOT NULL,
    payment_method payment_method NOT NULL
);
