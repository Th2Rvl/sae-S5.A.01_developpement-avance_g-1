package com.tgv.tgv_workfloor.dto;

import java.util.List;

import com.tgv.tgv_workfloor.dto.CommandesVue.Option;

/**
 * Données affichées par la page Commande et ses pièces (templates/feature/commandes/commande.html).
 * Les « ton » correspondent aux variantes du composant badge :
 * 'neutre', 'info', 'attention' ou 'succes'.
 */
public record CommandeVue(String reference, String etat, String etatTon,
                          Formulaire formulaire, Pieces pieces) {

    /** Carte « Informations » (formulaireCommande.html) ; livraisonPrevue au format AAAA-MM-JJ. */
    public record Formulaire(List<Option> clients, String client, String adresseClient,
                             String livraisonPrevue, String remarque,
                             String urlEnregistrement, String urlSuppression) {
    }

    /** Carte « Pièces » (piecesCommande.html). */
    public record Pieces(String poidsTotal, List<LignePiece> lignes) {
    }

    /** Ligne du tableau des pièces (lignePiece.html) ; colis est null tant que la pièce n'est pas dans un colis. */
    public record LignePiece(String reference, String designation, String poids,
                             String etat, String etatTon, String colis, String urlModification) {
    }
}
