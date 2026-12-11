package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.ListeCatalogueVue;
import com.tgv.tgv_workfloor.dto.Onglet;
import com.tgv.tgv_workfloor.dto.PieceFormulaire;
import com.tgv.tgv_workfloor.exception.PieceIntrouvableException;
import com.tgv.tgv_workfloor.exception.PieceNonSupprimableException;
import com.tgv.tgv_workfloor.exception.PieceVerrouilleeException;
import com.tgv.tgv_workfloor.exception.ReferenceDejaUtiliseeException;
import com.tgv.tgv_workfloor.repository.PieceCatalogueRepository;

import jakarta.persistence.EntityManager;

/**
 * Catalogue des pièces lu et enregistré en base (profil test : H2, schéma généré depuis les entités).
 * Chaque test travaille dans une transaction annulée à la fin.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CatalogueServiceTest {

    @Autowired
    private CatalogueService service;

    @Autowired
    private PieceCatalogueRepository pieceRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void lister_baseVide_unePageSansPiece() {
        ListeCatalogueVue liste = service.lister(null, null, 3);

        assertThat(liste.pieces()).isEmpty();
        assertThat(liste.page()).isEqualTo(1);
        assertThat(liste.pages()).isEqualTo(1);
        assertThat(liste.onglets()).extracting(Onglet::nombre).containsExactly(0L, 0L, 0L);
    }

    @Test
    void lister_trieParReferenceEtPagineParHuit() {
        for (int i = 1; i <= 10; i++) {
            piece("CAT-%02d".formatted(i), "Pièce %02d".formatted(i), "10");
        }

        ListeCatalogueVue page1 = service.lister(null, null, 1);
        ListeCatalogueVue page9 = service.lister(null, null, 9);

        assertThat(page1.pieces()).extracting(ListeCatalogueVue.Ligne::reference)
                .containsExactly("CAT-01", "CAT-02", "CAT-03", "CAT-04", "CAT-05", "CAT-06", "CAT-07", "CAT-08");
        assertThat(page1.pages()).isEqualTo(2);
        assertThat(page9.page()).isEqualTo(2);
        assertThat(page9.pieces()).extracting(ListeCatalogueVue.Ligne::reference)
                .containsExactly("CAT-09", "CAT-10");
    }

    @Test
    void lister_rechercheSurLaReferenceOuLaDesignation_insensibleALaCasse() {
        piece("CAT-101", "Platine de fixation", "18");
        piece("CAT-102", "Équerre renforcée 200 mm", "4.5");

        assertThat(service.lister("  cat-102 ", null, 1).pieces())
                .extracting(ListeCatalogueVue.Ligne::designation).containsExactly("Équerre renforcée 200 mm");
        assertThat(service.lister("équerre", null, 1).pieces())
                .extracting(ListeCatalogueVue.Ligne::reference).containsExactly("CAT-102");
        assertThat(service.lister("équerre", null, 1).recherche()).isEqualTo("équerre");
        // %, _ sont cherchés tels quels, pas comme jokers
        assertThat(service.lister("%", null, 1).pieces()).isEmpty();
    }

    @Test
    void lister_onglets_separentLesPiecesSurCommandeNonLivree() {
        int libre = piece("CAT-101", "Platine de fixation", "18");
        int enCours = piece("CAT-102", "Garde-corps 2,5 m", "42");
        int partielle = piece("CAT-103", "Timon de remorque", "48");

        int livree = commande(libre, "LIVREE");
        int fabrication = commande(enCours, "EN_FABRICATION");
        commande(enCours, "LIVREE");
        commande(partielle, "PARTIELLEMENT_LIVREE");

        ListeCatalogueVue toutes = service.lister(null, null, 1);
        assertThat(toutes.onglets()).extracting(Onglet::nombre).containsExactly(3L, 1L, 2L);
        assertThat(toutes.pieces()).extracting(ListeCatalogueVue.Ligne::verrouillee)
                .containsExactly(false, true, true);

        assertThat(service.lister(null, CatalogueService.FILTRE_MODIFIABLES, 1).pieces())
                .extracting(ListeCatalogueVue.Ligne::reference).containsExactly("CAT-101");
        assertThat(service.lister(null, CatalogueService.FILTRE_COMMANDE, 1).pieces())
                .extracting(ListeCatalogueVue.Ligne::reference).containsExactly("CAT-102", "CAT-103");

        // la commande affichée est la plus ancienne non livrée, pas la commande livrée
        ListeCatalogueVue.Ligne ligne = service.trouver(enCours);
        assertThat(ligne.commande()).isEqualTo("CMD-%04d".formatted(fabrication));
        assertThat(ligne.commandeId()).isEqualTo(fabrication);
        assertThat(ligne.commande()).isNotEqualTo("CMD-%04d".formatted(livree));
    }

    @Test
    void trouver_pieceRetiree_introuvable() {
        int id = piece("CAT-101", "Platine de fixation", "18");
        jdbc.update("UPDATE PIECE_CATALOGUE SET actif = FALSE WHERE id_piece_catalogue = ?", id);

        assertThatThrownBy(() -> service.trouver(id)).isInstanceOf(PieceIntrouvableException.class);
    }

    @Test
    void enregistrer_creation_nettoieLesSaisiesEtEcritEnBase() {
        String designation = service.enregistrer(formulaire(null, "  CAT-110 ", "  Platine   de fixation ", "18"));

        assertThat(designation).isEqualTo("Platine de fixation");
        ListeCatalogueVue.Ligne ligne = service.lister("cat-110", null, 1).pieces().getFirst();
        assertThat(ligne.reference()).isEqualTo("CAT-110");
        assertThat(ligne.poids()).isEqualTo("18 kg");
        assertThat(pieceRepository.findById(ligne.id()).orElseThrow().isActif()).isTrue();
    }

    @Test
    void enregistrer_referenceDejaUtilisee_refuseSansEcriture() {
        piece("CAT-101", "Platine de fixation", "18");

        assertThatThrownBy(() -> service.enregistrer(formulaire(null, "cat-101", "Doublon", "5")))
                .isInstanceOf(ReferenceDejaUtiliseeException.class)
                .hasMessage("La référence cat-101 est déjà utilisée par une autre pièce.");
    }

    @Test
    void enregistrer_modification_gardeSaPropreReferenceEtMetAJour() {
        int id = piece("CAT-101", "Platine de fixation", "18");
        int autre = piece("CAT-102", "Équerre", "4.5");

        assertThat(service.enregistrer(formulaire(id, "CAT-101", "Platine renforcée", "20")))
                .isEqualTo("Platine renforcée");
        assertThatThrownBy(() -> service.enregistrer(formulaire(id, "CAT-102", "Platine renforcée", "20")))
                .isInstanceOf(ReferenceDejaUtiliseeException.class);

        relireDepuisLaBase();
        ListeCatalogueVue.Ligne ligne = service.trouver(id);
        assertThat(ligne.designation()).isEqualTo("Platine renforcée");
        assertThat(ligne.poids()).isEqualTo("20 kg");
        assertThat(service.trouver(autre).reference()).isEqualTo("CAT-102");
    }

    @Test
    void enregistrer_pieceSurCommandeNonLivree_refuse() {
        int id = piece("CAT-101", "Platine de fixation", "18");
        commande(id, "EN_FABRICATION");

        assertThatThrownBy(() -> service.enregistrer(formulaire(id, "CAT-101", "Platine renforcée", "20")))
                .isInstanceOf(PieceVerrouilleeException.class);

        relireDepuisLaBase();
        assertThat(service.trouver(id).designation()).isEqualTo("Platine de fixation");
    }

    @Test
    void supprimer_desactiveLaPieceSansPerdreLHistorique() {
        int id = piece("CAT-101", "Platine de fixation", "18");

        assertThat(service.supprimer(id)).isEqualTo("Platine de fixation");

        relireDepuisLaBase();
        assertThat(pieceRepository.findById(id).orElseThrow().isActif()).isFalse();
        assertThat(service.lister(null, null, 1).pieces()).isEmpty();
    }

    @Test
    void supprimer_pieceSurCommandeNonLivree_refuseEtGardeLaPiece() {
        int id = piece("CAT-101", "Platine de fixation", "18");
        int idCommande = commande(id, "EN_FABRICATION");

        assertThatThrownBy(() -> service.supprimer(id))
                .isInstanceOf(PieceNonSupprimableException.class)
                .hasMessage("« Platine de fixation » figure sur la commande CMD-%04d, pas encore livrée : "
                        .formatted(idCommande) + "elle ne peut être ni modifiée ni supprimée.");
        assertThat(pieceRepository.findById(id).orElseThrow().isActif()).isTrue();
    }

    @Test
    void poidsAffiche_sansDecimalesInutiles() {
        assertThat(CatalogueService.poidsAffiche(new BigDecimal("18.00"))).isEqualTo("18 kg");
        assertThat(CatalogueService.poidsAffiche(new BigDecimal("4.50"))).isEqualTo("4,5 kg");
    }

    /** Crée une pièce active et renvoie son identifiant. */
    private int piece(String reference, String designation, String poids) {
        jdbc.update("INSERT INTO PIECE_CATALOGUE (reference, designation, poids, actif) VALUES (?, ?, ?, TRUE)",
                reference, designation, new BigDecimal(poids));
        return jdbc.queryForObject("SELECT id_piece_catalogue FROM PIECE_CATALOGUE WHERE reference = ?",
                Integer.class, reference);
    }

    /** Crée une commande contenant la pièce, avec son état, et renvoie l'identifiant de la commande. */
    private int commande(int idPiece, String etat) {
        Integer idClient = jdbc.queryForObject("SELECT COALESCE(MAX(id_client), 0) FROM CLIENT", Integer.class);
        if (idClient == 0) {
            jdbc.update("INSERT INTO CLIENT (nom_client, telephone, adresse_numero_voie, adresse_code_postal,"
                    + " adresse_ville) VALUES ('Client test', '0565000000', '1 rue du Test', '12000', 'Rodez')");
            idClient = jdbc.queryForObject("SELECT MAX(id_client) FROM CLIENT", Integer.class);
        }
        jdbc.update("INSERT INTO COMMANDE (id_client, date_saisie, date_prevue, etat) "
                + "VALUES (?, CURRENT_TIMESTAMP, CURRENT_DATE, ?)", idClient, etat);
        Integer idCommande = jdbc.queryForObject("SELECT MAX(id_commande) FROM COMMANDE", Integer.class);
        jdbc.update("INSERT INTO EXEMPLAIRE (id_commande, id_piece_catalogue, etat) VALUES (?, ?, 'A_FAIRE')",
                idCommande, idPiece);
        return idCommande;
    }

    private static PieceFormulaire formulaire(Integer id, String reference, String designation, String poids) {
        PieceFormulaire formulaire = new PieceFormulaire();
        formulaire.setId(id);
        formulaire.setReference(reference);
        formulaire.setDesignation(designation);
        formulaire.setPoids(new BigDecimal(poids));
        return formulaire;
    }

    /** Écrit les modifications en attente et oublie les entités chargées : la lecture suivante vient de la base. */
    private void relireDepuisLaBase() {
        entityManager.flush();
        entityManager.clear();
    }
}
