-- V5__enums_en_tables_de_reference.sql
-- =====================================================================
-- Aligne la base sur le diagramme Diagramme_BDD.drawio :
--   1. chaque colonne ENUM devient une clé étrangère vers une table de référence
--      (id_… + libelle), remplie avec les valeurs de l'ancien ENUM ;
--   2. ETAPE.id_atelier est supprimée : une étape ATELIER est le retour à
--      l'atelier de départ de sa tournée (TOURNEE.id_atelier_depart).
--
-- Les identifiants sont fixes et suivent l'ordre des constantes des enums Java
-- (model/enums) : id = position de la constante + 1. Les convertisseurs JPA
-- (model/converter) reposent sur cet ordre : ne jamais réordonner une table
-- de référence ni l'enum correspondant ; une nouvelle valeur s'ajoute à la fin.
--
-- Les CHECK qui lisaient un ENUM sont réécrits avec les identifiants (un CHECK
-- MySQL ne peut pas lire une autre table).
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Tables de référence
-- ---------------------------------------------------------------------
CREATE TABLE ROLE (
    id_role  INT UNSIGNED  NOT NULL,
    libelle  VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_role PRIMARY KEY (id_role),
    CONSTRAINT uq_role_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

CREATE TABLE STATUT_TOURNEE (
    id_statut_tournee  INT UNSIGNED  NOT NULL,
    libelle            VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_statut_tournee PRIMARY KEY (id_statut_tournee),
    CONSTRAINT uq_statut_tournee_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

CREATE TABLE ALGORITHME (
    id_algorithme  INT UNSIGNED  NOT NULL,
    libelle        VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_algorithme PRIMARY KEY (id_algorithme),
    CONSTRAINT uq_algorithme_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

CREATE TABLE TYPE_ETAPE (
    id_type_etape  INT UNSIGNED  NOT NULL,
    libelle        VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_type_etape PRIMARY KEY (id_type_etape),
    CONSTRAINT uq_type_etape_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

CREATE TABLE ETAT_COMMANDE (
    id_etat_commande  INT UNSIGNED  NOT NULL,
    libelle           VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_etat_commande PRIMARY KEY (id_etat_commande),
    CONSTRAINT uq_etat_commande_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

CREATE TABLE STATUT_LIVRAISON (
    id_statut_livraison  INT UNSIGNED  NOT NULL,
    libelle              VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_statut_livraison PRIMARY KEY (id_statut_livraison),
    CONSTRAINT uq_statut_livraison_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

CREATE TABLE ETAT_EXEMPLAIRE (
    id_etat_exemplaire  INT UNSIGNED  NOT NULL,
    libelle             VARCHAR(30)   NOT NULL,
    CONSTRAINT pk_etat_exemplaire PRIMARY KEY (id_etat_exemplaire),
    CONSTRAINT uq_etat_exemplaire_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

INSERT INTO ROLE (id_role, libelle) VALUES
    (1, 'OPERATEUR'),
    (2, 'LIVREUR');

INSERT INTO STATUT_TOURNEE (id_statut_tournee, libelle) VALUES
    (1, 'EN_PREPARATION'),
    (2, 'BOUCLE_VALIDEE'),
    (3, 'EN_COURS'),
    (4, 'TERMINEE');

INSERT INTO ALGORITHME (id_algorithme, libelle) VALUES
    (1, 'MANUEL'),
    (2, 'EXACT_MAISON'),
    (3, 'EXACT_BIBLIOTHEQUE'),
    (4, 'APPROCHE');

INSERT INTO TYPE_ETAPE (id_type_etape, libelle) VALUES
    (1, 'CLIENT'),
    (2, 'ATELIER');

INSERT INTO ETAT_COMMANDE (id_etat_commande, libelle) VALUES
    (1, 'EN_FABRICATION'),
    (2, 'PRETE_A_LIVRER'),
    (3, 'EN_COURS_LIVRAISON'),
    (4, 'LIVREE'),
    (5, 'PARTIELLEMENT_LIVREE');

INSERT INTO STATUT_LIVRAISON (id_statut_livraison, libelle) VALUES
    (1, 'A_LIVRER'),
    (2, 'LIVRE'),
    (3, 'REFUSE'),
    (4, 'CLIENT_ABSENT');

INSERT INTO ETAT_EXEMPLAIRE (id_etat_exemplaire, libelle) VALUES
    (1, 'A_FAIRE'),
    (2, 'EN_FABRICATION'),
    (3, 'FABRIQUEE'),
    (4, 'LIVREE'),
    (5, 'NON_LIVREE');

-- ---------------------------------------------------------------------
-- 2. UTILISATEUR.role -> id_role
-- ---------------------------------------------------------------------
ALTER TABLE UTILISATEUR
    ADD COLUMN id_role INT UNSIGNED NULL AFTER prenom;

UPDATE UTILISATEUR u
JOIN ROLE r ON r.libelle = u.role
SET u.id_role = r.id_role;

ALTER TABLE UTILISATEUR
    MODIFY id_role INT UNSIGNED NOT NULL,
    ADD CONSTRAINT fk_utilisateur_role FOREIGN KEY (id_role)
        REFERENCES ROLE (id_role),
    DROP COLUMN role;

-- ---------------------------------------------------------------------
-- 3. TOURNEE.statut -> id_statut_tournee, TOURNEE.algorithme -> id_algorithme
-- ---------------------------------------------------------------------
ALTER TABLE TOURNEE
    ADD COLUMN id_statut_tournee INT UNSIGNED NULL AFTER date_tournee,
    ADD COLUMN id_algorithme     INT UNSIGNED NULL AFTER id_statut_tournee;

UPDATE TOURNEE t
JOIN STATUT_TOURNEE s ON s.libelle = t.statut
SET t.id_statut_tournee = s.id_statut_tournee;

UPDATE TOURNEE t
JOIN ALGORITHME a ON a.libelle = t.algorithme
SET t.id_algorithme = a.id_algorithme;

ALTER TABLE TOURNEE
    MODIFY id_statut_tournee INT UNSIGNED NOT NULL DEFAULT 1,   -- EN_PREPARATION
    ADD CONSTRAINT fk_tournee_statut FOREIGN KEY (id_statut_tournee)
        REFERENCES STATUT_TOURNEE (id_statut_tournee),
    ADD CONSTRAINT fk_tournee_algorithme FOREIGN KEY (id_algorithme)   -- NULL tant que la boucle n'est pas calculée
        REFERENCES ALGORITHME (id_algorithme),
    DROP COLUMN statut,
    DROP COLUMN algorithme;

-- ---------------------------------------------------------------------
-- 4. ETAPE.type_etape -> id_type_etape, suppression de ETAPE.id_atelier
-- ---------------------------------------------------------------------
ALTER TABLE ETAPE
    DROP CHECK ck_etape_type,
    DROP FOREIGN KEY fk_etape_atelier,
    ADD COLUMN id_type_etape INT UNSIGNED NULL AFTER ordre;

UPDATE ETAPE e
JOIN TYPE_ETAPE t ON t.libelle = e.type_etape
SET e.id_type_etape = t.id_type_etape;

ALTER TABLE ETAPE
    MODIFY id_type_etape INT UNSIGNED NOT NULL,
    ADD CONSTRAINT fk_etape_type FOREIGN KEY (id_type_etape)
        REFERENCES TYPE_ETAPE (id_type_etape),
    DROP COLUMN type_etape,
    DROP COLUMN id_atelier;

-- 1 = CLIENT (client obligatoire), 2 = ATELIER (retour à l'atelier de départ, sans client)
ALTER TABLE ETAPE
    ADD CONSTRAINT ck_etape_type CHECK (
        (id_type_etape = 1 AND id_client IS NOT NULL) OR
        (id_type_etape = 2 AND id_client IS NULL)
    );

-- ---------------------------------------------------------------------
-- 5. COMMANDE.etat -> id_etat_commande
-- ---------------------------------------------------------------------
ALTER TABLE COMMANDE
    ADD COLUMN id_etat_commande INT UNSIGNED NULL AFTER date_prevue;

UPDATE COMMANDE c
JOIN ETAT_COMMANDE e ON e.libelle = c.etat
SET c.id_etat_commande = e.id_etat_commande;

ALTER TABLE COMMANDE
    MODIFY id_etat_commande INT UNSIGNED NOT NULL DEFAULT 1,   -- EN_FABRICATION
    ADD CONSTRAINT fk_commande_etat FOREIGN KEY (id_etat_commande)
        REFERENCES ETAT_COMMANDE (id_etat_commande),
    DROP COLUMN etat;                                          -- supprime aussi idx_commande_etat

-- ---------------------------------------------------------------------
-- 6. COLIS.statut_livraison -> id_statut_livraison
-- ---------------------------------------------------------------------
ALTER TABLE COLIS
    DROP CHECK ck_colis_bon,
    ADD COLUMN id_statut_livraison INT UNSIGNED NULL AFTER ordre_chargement;

UPDATE COLIS c
JOIN STATUT_LIVRAISON s ON s.libelle = c.statut_livraison
SET c.id_statut_livraison = s.id_statut_livraison;

ALTER TABLE COLIS
    MODIFY id_statut_livraison INT UNSIGNED NOT NULL DEFAULT 1,   -- A_LIVRER
    ADD CONSTRAINT fk_colis_statut FOREIGN KEY (id_statut_livraison)
        REFERENCES STATUT_LIVRAISON (id_statut_livraison),
    DROP COLUMN statut_livraison;

-- un colis livré, refusé ou client absent a forcément son bon de livraison
ALTER TABLE COLIS
    ADD CONSTRAINT ck_colis_bon CHECK (id_statut_livraison = 1 OR date_bon IS NOT NULL);

-- ---------------------------------------------------------------------
-- 7. EXEMPLAIRE.etat -> id_etat_exemplaire
-- ---------------------------------------------------------------------
ALTER TABLE EXEMPLAIRE
    DROP CHECK ck_exemplaire_fabrication,
    ADD COLUMN id_etat_exemplaire INT UNSIGNED NULL AFTER id_colis;

UPDATE EXEMPLAIRE x
JOIN ETAT_EXEMPLAIRE e ON e.libelle = x.etat
SET x.id_etat_exemplaire = e.id_etat_exemplaire;

ALTER TABLE EXEMPLAIRE
    MODIFY id_etat_exemplaire INT UNSIGNED NOT NULL DEFAULT 1,   -- A_FAIRE
    ADD CONSTRAINT fk_exemplaire_etat FOREIGN KEY (id_etat_exemplaire)
        REFERENCES ETAT_EXEMPLAIRE (id_etat_exemplaire),
    DROP COLUMN etat;                                            -- supprime aussi idx_exemplaire_etat

-- 1 = A_FAIRE, 2 = EN_FABRICATION : seules pièces sans date de fabrication
ALTER TABLE EXEMPLAIRE
    ADD CONSTRAINT ck_exemplaire_fabrication CHECK (
        id_etat_exemplaire IN (1, 2) OR date_fabrication IS NOT NULL
    );
