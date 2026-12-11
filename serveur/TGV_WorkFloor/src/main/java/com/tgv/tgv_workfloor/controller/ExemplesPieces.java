package com.tgv.tgv_workfloor.controller;

import java.util.Arrays;
import java.util.List;

import com.tgv.tgv_workfloor.dto.Onglet;
import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.SuiviPiecesVue;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;

/**
 * Pièces d'exemple de la librairie de composants (maquette A7), pour les stories du groupe Suivi des pièces :
 * elles ne dépendent pas de la base.
 */
final class ExemplesPieces {

    private ExemplesPieces() {
    }

    private static final String URL = "/atelier/pieces";

    /** Première page de toutes les pièces. */
    static SuiviPiecesVue toutes() {
        return new SuiviPiecesVue(List.of(
                ligne(2053, "Garde-corps 2,5 m", "96 kg", 191, "Bâti-Rouergue", "01/10", EtatExemplaire.A_FAIRE),
                ligne(2061, "Couvercle de cuve", "230 kg", 192, "SARL Vabre Agri", "01/10", EtatExemplaire.A_FAIRE),
                ligne(2052, "Platine de fixation", "18 kg", 191, "Bâti-Rouergue", "01/10",
                        EtatExemplaire.EN_FABRICATION)),
                40, 1, 5, "TOUTES", onglets(null));
    }

    /** Onglet « Livrées ». */
    static SuiviPiecesVue livrees() {
        return new SuiviPiecesVue(List.of(
                ligne(2021, "Cadre de portail", "120 kg", 187, "Hydro Aveyron", "24/09", EtatExemplaire.LIVREE)),
                12, 1, 2, EtatExemplaire.LIVREE.name(), onglets(EtatExemplaire.LIVREE));
    }

    private static SuiviPiecesVue.Ligne ligne(int id, String designation, String poids, int commande, String client,
                                              String livraison, EtatExemplaire etat) {
        // États suivants du cycle ; une pièce livrée ne propose plus que « Livrée »
        List<Option> choix = Arrays.stream(EtatExemplaire.values())
                .filter(e -> e.ordinal() <= EtatExemplaire.LIVREE.ordinal())
                .filter(e -> e.ordinal() > etat.ordinal() || (etat == EtatExemplaire.LIVREE && e == etat))
                .map(e -> new Option(e.name(), e.getLibelle()))
                .toList();
        return new SuiviPiecesVue.Ligne(id, "P-" + id, designation, "CMD-%04d".formatted(commande),
                "/atelier/commandes/" + commande, client, poids, livraison, etat.getLibelle(), etat.getTon(),
                choix.get(0).valeur(), choix);
    }

    private static List<Onglet> onglets(EtatExemplaire actif) {
        return List.of(
                new Onglet("Toutes", 40L, URL, actif == null),
                onglet(EtatExemplaire.A_FAIRE, 6, actif),
                onglet(EtatExemplaire.EN_FABRICATION, 8, actif),
                onglet(EtatExemplaire.FABRIQUEE, 14, actif),
                onglet(EtatExemplaire.LIVREE, 12, actif));
    }

    private static Onglet onglet(EtatExemplaire etat, long nombre, EtatExemplaire actif) {
        return new Onglet(etat.getLibelleOnglet(), nombre, URL + "?etat=" + etat.name(), etat == actif);
    }
}
