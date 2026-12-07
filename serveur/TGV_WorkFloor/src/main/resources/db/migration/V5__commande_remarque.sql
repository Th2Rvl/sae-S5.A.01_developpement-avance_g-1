-- V5__commande_remarque.sql
-- Remarque facultative saisie avec la commande (maquette A6 : « Remarque (facultatif) »),
-- ex. « Accès chantier par l'arrière du bâtiment. » (US03 création, US04 modification d'une commande).
ALTER TABLE COMMANDE
    ADD COLUMN remarque VARCHAR(500) NULL AFTER date_prevue;
