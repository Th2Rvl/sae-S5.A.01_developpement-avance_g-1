-- V4__jeu_de_donnees_demonstration.sql
-- =====================================================================
-- Jeu de données de démonstration : un atelier « vivant » pour l'interface Atelier
-- (tableau de bord, commandes, boucles de livraison).
-- ---------------------------------------------------------------------
-- Les dates sont calculées par rapport au jour où la migration est appliquée :
--   @aujourdhui : tournée du jour EN_COURS (boucle de la maquette A9, 3 arrêts passés sur 7)
--   @jeudi      : prochaine livraison (jeudi suivant, ou ce jour si c'est un jeudi),
--                 5 commandes en préparation (CMD-0191 à CMD-0195)
--   @jeudi + 7  : 3 commandes à venir (CMD-0196 à CMD-0198)
--   @jeudi - 7, - 14, - 21 : 3 tournées TERMINEE (CMD-0160 à CMD-0178)
-- Une migration n'est appliquée qu'une fois : les jours suivants, la tournée « du jour »
-- devient une tournée passée (réinitialiser la base locale pour repartir d'aujourd'hui).
--
-- Livreurs de démonstration : lmartin et sroques, mot de passe « livreur ».
-- Identifiants explicites : les tables métier sont vides après V1 à V3.
-- =====================================================================

SET @aujourdhui = CURDATE();
SET @jeudi = DATE_ADD(@aujourdhui, INTERVAL MOD(3 - WEEKDAY(@aujourdhui) + 7, 7) DAY);  -- WEEKDAY : lundi = 0, jeudi = 3

-- ---------------------------------------------------------------- Référentiel
INSERT INTO UTILISATEUR (login, mot_de_passe, nom, prenom, role) VALUES
    ('lmartin', '$2a$10$3ZiAyh6PLLqKnm9PkqFxKuMkLBc5MsYqhHrUYrLeHzRT5EbEmMkC.', 'Martin', 'Lucas', 'LIVREUR'),
    ('sroques', '$2a$10$3ZiAyh6PLLqKnm9PkqFxKuMkLBc5MsYqhHrUYrLeHzRT5EbEmMkC.', 'Roques', 'Sarah', 'LIVREUR');

INSERT INTO ATELIER (id_atelier, nom_atelier, adresse, latitude, longitude) VALUES
    (1, 'Atelier T.G.V', '3 rue des Artisans, 12000 Rodez', 44.3422, 2.5537);

INSERT INTO CAMION (id_camion, immatriculation, capacite_max_poids, capacite_max_nb_colis) VALUES
    (1, 'GA-412-TV', 1500.0, 8),
    (2, 'FZ-208-RD', 1200.0, 8);

INSERT INTO CLIENT (id_client, nom_client, telephone, email, adresse_numero_voie, adresse_code_postal, adresse_ville, latitude, longitude) VALUES
    (1, 'Ateliers du Lévézou', '05 65 61 20 14', 'contact@ateliers-levezou.fr', '2 route de Millau', '12450', 'Flavin', 44.288, 2.604),
    (2, 'Bâti-Rouergue', '05 65 42 33 07', 'accueil@bati-rouergue.fr', '45 avenue de Rodez', '12510', 'Olemps', 44.344, 2.531),
    (3, 'Chaudronnerie Puech', '05 65 48 71 92', NULL, '8 ZA du Causse', '12340', 'Bozouls', 44.471, 2.722),
    (4, 'Garage Fabre PL', '05 65 74 12 58', 'atelier@garage-fabre.fr', '17 route d’Espalion', '12740', 'Sébazac-Concourès', 44.4053, 2.603),
    (5, 'Hydro Aveyron', '05 65 68 90 31', 'contact@hydro-aveyron.fr', '14 rue de Cantaranne', '12000', 'Rodez', 44.351, 2.5745),
    (6, 'Menuiserie Andrieu', '05 65 69 05 66', NULL, '4 avenue du Ségala', '12160', 'Baraqueville', 44.277, 2.433),
    (7, 'Métallerie Causse', '05 65 77 44 20', 'metallerie.causse@orange.fr', '12 rue des Forges', '12850', 'Onet-le-Château', 44.366, 2.5938),
    (8, 'Scierie Marty', '05 65 42 18 90', 'contact@scierie-marty.fr', 'Lieu-dit La Roque', '12510', 'Druelle', 44.364, 2.501),
    (9, 'SARL Vabre Agri', '05 65 71 38 49', NULL, '6 ZA de Bel Air', '12450', 'Luc-la-Primaube', 44.312, 2.535);

INSERT INTO PIECE_CATALOGUE (id_piece_catalogue, reference, designation, poids, actif) VALUES
    (1, 'CAT-101', 'Platine de fixation', 18, TRUE),
    (2, 'CAT-102', 'Platine acier 600 × 400', 28, TRUE),
    (3, 'CAT-103', 'Lot de visserie M16', 6, TRUE),
    (4, 'CAT-104', 'Garde-corps 2,5 m', 42, TRUE),
    (5, 'CAT-105', 'Équerre renforcée 200 mm', 4.5, TRUE),
    (6, 'CAT-106', 'Couvercle de cuve Ø 800', 35, TRUE),
    (7, 'CAT-107', 'Timon de remorque', 48, TRUE),
    (8, 'CAT-108', 'Support de palier', 22, TRUE),
    (9, 'CAT-109', 'Grille de protection 1 × 2 m', 31, TRUE);

-- ---------------------------------------------------------------- Commandes
INSERT INTO COMMANDE (id_commande, id_client, date_saisie, date_prevue, etat) VALUES
    (160, 9, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -21 DAY), 'LIVREE'),
    (161, 1, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -21 DAY), 'LIVREE'),
    (162, 5, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -21 DAY), 'LIVREE'),
    (163, 3, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -21 DAY), 'LIVREE'),
    (164, 4, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -21 DAY), 'LIVREE'),
    (165, 3, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (166, 4, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (167, 7, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (168, 5, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (169, 2, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (170, 8, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (171, 1, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (172, 9, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -14 DAY), 'LIVREE'),
    (173, 6, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -7 DAY), 'LIVREE'),
    (174, 8, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -7 DAY), 'LIVREE'),
    (175, 2, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -7 DAY), 'LIVREE'),
    (176, 5, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -7 DAY), 'LIVREE'),
    (177, 7, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -7 DAY), 'LIVREE'),
    (178, 4, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL -7 DAY), 'LIVREE'),
    (180, 4, TIMESTAMP(LEAST(DATE_ADD(@aujourdhui, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @aujourdhui, 'LIVREE'),
    (181, 7, TIMESTAMP(LEAST(DATE_ADD(@aujourdhui, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @aujourdhui, 'PARTIELLEMENT_LIVREE'),
    (182, 5, TIMESTAMP(LEAST(DATE_ADD(@aujourdhui, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @aujourdhui, 'LIVREE'),
    (183, 2, TIMESTAMP(LEAST(DATE_ADD(@aujourdhui, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @aujourdhui, 'EN_COURS_LIVRAISON'),
    (184, 8, TIMESTAMP(LEAST(DATE_ADD(@aujourdhui, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @aujourdhui, 'EN_COURS_LIVRAISON'),
    (185, 1, TIMESTAMP(LEAST(DATE_ADD(@aujourdhui, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @aujourdhui, 'EN_COURS_LIVRAISON'),
    (186, 9, TIMESTAMP(LEAST(DATE_ADD(@aujourdhui, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @aujourdhui, 'EN_COURS_LIVRAISON'),
    (191, 2, TIMESTAMP(LEAST(DATE_ADD(@jeudi, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @jeudi, 'EN_FABRICATION'),
    (192, 3, TIMESTAMP(LEAST(DATE_ADD(@jeudi, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @jeudi, 'EN_FABRICATION'),
    (193, 9, TIMESTAMP(LEAST(DATE_ADD(@jeudi, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @jeudi, 'PRETE_A_LIVRER'),
    (194, 1, TIMESTAMP(LEAST(DATE_ADD(@jeudi, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @jeudi, 'EN_FABRICATION'),
    (195, 6, TIMESTAMP(LEAST(DATE_ADD(@jeudi, INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), @jeudi, 'PRETE_A_LIVRER'),
    (196, 5, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL 7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL 7 DAY), 'EN_FABRICATION'),
    (197, 8, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL 7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL 7 DAY), 'EN_FABRICATION'),
    (198, 7, TIMESTAMP(LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL 7 DAY), INTERVAL -10 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY)), '10:15:00'), DATE_ADD(@jeudi, INTERVAL 7 DAY), 'EN_FABRICATION');

-- ---------------------------------------------------------------- Tournées et boucles
INSERT INTO TOURNEE (id_tournee, id_livreur, id_camion, id_atelier_depart, date_tournee, statut, algorithme, temps_calcul_ms, distance_km) VALUES
    (1, (SELECT id_utilisateur FROM UTILISATEUR WHERE login = 'lmartin'), 1, 1, DATE_ADD(@jeudi, INTERVAL -21 DAY), 'TERMINEE', 'MANUEL', NULL, 58.2),
    (2, (SELECT id_utilisateur FROM UTILISATEUR WHERE login = 'sroques'), 2, 1, DATE_ADD(@jeudi, INTERVAL -14 DAY), 'TERMINEE', 'EXACT_MAISON', 1840, 81.3),
    (3, (SELECT id_utilisateur FROM UTILISATEUR WHERE login = 'lmartin'), 1, 1, DATE_ADD(@jeudi, INTERVAL -7 DAY), 'TERMINEE', 'EXACT_BIBLIOTHEQUE', 96, 64.8),
    (4, (SELECT id_utilisateur FROM UTILISATEUR WHERE login = 'lmartin'), 1, 1, @aujourdhui, 'EN_COURS', 'APPROCHE', 412, 72.1);

INSERT INTO ETAPE (id_etape, id_tournee, ordre, type_etape, id_client, id_atelier, heure_passage) VALUES
    (1, 1, 1, 'CLIENT', 9, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '08:30:00')),
    (2, 1, 2, 'CLIENT', 1, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '08:54:00')),
    (3, 1, 3, 'CLIENT', 5, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '09:18:00')),
    (4, 1, 4, 'CLIENT', 3, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '09:42:00')),
    (5, 1, 5, 'CLIENT', 4, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '10:06:00')),
    (6, 1, 6, 'ATELIER', NULL, 1, NULL),
    (7, 2, 1, 'CLIENT', 3, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '08:30:00')),
    (8, 2, 2, 'CLIENT', 4, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '08:54:00')),
    (9, 2, 3, 'CLIENT', 7, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '09:18:00')),
    (10, 2, 4, 'CLIENT', 5, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '09:42:00')),
    (11, 2, 5, 'CLIENT', 2, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '10:06:00')),
    (12, 2, 6, 'CLIENT', 8, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '10:30:00')),
    (13, 2, 7, 'CLIENT', 1, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '10:54:00')),
    (14, 2, 8, 'CLIENT', 9, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '11:18:00')),
    (15, 2, 9, 'ATELIER', NULL, 1, NULL),
    (16, 3, 1, 'CLIENT', 6, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '08:30:00')),
    (17, 3, 2, 'CLIENT', 8, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '08:54:00')),
    (18, 3, 3, 'CLIENT', 2, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '09:18:00')),
    (19, 3, 4, 'CLIENT', 5, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '09:42:00')),
    (20, 3, 5, 'CLIENT', 7, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '10:06:00')),
    (21, 3, 6, 'CLIENT', 4, NULL, TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '10:30:00')),
    (22, 3, 7, 'ATELIER', NULL, 1, NULL),
    (23, 4, 1, 'CLIENT', 4, NULL, TIMESTAMP(@aujourdhui, '08:40:00')),
    (24, 4, 2, 'CLIENT', 7, NULL, TIMESTAMP(@aujourdhui, '09:05:00')),
    (25, 4, 3, 'CLIENT', 5, NULL, TIMESTAMP(@aujourdhui, '09:30:00')),
    (26, 4, 4, 'CLIENT', 2, NULL, NULL),
    (27, 4, 5, 'CLIENT', 8, NULL, NULL),
    (28, 4, 6, 'CLIENT', 1, NULL, NULL),
    (29, 4, 7, 'CLIENT', 9, NULL, NULL),
    (30, 4, 8, 'ATELIER', NULL, 1, NULL);

-- ---------------------------------------------------------------- Colis (bons de livraison) puis exemplaires
INSERT INTO COLIS (id_colis, id_commande, id_tournee, id_etape, ordre_chargement, statut_livraison, date_bon, bon_synchronise) VALUES
    (1, 160, 1, 1, 5, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '08:30:00'), INTERVAL 1 MINUTE), TRUE),
    (2, 161, 1, 2, 4, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '08:54:00'), INTERVAL 1 MINUTE), TRUE),
    (3, 162, 1, 3, 3, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '09:18:00'), INTERVAL 1 MINUTE), TRUE),
    (4, 163, 1, 4, 2, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '09:42:00'), INTERVAL 1 MINUTE), TRUE),
    (5, 164, 1, 5, 1, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -21 DAY), '10:06:00'), INTERVAL 1 MINUTE), TRUE),
    (6, 165, 2, 7, 8, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '08:30:00'), INTERVAL 1 MINUTE), TRUE),
    (7, 166, 2, 8, 7, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '08:54:00'), INTERVAL 1 MINUTE), TRUE),
    (8, 167, 2, 9, 6, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '09:18:00'), INTERVAL 1 MINUTE), TRUE),
    (9, 168, 2, 10, 5, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '09:42:00'), INTERVAL 1 MINUTE), TRUE),
    (10, 169, 2, 11, 4, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '10:06:00'), INTERVAL 1 MINUTE), TRUE),
    (11, 170, 2, 12, 3, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '10:30:00'), INTERVAL 1 MINUTE), TRUE),
    (12, 171, 2, 13, 2, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '10:54:00'), INTERVAL 1 MINUTE), TRUE),
    (13, 172, 2, 14, 1, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -14 DAY), '11:18:00'), INTERVAL 1 MINUTE), TRUE),
    (14, 173, 3, 16, 6, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '08:30:00'), INTERVAL 1 MINUTE), TRUE),
    (15, 174, 3, 17, 5, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '08:54:00'), INTERVAL 1 MINUTE), TRUE),
    (16, 175, 3, 18, 4, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '09:18:00'), INTERVAL 1 MINUTE), TRUE),
    (17, 176, 3, 19, 3, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '09:42:00'), INTERVAL 1 MINUTE), TRUE),
    (18, 177, 3, 20, 2, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '10:06:00'), INTERVAL 1 MINUTE), TRUE),
    (19, 178, 3, 21, 1, 'LIVRE', DATE_ADD(TIMESTAMP(DATE_ADD(@jeudi, INTERVAL -7 DAY), '10:30:00'), INTERVAL 1 MINUTE), TRUE),
    (20, 180, 4, 23, 8, 'LIVRE', DATE_ADD(TIMESTAMP(@aujourdhui, '08:40:00'), INTERVAL 1 MINUTE), TRUE),
    (21, 181, 4, 24, 7, 'LIVRE', DATE_ADD(TIMESTAMP(@aujourdhui, '09:05:00'), INTERVAL 1 MINUTE), TRUE),
    (22, 181, 4, 24, 6, 'REFUSE', DATE_ADD(TIMESTAMP(@aujourdhui, '09:05:00'), INTERVAL 2 MINUTE), TRUE),
    (23, 182, 4, 25, 5, 'LIVRE', DATE_ADD(TIMESTAMP(@aujourdhui, '09:30:00'), INTERVAL 1 MINUTE), TRUE),
    (24, 183, 4, 26, 4, 'A_LIVRER', NULL, FALSE),
    (25, 184, 4, 27, 3, 'A_LIVRER', NULL, FALSE),
    (26, 185, 4, 28, 2, 'A_LIVRER', NULL, FALSE),
    (27, 186, 4, 29, 1, 'A_LIVRER', NULL, FALSE);

