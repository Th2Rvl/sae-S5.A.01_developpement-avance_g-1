SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE EXEMPLAIRE;
TRUNCATE TABLE COLIS;
TRUNCATE TABLE ETAPE;
TRUNCATE TABLE TOURNEE;
TRUNCATE TABLE COMMANDE;
TRUNCATE TABLE PIECE_CATALOGUE;
TRUNCATE TABLE CLIENT;
TRUNCATE TABLE ATELIER;
TRUNCATE TABLE CAMION;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO UTILISATEUR (login, mot_de_passe, nom, prenom, role) VALUES
    ('jbompa_livreur',      '$2a$10$2CEaoGN.iJPEuN/4JruE.egRupEYt02gPMo8Kkr3frCaqlfjSAhEy', 'Bompa',       'Julien',    'LIVREUR');

INSERT INTO CAMION (id_camion, immatriculation, capacite_max_poids, capacite_max_nb_colis) VALUES
    (1, 'GH-418-TV', 500.00, 8),
    (2, 'FK-207-LR', 400.00, 8);

INSERT INTO ATELIER (id_atelier, nom_atelier, adresse, latitude, longitude) VALUES
    (1, 'Atelier T.G.V Saint-Priest', '12 rue de l''Industrie, 69800 Saint-Priest', 45.696000, 4.944000),
    (2, 'Atelier T.G.V Givors', '5 quai du Rhône, 69700 Givors', 45.590000, 4.769000);

INSERT INTO CLIENT (id_client, nom_client, adresse_livraison, latitude, longitude) VALUES
    (1, 'Mécanique Rhodanienne', '8 avenue Jean Jaurès, 69200 Vénissieux', 45.697500, 4.886700),
    (2, 'Hydro Tech Industrie', '21 rue Léon Blum, 69100 Villeurbanne', 45.771900, 4.890200),
    (3, 'Ateliers du Garon', '3 ZI des Ronzières, 69530 Brignais', 45.674000, 4.754000),
    (4, 'Chaudronnerie Ouest Lyonnais', '17 chemin de la Poterie, 69160 Tassin-la-Demi-Lune', 45.764000, 4.780000),
    (5, 'Métallerie Beaujolaise', '40 route de Frans, 69400 Villefranche-sur-Saône', 45.989000, 4.719000),
    (6, 'Agri Équipements Dombes', '9 rue du Carreau, 69330 Meyzieu', 45.767000, 5.003000),
    (7, 'Usinage Précis Viennois', '2 rue des Allobroges, 38200 Vienne', 45.525000, 4.874000),
    (8, 'Structures Acier Est', '60 avenue Henri Barbusse, 38300 Bourgoin-Jallieu', 45.586000, 5.274000),
    (9, 'Robotique Saône', '14 quai Pasteur, 69250 Neuville-sur-Saône', 45.876000, 4.841000),
    (10, 'Hydraulique du Pilat', '33 rue de la République, 42400 Saint-Chamond', 45.476000, 4.514000),
    (11, 'Nouvelle Forge d''Écully', '1 chemin du Moulin, 69130 Écully', 45.775000, 4.777000),   -- aucune commande
    (12, 'Tôlerie de Décines', '25 rue Paul Bert, 69150 Décines-Charpieu', NULL, NULL);   -- pas encore géocodé

INSERT INTO PIECE_CATALOGUE (id_piece_catalogue, reference, designation, poids, actif) VALUES
    (1, 'P-001', 'Bride acier DN200', 12.50, TRUE),
    (2, 'P-002', 'Arbre de transmission 1 m', 18.00, TRUE),
    (3, 'P-003', 'Carter de réducteur', 35.00, TRUE),
    (4, 'P-004', 'Plaque de base usinée', 50.00, TRUE),
    (5, 'P-005', 'Support moteur', 8.00, TRUE),
    (6, 'P-006', 'Rouleau de convoyeur 600 mm', 12.50, TRUE),
    (7, 'P-007', 'Couronne dentée Ø400', 24.00, TRUE),
    (8, 'P-008', 'Flasque de palier', 6.00, TRUE),
    (9, 'P-009', 'Châssis soudé petit modèle', 42.00, TRUE),
    (10, 'P-010', 'Entretoise usinée', 2.50, TRUE),
    (11, 'P-011', 'Bras de grue articulé', 45.00, TRUE),
    (12, 'P-012', 'Bride DN150 (ancien modèle)', 15.00, FALSE);

