-- =========================================================
--  Commandes
-- =========================================================
CREATE TABLE order_status
(
    order_status_id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name            varchar(50) NOT NULL UNIQUE
);

INSERT INTO order_status (name) VALUES
('PAID'),
('IN_PROGRESS'),
('READY'),
('COLLECTED'),
('EXPIRED');

-- "order" est un mot réservé en SQL
CREATE TABLE orders
(
    order_id        uuid PRIMARY KEY        DEFAULT gen_random_uuid(),
    client_id       uuid           NOT NULL, -- client du service users (autre base : pas de FK)
    shop_id         uuid           NOT NULL, -- commerce du service catalogue (autre base : pas de FK)
    order_status_id uuid           NOT NULL REFERENCES order_status (order_status_id),
    created_at      timestamptz    NOT NULL DEFAULT now(),
    ready_at        timestamptz,
    pickup_deadline timestamptz,
    total_price     numeric(10, 2) NOT NULL CHECK (total_price >= 0),
    qr_token        varchar(255)   NOT NULL UNIQUE,
    pickup_code     varchar(20)    NOT NULL,
    collected_at    timestamptz
);

CREATE TABLE order_line
(
    order_line_id uuid PRIMARY KEY        DEFAULT gen_random_uuid(),
    order_id      uuid           NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    product_id    uuid           NOT NULL, -- produit du service catalogue (autre base : pas de FK)
    product_name  varchar(150)   NOT NULL,
    quantity      integer        NOT NULL CHECK (quantity > 0),
    payment_mode  varchar(20)    NOT NULL
        CONSTRAINT chk_order_line_payment_mode CHECK (payment_mode IN ('CB', 'POINTS')),
    unit_price    numeric(10, 2) NOT NULL CHECK (unit_price >= 0),
    unit_points   integer CHECK (unit_points >= 0) -- NULL : non achetable en points
);

-- =========================================================
--  Portefeuille
-- =========================================================
CREATE TABLE wallet
(
    wallet_id uuid PRIMARY KEY        DEFAULT gen_random_uuid(),
    client_id uuid           NOT NULL UNIQUE,
    balance   numeric(10, 2) NOT NULL DEFAULT 0 CHECK (balance BETWEEN 0 AND 200) -- plafond de 200 €
);

CREATE TABLE transaction_type
(
    transaction_type_id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name                varchar(50) NOT NULL UNIQUE
);

INSERT INTO transaction_type (name) VALUES
('MONEY'),
('POINTS');

CREATE TABLE transaction
(
    transaction_id      uuid PRIMARY KEY        DEFAULT gen_random_uuid(),
    transaction_type_id uuid           NOT NULL REFERENCES transaction_type (transaction_type_id),
    wallet_id           uuid REFERENCES wallet (wallet_id),
    order_id            uuid           NOT NULL REFERENCES orders (order_id),
    date_transaction    timestamptz    NOT NULL DEFAULT now(),
    client_id           uuid           NOT NULL,
    shop_id             uuid           NOT NULL,
    amount             numeric(10, 2) NOT NULL
);
