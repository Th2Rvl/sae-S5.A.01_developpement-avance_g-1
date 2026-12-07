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
     * @param tourneeDemandee valeur du filtre « Tournée » (paramètre d'URL), null à l'arrivée sur la page
     * @return la vue de la page ; une tournée inconnue retombe sur la tournée courante
     */
    public BonsDeLivraisonVue obtenir(String tourneeDemandee) {
        String selection = TOURNEES.stream()
                .anyMatch(tournee -> tournee.valeur().equals(tourneeDemandee))
                ? tourneeDemandee
                : TOURNEE_COURANTE;

        // La tournée du 8 octobre n'a pas encore de bon établi.
        if (!TOURNEE_COURANTE.equals(selection)) {
            return new BonsDeLivraisonVue(List.of(), null, TOURNEES, selection);
        }

        return new BonsDeLivraisonVue(bons(), detailBonEnCours(), TOURNEES, selection);
    }

    private List<BonLigne> bons() {
        return List.of(
                new BonLigne(1, "Garage Fabre PL", "BL-20261001-01", "09:12", "Conforme", "succes", null, false),
                new BonLigne(2, "Métallerie Cause", "BL-20261001-02", "09:41", "Avec réserves", "attention", null, true),
                new BonLigne(3, "Hydro Aveyron", "BL-20261001-03", "10:05", "Conforme", "succes", null, false),
                new BonLigne(4, "Bâti-Rouergue", null, null, "À livrer", "info", null, false),
                new BonLigne(5, "Scierie Marty", null, null, "À livrer", "info", null, false),
                new BonLigne(6, "Ateliers du Lévézou", null, null, "À livrer", "info", null, false),
                new BonLigne(7, "SARL Vabre Agri", null, null, "À livrer", "info", null, false));
    }

    private BonDetail detailBonEnCours() {
        return new BonDetail("BL-20261001-02", "Avec réserves", "attention",
                "Métallerie Cause", "12 rue des Forges, 12850 Onet-le-Château",
                "M. Causse", "09:41", "chauffeur01",
                "Angle du colis C-0413 enfoncé, pièce intacte.",
                List.of(
                        new ColisRemis("C-0412", "62 kg", List.of(
                                "P-2031, P-2032 Platine acier 600 × 400",
                                "P-2035 Lot de visserie M16")),
                        new ColisRemis("C-0413", "70 kg", List.of(
                                "P-2036 Bride acier Ø 400"))));
    }
}
