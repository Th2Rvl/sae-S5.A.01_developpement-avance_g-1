package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Données affichées par la page Tableau de bord (templates/feature/tableauDeBord/).
 * Les « ton » correspondent aux variantes du composant badge :
 * 'neutre', 'info', 'attention' ou 'succes'.
 */
public record TableauDeBordVue(List<Indicateur> indicateurs, Livraison livraison, Tournee tournee) {

    /** Carte indicateur (kpi.html), ex. « Pièces à faire » / « 6 » / « dont 4 pour le 08/10 ». */
    public record Indicateur(String libelle, String valeur, String detail, String url) {
    }

    /** Carte « Livraison du jeudi … » (livraisonCommandes.html). */
    public record Livraison(String titre, List<CommandeLivraison> commandes) {
    }

    /** Ligne du tableau des commandes (composant ligneCommande). */
    public record CommandeLivraison(String reference, String url, String client,
                                    int piecesFabriquees, int piecesTotal,
                                    String etat, String etatTon) {
    }

    /** Carte « Tournée en cours » (tourneeEnCours.html) ; null s'il n'y a pas de tournée en cours. */
    public record Tournee(String statut, String statutTon, String progression,
                          int arretsLivres, int arretsTotal,
                          List<BonRecu> bons, String urlBoucle) {
    }

    /** Bon de livraison reçu (bonRecu.html). */
    public record BonRecu(String reference, String url, String client, String statut, String statutTon) {
    }
}
