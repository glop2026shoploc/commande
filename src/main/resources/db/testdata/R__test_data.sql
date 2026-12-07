-- =========================================================
--  Données de test
-- =========================================================
--  Commandes de Julie (client@lille.fr) chez Meert, une par statut.
--  client_id = 00000000-...-0601 (claim "clientId" du JWT, ≠ user_id 0501)

-- Script rejoué à chaque modification : on repart de zéro (les lignes partent en cascade)
DELETE FROM orders
WHERE order_id BETWEEN '00000000-0000-0000-0000-000000000901' AND '00000000-0000-0000-0000-000000000999';

INSERT INTO orders (order_id, client_id, shop_id, order_status_id, ready_at, pickup_deadline, collected_at,
                    total_price, qr_token, pickup_code)
VALUES ('00000000-0000-0000-0000-000000000901', '00000000-0000-0000-0000-000000000601', '00000000-0000-0000-0000-000000000411',
        (SELECT order_status_id FROM order_status WHERE name = 'PAID'),
        NULL, NULL, NULL, 6.40, 'qr-test-0901', '418203'),
       ('00000000-0000-0000-0000-000000000902', '00000000-0000-0000-0000-000000000601', '00000000-0000-0000-0000-000000000411',
        (SELECT order_status_id FROM order_status WHERE name = 'IN_PROGRESS'),
        NULL, NULL, NULL, 5.50, 'qr-test-0902', '730561'),
       ('00000000-0000-0000-0000-000000000903', '00000000-0000-0000-0000-000000000601', '00000000-0000-0000-0000-000000000411',
        (SELECT order_status_id FROM order_status WHERE name = 'READY'),
        now(), now() + interval '2 days', NULL, 18.50, 'qr-test-0903', '562917'),
       ('00000000-0000-0000-0000-000000000904', '00000000-0000-0000-0000-000000000601', '00000000-0000-0000-0000-000000000411',
        (SELECT order_status_id FROM order_status WHERE name = 'COLLECTED'),
        now(), now() + interval '2 days', now(), 4.80, 'qr-test-0904', '617342')
ON CONFLICT DO NOTHING;

INSERT INTO order_line (order_line_id, order_id, product_id, product_name, quantity, payment_mode, unit_price, unit_points)
VALUES ('00000000-0000-0000-0000-000000000911', '00000000-0000-0000-0000-000000000901', '00000000-0000-0000-0000-000000000501', 'Gaufre fourrée à la vanille de Madagascar', 2, 'CB', 3.20, 30),
       ('00000000-0000-0000-0000-000000000912', '00000000-0000-0000-0000-000000000902', '00000000-0000-0000-0000-000000000507', 'Chocolat chaud à l''ancienne', 1, 'CB', 5.50, 50),
       ('00000000-0000-0000-0000-000000000913', '00000000-0000-0000-0000-000000000903', '00000000-0000-0000-0000-000000000502', 'Coffret de 6 gaufres vanille', 1, 'CB', 18.50, 180),
       ('00000000-0000-0000-0000-000000000914', '00000000-0000-0000-0000-000000000904', '00000000-0000-0000-0000-000000000504', 'Merveilleux au chocolat', 1, 'CB', 4.80, 45)
ON CONFLICT DO NOTHING;
