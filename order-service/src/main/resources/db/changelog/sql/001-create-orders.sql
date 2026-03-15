CREATE TYPE order_status AS ENUM (
    'PENDING_PAYMENT',
    'PAID',
    'PAYMENT_FAILED',
    'DELIVERY_ASSIGNED',
    'DELIVERED'
);

CREATE TABLE IF NOT EXISTS orders
(
    id           UUID PRIMARY KEY,
    customer_id  UUID,
    address      VARCHAR(255),
    total_amount NUMERIC(19, 2),
    courier_name VARCHAR(255),
    order_status order_status NOT NULL,
    eta_minutes  INTEGER
);