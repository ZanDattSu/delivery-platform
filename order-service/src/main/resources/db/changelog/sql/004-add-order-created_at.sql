ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE INDEX IF NOT EXISTS idx_orders_customer_id_created_at
    ON orders(customer_id, created_at DESC);