INSERT INTO COMMANDE (id_commande, id_client, date_saisie, date_prevue, etat) VALUES
    (1, 1, '2026-11-12 09:00:00', '2026-11-19', 'LIVREE'),
    (2, 2, '2026-11-12 09:00:00', '2026-11-19', 'LIVREE'),
    (3, 6, '2026-11-13 09:00:00', '2026-11-19', 'LIVREE'),
    (4, 3, '2026-11-19 09:00:00', '2026-11-26', 'LIVREE'),
    (5, 4, '2026-11-19 09:00:00', '2026-11-26', 'PARTIELLEMENT_LIVREE'),
    (6, 5, '2026-11-20 09:00:00', '2026-11-26', 'PARTIELLEMENT_LIVREE'),
    (7, 3, '2026-11-20 09:00:00', '2026-11-26', 'LIVREE'),
    (8, 6, '2026-11-23 09:00:00', '2026-11-26', 'EN_COURS_LIVRAISON'),
    (9, 7, '2026-11-12 09:00:00', '2026-11-19', 'EN_COURS_LIVRAISON'),
    (10, 8, '2026-11-24 09:00:00', '2026-11-26', 'EN_COURS_LIVRAISON'),
    (11, 9, '2026-11-24 09:00:00', '2026-11-26', 'EN_COURS_LIVRAISON'),
    (12, 10, '2026-11-25 09:00:00', '2026-11-26', 'EN_COURS_LIVRAISON'),
    (13, 2, '2026-11-25 09:00:00', '2026-11-26', 'EN_COURS_LIVRAISON'),
    (14, 1, '2026-11-24 09:00:00', '2026-11-26', 'EN_COURS_LIVRAISON'),
    (15, 4, '2026-11-25 09:00:00', '2026-11-26', 'EN_COURS_LIVRAISON'),
    (16, 5, '2026-11-05 09:00:00', '2026-11-12', 'PRETE_A_LIVRER'),
    (17, 7, '2026-11-25 09:00:00', '2026-11-26', 'PRETE_A_LIVRER'),
    (18, 10, '2026-11-26 09:00:00', '2026-12-03', 'EN_FABRICATION'),
    (19, 12, '2026-11-30 09:00:00', '2026-12-03', 'EN_FABRICATION'),
    (20, 6, '2026-11-27 09:00:00', '2026-12-03', 'EN_FABRICATION');

INSERT INTO TOURNEE (id_tournee, id_livreur, id_camion, id_atelier_depart, date_tournee, statut, algorithme, temps_calcul_ms, distance_km) VALUES
    (1, 3, 1, 1, '2026-11-19', 'TERMINEE', 'EXACT_MAISON', 412, 44.87),
    (2, 4, 1, 1, '2026-11-26', 'TERMINEE', 'APPROCHE', 38, 139.70),
    (3, 3, 1, 1, '2026-12-03', 'EN_PREPARATION', NULL, NULL, NULL),
    (4, 4, 2, 1, '2026-12-03', 'BOUCLE_VALIDEE', 'MANUEL', NULL, 40.45);

INSERT INTO ETAPE (id_etape, id_tournee, ordre, type_etape, id_client, id_atelier, heure_passage) VALUES
    (1, 1, 1, 'CLIENT', 2, NULL, '2026-11-19 08:34:00'),
    (2, 1, 2, 'CLIENT', 6, NULL, '2026-11-19 09:07:00'),
    (3, 1, 3, 'CLIENT', 1, NULL, '2026-11-19 09:44:00'),
    (4, 2, 1, 'CLIENT', 3, NULL, '2026-11-26 08:42:00'),
    (5, 2, 2, 'CLIENT', 4, NULL, '2026-11-26 09:17:00'),
    (6, 2, 3, 'CLIENT', 3, NULL, '2026-11-26 09:52:00'),
    (7, 2, 4, 'CLIENT', 5, NULL, '2026-11-26 11:04:00'),
    (8, 2, 5, 'ATELIER', NULL, 1, '2026-11-26 11:54:00'),   -- retour atelier
    (9, 4, 1, 'CLIENT', 1, NULL, NULL),
    (10, 4, 2, 'CLIENT', 4, NULL, NULL),
    (11, 4, 3, 'CLIENT', 1, NULL, NULL);

