-- V3__client_adresse_detaillee_et_contact.sql
-- ---------------------------------------------------------------------
-- CLIENT : coordonnées de contact et adresse détaillée
--   + telephone, email (facultatif)
--   + adresse_numero_voie, adresse_code_postal, adresse_ville
--   - adresse_livraison (son contenu est repris dans adresse_numero_voie)
--   = latitude, longitude conservées et nullables : elles ne sont plus saisies,
--     elles seront calculées à partir de l'adresse (calcul de la boucle).
-- Une seule instruction ALTER pour les ajouts : sur une table déjà remplie,
-- MySQL donne aux nouvelles colonnes NOT NULL la valeur '' (à compléter ensuite).
-- ---------------------------------------------------------------------
ALTER TABLE CLIENT
    ADD COLUMN telephone            VARCHAR(20)   NOT NULL AFTER nom_client,
    ADD COLUMN email                VARCHAR(255)  NULL     AFTER telephone,
    ADD COLUMN adresse_numero_voie  VARCHAR(255)  NOT NULL AFTER email,
    ADD COLUMN adresse_code_postal  VARCHAR(5)    NOT NULL AFTER adresse_numero_voie,
    ADD COLUMN adresse_ville        VARCHAR(100)  NOT NULL AFTER adresse_code_postal;

-- Reprise de l'ancienne adresse (numéro et voie, ou lieu-dit) avant la suppression de la colonne
UPDATE CLIENT SET adresse_numero_voie = adresse_livraison;

ALTER TABLE CLIENT DROP COLUMN adresse_livraison;
