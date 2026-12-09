-- V6__suppressidcokeron_commande_remarque.sql
-- La colonne « remarque » ajoutée par V5 ne correspond pas à la maquette A6 : elle est retirée de COMMANDE.
-- Une commande ne garde que son client et sa livraison prévue.
ALTER TABLE COMMANDE
    DROP COLUMN remarque;