INSERT INTO COLIS (id_colis, id_commande, id_tournee, id_etape, ordre_chargement, statut_livraison, date_bon, bon_synchronise) VALUES
    (1, 1, 1, 3, 1, 'LIVRE', '2026-11-19 09:44:00', TRUE),   -- 43.00 kg
    (2, 2, 1, 1, 4, 'LIVRE', '2026-11-19 08:34:00', TRUE),   -- 18.00 kg
    (3, 2, 1, 1, 3, 'LIVRE', '2026-11-19 08:34:00', TRUE),   -- 20.50 kg
    (4, 3, 1, 2, 2, 'LIVRE', '2026-11-19 09:07:00', TRUE),   -- 24.00 kg
    (5, 4, 2, 6, 2, 'LIVRE', '2026-11-26 09:52:00', TRUE),   -- 45.00 kg
    (6, 4, 2, 4, 6, 'LIVRE', '2026-11-26 08:42:00', TRUE),   -- 12.00 kg
    (7, 5, 2, 5, 3, 'REFUSE', '2026-11-26 09:17:00', TRUE),   -- 42.00 kg
    (8, 5, 2, 5, 4, 'LIVRE', '2026-11-26 09:17:00', TRUE),   -- 12.50 kg
    (9, 6, 2, 7, 1, 'CLIENT_ABSENT', '2026-11-26 11:04:00', TRUE),   -- 50.00 kg
    (10, 7, 2, 4, 5, 'LIVRE', '2026-11-26 08:42:00', TRUE),   -- 12.50 kg
    (11, 8, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 24.00 kg
    (12, 8, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 14.00 kg
    (13, 9, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 35.00 kg
    (14, 10, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 25.00 kg
    (15, 11, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 12.50 kg
    (16, 11, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 18.00 kg
    (17, 12, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 42.00 kg
    (18, 13, 3, NULL, NULL, 'A_LIVRER', NULL, FALSE),   -- 12.50 kg
    (19, 14, 4, 11, 1, 'A_LIVRER', NULL, FALSE),   -- 50.00 kg
    (20, 14, 4, 9, 3, 'A_LIVRER', NULL, FALSE),   -- 5.00 kg
    (21, 15, 4, 10, 2, 'A_LIVRER', NULL, FALSE);   -- 8.00 kg

INSERT INTO EXEMPLAIRE (id_exemplaire, id_commande, id_piece_catalogue, id_colis, etat, date_fabrication) VALUES
    (1, 1, 3, 1, 'LIVREE', '2026-11-16'),
    (2, 1, 5, 1, 'LIVREE', '2026-11-17'),
    (3, 2, 2, 2, 'LIVREE', '2026-11-16'),
    (4, 2, 2, 3, 'LIVREE', '2026-11-17'),
    (5, 2, 10, 3, 'LIVREE', '2026-11-17'),
    (6, 3, 7, 4, 'LIVREE', '2026-11-18'),
    (7, 4, 11, 5, 'LIVREE', '2026-11-23'),
    (8, 4, 8, 6, 'LIVREE', '2026-11-23'),
    (9, 4, 8, 6, 'LIVREE', '2026-11-24'),
    (10, 5, 9, 7, 'NON_LIVREE', '2026-11-24'),
    (11, 5, 1, 8, 'LIVREE', '2026-11-24'),
    (12, 6, 4, 9, 'NON_LIVREE', '2026-11-25'),
    (13, 7, 6, 10, 'LIVREE', '2026-11-25'),
    (14, 8, 7, 11, 'FABRIQUEE', '2026-11-26'),
    (15, 8, 5, 12, 'FABRIQUEE', '2026-11-26'),
    (16, 8, 8, 12, 'FABRIQUEE', '2026-11-27'),
    (17, 9, 3, 13, 'FABRIQUEE', '2026-11-16'),
    (18, 10, 1, 14, 'FABRIQUEE', '2026-11-27'),
    (19, 10, 1, 14, 'FABRIQUEE', '2026-11-27'),
    (20, 11, 6, 15, 'FABRIQUEE', '2026-11-27'),
    (21, 11, 2, 16, 'FABRIQUEE', '2026-11-27'),
    (22, 12, 9, 17, 'FABRIQUEE', '2026-11-28'),
    (23, 13, 1, 18, 'FABRIQUEE', '2026-11-28'),
    (24, 14, 4, 19, 'FABRIQUEE', '2026-11-27'),
    (25, 14, 10, 20, 'FABRIQUEE', '2026-11-27'),
    (26, 14, 10, 20, 'FABRIQUEE', '2026-11-27'),
    (27, 15, 5, 21, 'FABRIQUEE', '2026-11-28'),
    (28, 16, 11, NULL, 'FABRIQUEE', '2026-11-10'),
    (29, 16, 10, NULL, 'FABRIQUEE', '2026-11-10'),
    (30, 17, 2, NULL, 'FABRIQUEE', '2026-11-27'),
    (31, 18, 3, NULL, 'FABRIQUEE', '2026-11-27'),
    (32, 18, 7, NULL, 'EN_FABRICATION', NULL),
    (33, 18, 8, NULL, 'A_FAIRE', NULL),
    (34, 19, 5, NULL, 'A_FAIRE', NULL),
    (35, 19, 5, NULL, 'A_FAIRE', NULL),
    (36, 19, 5, NULL, 'A_FAIRE', NULL),
    (37, 20, 10, NULL, 'EN_FABRICATION', NULL),
    (38, 20, 10, NULL, 'EN_FABRICATION', NULL),
    (39, 20, 10, NULL, 'EN_FABRICATION', NULL),
    (40, 20, 10, NULL, 'EN_FABRICATION', NULL),
    (41, 20, 8, NULL, 'A_FAIRE', NULL),
    (42, 20, 8, NULL, 'A_FAIRE', NULL),
    (43, 20, 5, NULL, 'A_FAIRE', NULL),
    (44, 20, 5, NULL, 'A_FAIRE', NULL);