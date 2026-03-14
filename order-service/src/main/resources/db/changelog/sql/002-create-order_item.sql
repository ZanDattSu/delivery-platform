CREATE TABLE IF NOT EXISTS order_item
(
    id                UUID PRIMARY KEY,
    order_id          UUID REFERENCES orders (id) ON DELETE CASCADE,
    item_id           UUID,
    quantity          INTEGER,
    item_name         VARCHAR(255),
    price_at_purchase NUMERIC(19, 2)
);

CREATE INDEX IF NOT EXISTS idx_order_item_order_id ON order_item (order_id);