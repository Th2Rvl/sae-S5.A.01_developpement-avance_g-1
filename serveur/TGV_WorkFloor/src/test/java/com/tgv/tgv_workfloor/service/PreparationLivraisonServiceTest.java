package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue.Colis;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue.CommandePrete;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue.PieceColis;
import com.tgv.tgv_workfloor.dto.ResultatPreparation;

/**
 * Préparation de la livraison : exemple de départ (maquette A11), commandes retenues, emballage,
 * retrait et validation, avec les règles de l'annexe (8 colis au plus, 50 kg au plus par colis).
 * L'horloge est fixée au mercredi 7 octobre 2026 : la livraison est le jeudi 8.
 */
class PreparationLivraisonServiceTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final List<Integer> RETENUES_MAQUETTE = List.of(181, 186, 189);

    private PreparationLivraisonService service;
    private PreparationEnCours etat;

    @BeforeEach
    void preparer() {
        Clock mercredi = Clock.fixed(LocalDate.of(2026, 10, 7).atStartOfDay(PARIS).toInstant(), PARIS);
        service = new PreparationLivraisonService(mercredi);
        etat = new PreparationEnCours();
    }

    @Test
    void preparer_premierAffichage_reprendLaMaquette() {
        PreparationLivraisonVue vue = service.preparer(etat);

        assertThat(vue.dateLivraison()).isEqualTo("Jeudi 8 octobre 2026");
        assertThat(vue.commandes()).extracting(CommandePrete::reference)
                .containsExactly("CMD-0181", "CMD-0186", "CMD-0189", "CMD-0192", "CMD-0193", "CMD-0194");
        assertThat(vue.commandes()).extracting(CommandePrete::anciennete)
                .containsExactly("4 sem.", "3 sem.", null, null, null, null);
        assertThat(vue.commandes().getFirst().poids()).isEqualTo("82 kg");
        assertThat(vue.retenues()).isEqualTo(3);
        assertThat(vue.colis()).extracting(Colis::poids).containsExactly(34, 48, 44, 42, 60);
        assertThat(vue.piecesAEmballer()).extracting(p -> p.reference()).containsExactly("P-2058");
        assertThat(vue.erreurs()).containsExactly("Le colis 5 pèse 60 kg (maximum 50 kg).", "1 pièce reste à emballer.");
        assertThat(vue.validable()).isFalse();
    }

    @Test
    void preparer_pieceAEmballer_proposeLesColisDeSaCommandeEtUnNouveau() {
        var piece = service.preparer(etat).piecesAEmballer().getFirst();

        assertThat(piece.options()).extracting(Option::libelle).containsExactly("Colis 4", "Colis 5", "Nouveau colis");
        assertThat(piece.colisPropose()).isEqualTo("nouveau");   // 42 + 31 et 60 + 31 dépassent 50 kg
    }

    @Test
    void emballer_dansUnNouveauColis() {
        service.traiter(etat, "emballer-2058", RETENUES_MAQUETTE, Map.of("colisPiece2058", "nouveau"));

        PreparationLivraisonVue vue = service.preparer(etat);
        assertThat(vue.nombreColis()).isEqualTo(6);
        assertThat(vue.colis().getLast().pieces()).extracting(PieceColis::reference).containsExactly("P-2058");
        assertThat(vue.piecesAEmballer()).isEmpty();
    }

    @Test
    void emballer_colisDUneAutreCommande_creeUnNouveauColis() {
        int colisScierieMarty = service.preparer(etat).colis().getFirst().id();

        service.traiter(etat, "emballer-2058", RETENUES_MAQUETTE, Map.of("colisPiece2058", String.valueOf(colisScierieMarty)));

        PreparationLivraisonVue vue = service.preparer(etat);
        assertThat(vue.colis().getFirst().pieces()).hasSize(2);
        assertThat(vue.colis().getLast().commande()).isEqualTo("CMD-0189");
    }

    @Test
    void retirerPuisRegrouper_rendLaPreparationValidable() {
        service.traiter(etat, "retirer-2059", RETENUES_MAQUETTE, Map.of());
        assertThat(service.preparer(etat).piecesAEmballer()).extracting(p -> p.reference())
                .containsExactly("P-2058", "P-2059");

        service.traiter(etat, "emballer-2058", RETENUES_MAQUETTE, Map.of("colisPiece2058", "nouveau"));
        int nouveauColis = service.preparer(etat).colis().getLast().id();
        service.traiter(etat, "emballer-2059", RETENUES_MAQUETTE, Map.of("colisPiece2059", String.valueOf(nouveauColis)));

        PreparationLivraisonVue vue = service.preparer(etat);
        assertThat(vue.colis()).extracting(Colis::poids).containsExactly(34, 48, 44, 42, 42, 49);
        assertThat(vue.erreurs()).isEmpty();
        assertThat(vue.validable()).isTrue();
    }

    @Test
    void retirer_dernierePieceDuColis_supprimeLeColis() {
        service.traiter(etat, "retirer-2033", RETENUES_MAQUETTE, Map.of());

        PreparationLivraisonVue vue = service.preparer(etat);
        assertThat(vue.nombreColis()).isEqualTo(4);
        assertThat(vue.colis()).extracting(Colis::numero).containsExactly(1, 2, 3, 4);
    }

    @Test
    void retirerColis_sesPiecesSontAEmballerEtLaCommandeResteRetenue() {
        int colis5 = service.preparer(etat).colis().getLast().id();

        service.traiter(etat, "retirer-colis-" + colis5, RETENUES_MAQUETTE, Map.of());

        PreparationLivraisonVue vue = service.preparer(etat);
        assertThat(vue.nombreColis()).isEqualTo(4);
        assertThat(vue.retenues()).isEqualTo(3);
        assertThat(vue.piecesAEmballer()).extracting(p -> p.reference()).containsExactly("P-2057", "P-2058", "P-2059");
        assertThat(vue.erreurs()).containsExactly("3 pièces restent à emballer.");
    }

    @Test
    void decocherUneCommande_defaitSesColis() {
        service.traiter(etat, "actualiser", List.of(181, 186), Map.of());

        PreparationLivraisonVue vue = service.preparer(etat);
        assertThat(vue.retenues()).isEqualTo(2);
        assertThat(vue.colis()).extracting(Colis::commande).doesNotContain("CMD-0189");
        assertThat(vue.piecesAEmballer()).isEmpty();
        assertThat(vue.validable()).isTrue();
    }

    @Test
    void cocherUneCommande_sesPiecesSontAEmballer() {
        service.traiter(etat, "actualiser", List.of(181, 186, 189, 194), Map.of());

        assertThat(service.preparer(etat).piecesAEmballer()).extracting(p -> p.reference())
                .containsExactly("P-2058", "P-2081");
    }

    @Test
    void aucuneCommandeCochee_refuse() {
        service.traiter(etat, "actualiser", null, Map.of());

        assertThat(service.preparer(etat).erreurs()).containsExactly("Retenez au moins une commande.");
    }

    @Test
    void valider_reglesNonRespectees_resteSurLaPreparation() {
        ResultatPreparation resultat = service.traiter(etat, "valider", RETENUES_MAQUETTE, Map.of());

        assertThat(resultat.redirection()).isEqualTo(PreparationLivraisonService.URL_PREPARATION);
        assertThat(resultat.message().type()).isEqualTo("erreur");
        assertThat(service.preparer(etat).nombreColis()).isEqualTo(5);
    }

    @Test
    void valider_conforme_retourneALaListeEtRepartDeZero() {
        service.traiter(etat, "actualiser", List.of(181, 186), Map.of());

        ResultatPreparation resultat = service.traiter(etat, "valider", List.of(181, 186), Map.of());

        assertThat(resultat.redirection()).isEqualTo(PreparationLivraisonService.URL_COMMANDES);
        assertThat(resultat.message().type()).isEqualTo("succes");
        assertThat(resultat.message().texte()).contains("3 colis", "126 kg", "2 commandes passent");
        assertThat(service.preparer(etat).retenues()).isEqualTo(3);   // nouvelle préparation d'exemple
    }

    @Test
    void erreurs_plusDeHuitColis() {
        List<Colis> neuf = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            neuf.add(new Colis(i, i, "CMD-0181", "Scierie Marty", List.of(), 10, false));
        }

        assertThat(PreparationLivraisonService.erreurs(1, neuf, 0))
                .containsExactly("Le camion emporte au plus 8 colis : 1 colis est en trop.");
    }

    @Test
    void actionInconnue_neChangeRien() {
        service.traiter(etat, "n-importe-quoi", RETENUES_MAQUETTE, Map.of());

        assertThat(service.preparer(etat).nombreColis()).isEqualTo(5);
    }
}
