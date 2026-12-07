package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Données affichées par la page Liste des commandes (templates/feature/commandes/commandes.html).
 * Les « ton » correspondent aux variantes du composant badge :
 * 'neutre', 'info', 'attention' ou 'succes'.
 */
public record CommandesVue(Filtres filtres, List<Option> clients, List<Option> etats,
                           List<LigneCommande> commandes, Pagination pagination) {

    /** Choix d'une liste déroulante (composant select : 'valeur' et 'libelle'). */
    public record Option(String valeur, String libelle) {
    }

    /** Valeurs actuelles des filtres (null ou vide = filtre non appliqué) ; dateDebut au format AAAA-MM-JJ. */
    public record Filtres(String client, String etat, String dateDebut) {
    }

    /** Pagination du tableau (composant pagination) ; une URL est null s'il n'y a pas de page précédente ou suivante. */
    public record Pagination(int page, int totalPages, int total, String urlPrecedente, String urlSuivante) {
    }

    /** Ligne du tableau (composant ligneCommande). */
    public record LigneCommande(String reference, String url, String client, String livraisonPrevue,
                                int piecesFabriquees, int piecesTotal, String poids,
                                String etat, String etatTon) {
    }
}