INSERT INTO EXEMPLAIRE (id_exemplaire, id_commande, id_piece_catalogue, id_colis, etat, date_fabrication) VALUES
    (1, 160, 1, 1, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (2, 161, 3, 2, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (3, 162, 8, 3, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (4, 163, 6, 4, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (5, 164, 2, 5, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -21 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (6, 165, 4, 6, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (7, 166, 8, 7, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (8, 167, 5, 8, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (9, 168, 3, 9, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (10, 169, 9, 10, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (11, 170, 1, 11, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (12, 171, 2, 12, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (13, 172, 7, 13, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -14 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (14, 173, 7, 14, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (15, 174, 9, 15, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (16, 175, 1, 16, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (17, 176, 6, 17, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (18, 177, 3, 18, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (19, 178, 5, 19, 'LIVREE', LEAST(DATE_ADD(DATE_ADD(@jeudi, INTERVAL -7 DAY), INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (20, 180, 8, 20, 'LIVREE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (21, 181, 2, 21, 'LIVREE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (22, 181, 3, 22, 'NON_LIVREE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (23, 182, 6, 23, 'LIVREE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (24, 183, 9, 24, 'FABRIQUEE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (25, 183, 5, 24, 'FABRIQUEE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (26, 183, 5, 24, 'FABRIQUEE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (27, 184, 8, 25, 'FABRIQUEE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (28, 185, 1, 26, 'FABRIQUEE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (29, 185, 3, 26, 'FABRIQUEE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (30, 186, 7, 27, 'FABRIQUEE', LEAST(DATE_ADD(@aujourdhui, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (31, 191, 2, NULL, 'FABRIQUEE', LEAST(DATE_ADD(@jeudi, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (32, 191, 5, NULL, 'A_FAIRE', NULL),
    (33, 191, 5, NULL, 'EN_FABRICATION', NULL),
    (34, 192, 4, NULL, 'A_FAIRE', NULL),
    (35, 192, 6, NULL, 'A_FAIRE', NULL),
    (36, 193, 1, NULL, 'FABRIQUEE', LEAST(DATE_ADD(@jeudi, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (37, 193, 3, NULL, 'FABRIQUEE', LEAST(DATE_ADD(@jeudi, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (38, 194, 9, NULL, 'FABRIQUEE', LEAST(DATE_ADD(@jeudi, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (39, 194, 8, NULL, 'FABRIQUEE', LEAST(DATE_ADD(@jeudi, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (40, 194, 2, NULL, 'EN_FABRICATION', NULL),
    (41, 194, 3, NULL, 'A_FAIRE', NULL),
    (42, 195, 7, NULL, 'FABRIQUEE', LEAST(DATE_ADD(@jeudi, INTERVAL -3 DAY), DATE_SUB(@aujourdhui, INTERVAL 1 DAY))),
    (43, 196, 4, NULL, 'A_FAIRE', NULL),
    (44, 196, 1, NULL, 'A_FAIRE', NULL),
    (45, 197, 9, NULL, 'EN_FABRICATION', NULL),
    (46, 198, 5, NULL, 'A_FAIRE', NULL),
    (47, 198, 5, NULL, 'A_FAIRE', NULL),
    (48, 198, 5, NULL, 'A_FAIRE', NULL);
