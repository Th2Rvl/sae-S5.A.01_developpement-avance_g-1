package com.tgv.tgv_workfloor.dto;

import java.util.List;


/**
 * Données de la page Suivi de l'état des pièces (templates/feature/pieces/pieces.html, maquette A7).
 * page est numérotée à partir de 1 ; etat est l'onglet actif : 'TOUTES' ou le nom d'un EtatExemplaire.
 * Les « ton » correspondent aux variantes du composant badge : 'neutre', 'info', 'attention' ou 'succes'.
 */
public record SuiviPiecesVue(List<Ligne> pieces, long total, int page, int pages, String etat, List<Onglet> onglets) {

    /**
     * Ligne du tableau (ligneSuiviPiece.html) ; livraison au format JJ/MM ; poids : texte affiché, ex. « 96 kg ».
     * etatSuivant : état proposé par défaut dans la liste « Changer l'état », parmi les choix (états à venir).
     */
    public record Ligne(Integer id, String reference, String designation, String commande, String urlCommande,
                        String client, String poids, String livraison, String etat, String etatTon,
                        String etatSuivant, List<Option> choix) {
    }
}
