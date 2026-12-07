package com.tgv.tgv_workfloor.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.tgv.tgv_workfloor.dto.BonsDeLivraisonVue;
import com.tgv.tgv_workfloor.dto.BonsDeLivraisonVue.BonDetail;
import com.tgv.tgv_workfloor.dto.BonsDeLivraisonVue.BonLigne;
import com.tgv.tgv_workfloor.dto.BonsDeLivraisonVue.ColisRemis;
import com.tgv.tgv_workfloor.dto.BonsDeLivraisonVue.TourneeOption;

/**
 * Prépare les données de la page Bons de livraison.
 * TODO : remplacer les données de la maquette par des requêtes sur les repositories
 * (tournées, bons, colis, pièces) quand les entités JPA seront créées.
 */
@Service
public class BonsDeLivraisonService {

    /** Tournée de la maquette, affichée quand aucune tournée valide n'est demandée. */
    private static final String TOURNEE_COURANTE = "2026-10-01";

    private static final List<TourneeOption> TOURNEES = List.of(
            new TourneeOption(TOURNEE_COURANTE, "Jeudi 1 octobre 2026 (en cours)"),
            new TourneeOption("2026-10-08", "Jeudi 8 octobre 2026"));

    /**
     * @param tourneeDemandee   valeur du filtre « Tournée » (paramètre d'URL), null à l'arrivée sur la page
     * @param referenceDemandee référence du bon cliqué dans la liste, null pour prendre le premier bon établi
     * @return la vue de la page ; une tournée ou une référence inconnue retombe sur la tournée courante
     *         et sur le premier bon établi
     */
    public BonsDeLivraisonVue obtenir(String tourneeDemandee, String referenceDemandee) {
        String selection = TOURNEES.stream()
                .anyMatch(tournee -> tournee.valeur().equals(tourneeDemandee))
                ? tourneeDemandee
                : TOURNEE_COURANTE;

        // La tournée du 8 octobre n'a pas encore de bon établi.
        if (!TOURNEE_COURANTE.equals(selection)) {
            return new BonsDeLivraisonVue(List.of(), null, TOURNEES, selection);
        }

        List<BonDetail> details = details();
        // À l'arrivée sur la page, le premier bon établi est affiché dans le panneau de détail.
        String referenceSelectionnee = details.stream()
                .map(BonDetail::reference)
                .filter(reference -> reference.equals(referenceDemandee))
                .findFirst()
                .orElseGet(() -> details.getFirst().reference());

        BonDetail detail = details.stream()
                .filter(candidat -> candidat.reference().equals(referenceSelectionnee))
                .findFirst()
                .orElse(null);

        return new BonsDeLivraisonVue(bons(referenceSelectionnee), detail, TOURNEES, selection);
    }

    /** @param referenceSelectionnee référence du bon affiché à droite (surligné dans la liste) */
    private List<BonLigne> bons(String referenceSelectionnee) {
        return List.of(
                ligne(1, "Garage Fabre PL", "BL-20261001-01", "09:12", "Conforme", "succes", referenceSelectionnee),
                ligne(2, "Métallerie Cause", "BL-20261001-02", "09:41", "Avec réserves", "attention", referenceSelectionnee),
                ligne(3, "Hydro Aveyron", "BL-20261001-03", "10:05", "Conforme", "succes", referenceSelectionnee),
                new BonLigne(4, "Bâti-Rouergue", null, null, "À livrer", "info", null, false),
                new BonLigne(5, "Scierie Marty", null, null, "À livrer", "info", null, false),
                new BonLigne(6, "Ateliers du Lévézou", null, null, "À livrer", "info", null, false),
                new BonLigne(7, "SARL Vabre Agri", null, null, "À livrer", "info", null, false));
    }

    /** Ligne d'un bon établi : cliquable et surlignée si c'est le bon affiché à droite. */
    private BonLigne ligne(int arret, String client, String reference, String heure,
                           String etat, String etatTon, String referenceSelectionnee) {
        return new BonLigne(arret, client, reference, heure, etat, etatTon,
                "/atelier/bons/" + reference, reference.equals(referenceSelectionnee));
    }

    /** Détails des bons établis de la tournée courante ; l'ordre fixe le bon affiché par défaut. */
    private List<BonDetail> details() {
        return List.of(
                new BonDetail("BL-20261001-01", "Conforme", "succes",
                        "Garage Fabre PL", "3 avenue de la Gineste, 12000 Rodez",
                        "Mme Fabre", "09:12", "chauffeur01",
                        null,
                        List.of(
                                new ColisRemis("C-0409", "48 kg", List.of(
                                        "P-2018, P-2019 Châssis acier 800 × 600")),
                                new ColisRemis("C-0410", "36 kg", List.of(
                                        "P-2020 Carter hydraulique")))),

                new BonDetail("BL-20261001-02", "Avec réserves", "attention",
                        "Métallerie Cause", "12 rue des Forges, 12850 Onet-le-Château",
                        "M. Causse", "09:41", "chauffeur01",
                        "Angle du colis C-0413 enfoncé, pièce intacte.",
                        List.of(
                                new ColisRemis("C-0412", "62 kg", List.of(
                                        "P-2031, P-2032 Platine acier 600 × 400",
                                        "P-2035 Lot de visserie M16")),
                                new ColisRemis("C-0413", "70 kg", List.of(
                                        "P-2036 Bride acier Ø 400")))),

                new BonDetail("BL-20261001-03", "Conforme", "succes",
                        "Hydro Aveyron", "ZA de la Glèbe, 12150 Sévérac-d'Aveyron",
                        "M. Delmas", "10:05", "chauffeur01",
                        null,
                        List.of(
                                new ColisRemis("C-0414", "70 kg", List.of(
                                        "P-2037 Bride acier Ø 400")),
                                new ColisRemis("C-0415", "58 kg", List.of(
                                        "P-2038 Lot de visserie M16",
                                        "P-2039 Support acier 500 × 300")))));
    }
}
