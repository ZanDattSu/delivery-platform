CREATE TABLE deliveries
(
    id           UUID PRIMARY KEY,
    order_id     UUID         NOT NULL UNIQUE,
    courier_name VARCHAR(255) NOT NULL,
    eta_minutes  INTEGER      NOT NULL
);
