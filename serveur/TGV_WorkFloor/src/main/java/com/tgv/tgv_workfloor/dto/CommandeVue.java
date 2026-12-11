package com.tgv.tgv_workfloor.dto;

import java.util.List;


/**
 * Données affichées par la page Commande et ses pièces (templates/feature/commandes/commande.html).
 * Les « ton » correspondent aux variantes du composant badge :
 * 'neutre', 'info', 'attention' ou 'succes'.
 */
public record CommandeVue(String reference, String etat, String etatTon,
                          Formulaire formulaire, Pieces pieces) {

    /** Carte « Informations » (formulaireCommande.html) ; livraisonPrevue au format AAAA-MM-JJ. */
    public record Formulaire(List<Option> clients, String client, String adresseClient,
                             String livraisonPrevue,
                             String urlEnregistrement, String urlSuppression) {
    }

    /** Carte « Pièces » (piecesCommande.html). */
    /** @param ajout choix d'une pièce du catalogue ; null si la commande n'est plus modifiable */
    public record Pieces(String poidsTotal, List<LignePiece> lignes, Ajout ajout) {

        public Pieces(String poidsTotal, List<LignePiece> lignes) {
            this(poidsTotal, lignes, null);
        }
    }

    /**
     * @param catalogue pièces actives proposées
     * @param url       envoi immédiat de l'ajout ; null à la création (la pièce part avec la commande)
     */
    public record Ajout(List<Option> catalogue, String url) {
    }

    /** Ligne du tableau des pièces (lignePiece.html) ; colis est null tant que la pièce n'est pas dans un colis. */
    public record LignePiece(String reference, String designation, String poids,
                             String etat, String etatTon, String colis, String urlModification,
                             Integer idCatalogue) {

        /** @param idCatalogue renseigné seulement pour une pièce pas encore enregistrée (création) */
        public LignePiece(String reference, String designation, String poids,
                          String etat, String etatTon, String colis, String urlModification) {
            this(reference, designation, poids, etat, etatTon, colis, urlModification, null);
        }
    }
}
