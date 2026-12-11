package com.tgv.tgv_workfloor.controller;

import java.math.BigDecimal;
import java.util.List;

import com.tgv.tgv_workfloor.dto.ListeCatalogueVue;
import com.tgv.tgv_workfloor.dto.Onglet;
import com.tgv.tgv_workfloor.dto.PieceFormulaire;

/**
 * Catalogue d'exemple de la librairie de composants (maquette A10) : les stories du groupe Catalogue
 * s'affichent ainsi même sur une base vide. Les pages de l'application lisent la base (CatalogueService).
 */
final class ExemplesCatalogue {

    private ExemplesCatalogue() {
    }

    private static final String URL = "/atelier/catalogue?filtre=";

    static ListeCatalogueVue liste() {
        List<ListeCatalogueVue.Ligne> lignes = List.of(
                ligne(101, "CAT-101", "Platine de fixation", "18 kg", 191),
                ligne(102, "CAT-102", "Platine acier 600 × 400", "28 kg", null),
                ligne(103, "CAT-103", "Lot de visserie M16", "6 kg", null),
                ligne(104, "CAT-104", "Garde-corps 2,5 m", "42 kg", 191),
                ligne(105, "CAT-105", "Équerre renforcée 200 mm", "4,5 kg", null));
        List<Onglet> onglets = List.of(
                new Onglet("Toutes", 5L, URL + "toutes", true),
                new Onglet("Modifiables", 3L, URL + "modifiables", false),
                new Onglet("Sur commande en cours", 2L, URL + "commande", false));
        return new ListeCatalogueVue(lignes, lignes.size(), 1, 1, null, "toutes", onglets);
    }

    /** Pièce modifiable, pour la story de suppression. */
    static ListeCatalogueVue.Ligne piece() {
        return liste().pieces().get(1);
    }

    /** Formulaire d'une pièce au poids au-delà de 50 kg, pour la story de saisie en erreur. */
    static PieceFormulaire formulaire() {
        PieceFormulaire formulaire = new PieceFormulaire();
        formulaire.setId(105);
        formulaire.setReference("CAT-105");
        formulaire.setDesignation("Équerre renforcée 200 mm");
        formulaire.setPoids(new BigDecimal("54.5"));
        return formulaire;
    }

    private static ListeCatalogueVue.Ligne ligne(int id, String reference, String designation, String poids,
                                                 Integer commande) {
        return new ListeCatalogueVue.Ligne(id, reference, designation, poids,
                commande == null ? null : "CMD-%04d".formatted(commande), commande);
    }
}
