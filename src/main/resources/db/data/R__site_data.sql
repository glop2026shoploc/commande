-- =========================================================
--  Contenu du site — chargé dans TOUS les environnements (dev, Docker, serveur)
--  (spring.flyway.locations dans application.yml).
--  Les commandes et portefeuilles de test vont dans db/testdata (profil "local" uniquement).
-- =========================================================

-- Jean Dupont (client_id 1601, voir users/db/data) : 30 € dans son portefeuille au départ.
-- ON CONFLICT DO NOTHING : le solde n'est fixé qu'à la création, ses achats et recharges sont conservés.
INSERT INTO wallet (wallet_id, client_id, balance)
VALUES ('00000000-0000-0000-0000-000000001921', '00000000-0000-0000-0000-000000001601', 30.00)
ON CONFLICT DO NOTHING;
