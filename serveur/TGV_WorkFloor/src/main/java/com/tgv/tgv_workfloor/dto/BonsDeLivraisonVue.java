package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Données affichées par la page Bons de livraison (templates/feature/bonDeLivraison/).
 * Les « ton » correspondent aux variantes du composant badge :
 * 'neutre', 'info', 'attention' ou 'succes'.
 */
public record BonsDeLivraisonVue(List<BonLigne> bons,
                                 BonDetail bonSelectionne,
                                 List<TourneeOption> tournees,
                                 String tourneeSelectionnee) {

    /**
     * Ligne du tableau des bons (ligneBon.html).
     * reference null = bon pas encore établi ; url null = ligne non cliquable ;
     * miseEnAvant true = bon affiché dans le panneau de détail.
     */
    public record BonLigne(int arret, String client, String reference, String heure,
                           String etat, String etatTon, String url, boolean miseEnAvant) {
    }

    /** Panneau de détail du bon sélectionné (detailBon.html) ; null si aucun bon n'est sélectionné. */
    public record BonDetail(String reference, String etat, String etatTon,
                            String client, String adresse,
                            String recuPar, String valideA, String chauffeur,
                            String reserves, List<ColisRemis> colis) {
    }

    /** Colis remis au client (detailBon.html) ; pieces = libellés déjà composés. */
    public record ColisRemis(String reference, String masse, List<String> pieces) {
    }

    /** Choix de la liste déroulante « Tournée » (select). */
    public record TourneeOption(String valeur, String libelle) {
    }
}
