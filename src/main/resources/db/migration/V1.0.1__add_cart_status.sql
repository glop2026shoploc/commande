-- =========================================================
--  Panier (US-305)
--  Le panier est une commande au statut CART : elle évolue en base
--  à chaque ajout / retrait, puis passera au statut PAID au paiement.
-- =========================================================

-- Identifiant fixe : il sert dans l'index partiel ci-dessous
INSERT INTO order_status (order_status_id, name)
VALUES ('00000000-0000-0000-0000-00000000ca27', 'CART');

-- Le QR code et le code de retrait ne sont générés qu'au paiement
ALTER TABLE orders ALTER COLUMN qr_token DROP NOT NULL;
ALTER TABLE orders ALTER COLUMN pickup_code DROP NOT NULL;

-- Un client n'a qu'un seul panier (donc un seul commerçant) à la fois
CREATE UNIQUE INDEX uq_orders_one_cart_per_client
    ON orders (client_id)
    WHERE order_status_id = '00000000-0000-0000-0000-00000000ca27';

-- Une ligne par produit dans une commande (la quantité porte le nombre d'articles)
ALTER TABLE order_line
    ADD CONSTRAINT uq_order_line_order_product UNIQUE (order_id, product_id);
