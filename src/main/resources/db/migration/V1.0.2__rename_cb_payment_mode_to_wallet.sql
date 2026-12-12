-- =========================================================
--  Paiement (US-306)
--  Une commande se paie avec le portefeuille ou les points de fidélité :
--  le mode "CB" devient "WALLET" (la carte bancaire ne sert qu'à recharger le portefeuille).
-- =========================================================

ALTER TABLE order_line DROP CONSTRAINT chk_order_line_payment_mode;

UPDATE order_line SET payment_mode = 'WALLET' WHERE payment_mode = 'CB';

ALTER TABLE order_line
    ADD CONSTRAINT chk_order_line_payment_mode CHECK (payment_mode IN ('WALLET', 'POINTS'));
