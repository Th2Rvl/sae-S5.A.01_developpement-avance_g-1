package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.CommandeVue;
import com.tgv.tgv_workfloor.dto.CommandesVue;
import com.tgv.tgv_workfloor.dto.CommandesVue.LigneCommande;
import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.SaisieCommande;
import com.tgv.tgv_workfloor.exception.CommandeIntrouvableException;
import com.tgv.tgv_workfloor.exception.CommandeRefuseeException;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;

import jakarta.persistence.EntityManager;

/**
 * Commandes sur la base (profil test : H2, schéma généré depuis les entités) : liste filtrée (A5), détail (A6),
 * création (US03), modification et suppression (US04). Chaque test travaille dans une transaction annulée à la fin.
 * La date du jour est fixée au lundi 28 septembre 2026 : le jeudi suivant est le 1er octobre.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CommandeServiceTest {

    @TestConfiguration
    static class HorlogeFixe {
        @Bean
        @Primary
        Clock horlogeDeTest() {
            ZoneId rodez = ZoneId.of("Europe/Paris");
            return Clock.fixed(ZonedDateTime.of(2026, 9, 28, 10, 0, 0, 0, rodez).toInstant(), rodez);
        }
    }

    @Autowired
    private CommandeService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void insererJeuDeDonnees() {
        client(1, "Bâti-Rouergue", "Olemps");
        client(2, "SARL Vabre Agri", "Luc-la-Primaube");
        client(3, "Hydro Aveyron", "Rodez");
        jdbc.update("INSERT INTO PIECE_CATALOGUE (id_piece_catalogue, reference, designation, poids, actif) "
                + "VALUES (1, 'CAT-101', 'Platine de fixation', 18.00, TRUE)");

        commande(191, 1, "2026-10-01", "EN_FABRICATION");
        commande(193, 2, "2026-10-01", "PRETE_A_LIVRER");
        commande(183, 3, "2026-09-24", "EN_COURS_LIVRAISON");
        exemplaire(1, 191, "FABRIQUEE");
        exemplaire(2, 191, "A_FAIRE");
    }

    // ---------------------------------------------------------------- Liste (A5)

    @Test
    void lister_sansFiltre_deLaLivraisonLaPlusLointaineALaPlusProche() {
        CommandesVue vue = service.lister(null, null, null, 1);

        assertThat(vue.commandes()).extracting(LigneCommande::reference)
                .containsExactly("CMD-0193", "CMD-0191", "CMD-0183");
        LigneCommande cmd191 = vue.commandes().get(1);
        assertThat(cmd191.client()).isEqualTo("Bâti-Rouergue");
        assertThat(cmd191.livraisonPrevue()).isEqualTo("01/10/2026");
        assertThat(cmd191.piecesFabriquees()).isEqualTo(1);
        assertThat(cmd191.piecesTotal()).isEqualTo(2);
        assertThat(cmd191.poids()).isEqualTo("36 kg");
        assertThat(cmd191.etat()).isEqualTo("En préparation");
        assertThat(cmd191.etatTon()).isEqualTo("neutre");
        assertThat(vue.clients()).extracting(Option::libelle)
                .containsExactly("Bâti-Rouergue", "Hydro Aveyron", "SARL Vabre Agri");
    }

    @Test
    void lister_filtres_parEtatClientEtDate() {
        assertThat(service.lister(null, "PRETE_A_LIVRER", null, 1).commandes())
                .extracting(LigneCommande::reference).containsExactly("CMD-0193");
        assertThat(service.lister("1", null, null, 1).commandes())
                .extracting(LigneCommande::reference).containsExactly("CMD-0191");
        assertThat(service.lister(null, null, LocalDate.of(2026, 10, 1), 1).commandes())
                .extracting(LigneCommande::reference).containsExactly("CMD-0193", "CMD-0191");
        // une valeur inconnue n'applique aucun filtre
        assertThat(service.lister("abc", "INCONNU", null, 1).commandes()).hasSize(3);
    }

    @Test
    void lister_pagination_neufCommandesParPageEtFiltresConserves() {
        for (int id = 200; id < 210; id++) {
            commande(id, 1, "2026-10-08", "EN_FABRICATION");
        }

        CommandesVue page1 = service.lister("1", null, null, 1);
        CommandesVue page2 = service.lister("1", null, null, 2);

        assertThat(page1.commandes()).hasSize(9);
        assertThat(page1.pagination().totalPages()).isEqualTo(2);
        assertThat(page1.pagination().urlSuivante()).isEqualTo("/atelier/commandes?client=1&page=2");
        assertThat(page2.commandes()).hasSize(2);
        assertThat(page2.pagination().urlPrecedente()).isEqualTo("/atelier/commandes?client=1&page=1");
    }

    // ---------------------------------------------------------------- Détail (A6)

    @Test
    void obtenir_commandeModifiable_afficheSesPiecesEtLaSuppression() {
        CommandeVue vue = service.obtenir(191).orElseThrow();

        assertThat(vue.reference()).isEqualTo("CMD-0191");
        assertThat(vue.formulaire().client()).isEqualTo("1");
        assertThat(vue.formulaire().adresseClient()).isEqualTo("1 rue, 12000 Olemps");
        assertThat(vue.formulaire().livraisonPrevue()).isEqualTo("2026-10-01");
        assertThat(vue.formulaire().urlEnregistrement()).isEqualTo("/atelier/commandes/191");
        assertThat(vue.formulaire().urlSuppression()).isEqualTo("/atelier/commandes/191/suppression");
        assertThat(vue.pieces().poidsTotal()).isEqualTo("36 kg");
        assertThat(vue.pieces().lignes()).extracting(CommandeVue.LignePiece::etat).containsExactly("Fabriquée", "À faire");
    }

    @Test
    void obtenir_commandeEnLivraison_sansSuppressionEtCommandeInconnueVide() {
        assertThat(service.obtenir(183).orElseThrow().formulaire().urlSuppression()).isNull();
        assertThat(service.obtenir(999)).isEmpty();
    }

    @Test
    void nouvelle_proposeLeJeudiSuivant() {
        CommandeVue vue = service.nouvelle();

        assertThat(vue.reference()).isNull();
        assertThat(vue.formulaire().livraisonPrevue()).isEqualTo("2026-10-01");
        assertThat(vue.formulaire().urlEnregistrement()).isEqualTo("/atelier/commandes");
        assertThat(vue.formulaire().urlSuppression()).isNull();
    }

    // ---------------------------------------------------------------- Création (US03)

    @Test
    void creer_saisieValide_enregistreUneCommandeEnPreparation() {
        LigneCommande creee = service.creer(new SaisieCommande("3", "2026-10-08"));

        Map<String, Object> ligne = jdbc.queryForMap(
                "SELECT id_client, date_prevue, id_etat_commande, date_saisie FROM COMMANDE WHERE id_commande = ?",
                Integer.valueOf(creee.url().substring(creee.url().lastIndexOf('/') + 1)));
        assertThat(ligne.get("ID_CLIENT")).isEqualTo(3);
        assertThat(ligne.get("DATE_PREVUE").toString()).isEqualTo("2026-10-08");
        assertThat(ligne.get("ID_ETAT_COMMANDE")).isEqualTo(identifiant(EtatCommande.EN_FABRICATION));
        assertThat(ligne.get("DATE_SAISIE").toString()).startsWith("2026-09-28 10:00");
        assertThat(creee.client()).isEqualTo("Hydro Aveyron");
        assertThat(creee.etat()).isEqualTo("En préparation");
    }

    @Test
    void creer_saisieInvalide_rassembleToutesLesErreurs() {
        assertThatThrownBy(() -> service.creer(new SaisieCommande("", "2026-10-02")))
                .isInstanceOf(CommandeRefuseeException.class)
                .extracting(e -> ((CommandeRefuseeException) e).getErreurs())
                .asList()
                .containsExactly("Choisissez un client.", "Les livraisons ont lieu le jeudi : choisissez un jeudi.");

        assertThatThrownBy(() -> service.creer(new SaisieCommande("1", "2026-09-24")))
                .hasMessage("La date de livraison prévue est déjà passée.");
        assertThatThrownBy(() -> service.creer(new SaisieCommande("1", null)))
                .hasMessage("La date de livraison prévue est obligatoire.");
        assertThatThrownBy(() -> service.creer(new SaisieCommande("1", "01/10/2026")))
                .hasMessage("La date de livraison prévue est invalide.");
        assertThatThrownBy(() -> service.creer(new SaisieCommande("99", "2026-10-01")))
                .hasMessage("Choisissez un client.");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM COMMANDE", Integer.class)).isEqualTo(3);
    }

    @Test
    void saisieRefusee_conserveLesValeursSaisies() {
        CommandeVue vue = service.saisieRefusee(null, new SaisieCommande("2", "2026-10-02"));

        assertThat(vue.formulaire().client()).isEqualTo("2");
        assertThat(vue.formulaire().adresseClient()).isEqualTo("1 rue, 12000 Luc-la-Primaube");
        assertThat(vue.formulaire().livraisonPrevue()).isEqualTo("2026-10-02");
    }

    // ---------------------------------------------------------------- Modification et suppression (US04)

    @Test
    void modifier_commandeEnPreparation_enregistreClientEtDate() {
        LigneCommande modifiee = service.modifier(191, new SaisieCommande("2", "2026-10-08"));
        entityManager.flush();

        Map<String, Object> ligne = jdbc.queryForMap(
                "SELECT id_client, date_prevue, id_etat_commande FROM COMMANDE WHERE id_commande = 191");
        assertThat(ligne.get("ID_CLIENT")).isEqualTo(2);
        assertThat(ligne.get("DATE_PREVUE").toString()).isEqualTo("2026-10-08");
        assertThat(ligne.get("ID_ETAT_COMMANDE")).isEqualTo(identifiant(EtatCommande.EN_FABRICATION));
        assertThat(modifiee.reference()).isEqualTo("CMD-0191");
    }

    @Test
    void modifier_dateDejaPasseeInchangee_estAcceptee() {
        commande(190, 1, "2026-09-24", "EN_FABRICATION");

        service.modifier(190, new SaisieCommande("2", "2026-09-24"));
        entityManager.flush();

        assertThat(jdbc.queryForObject("SELECT id_client FROM COMMANDE WHERE id_commande = 190", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void modifier_commandeEnLivraison_estRefusee() {
        assertThatThrownBy(() -> service.modifier(183, new SaisieCommande("3", "2026-10-01")))
                .isInstanceOf(CommandeRefuseeException.class)
                .hasMessage("La commande CMD-0183 est « en livraison » : elle ne peut plus être modifiée.");
        assertThatThrownBy(() -> service.modifier(999, new SaisieCommande("3", "2026-10-01")))
                .isInstanceOf(CommandeIntrouvableException.class);
    }

    @Test
    void supprimer_commandeEnPreparation_supprimeAussiSesPieces() {
        assertThat(service.confirmerSuppression(191).reference()).isEqualTo("CMD-0191");

        String reference = service.supprimer(191);
        entityManager.flush();

        assertThat(reference).isEqualTo("CMD-0191");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM COMMANDE WHERE id_commande = 191", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM EXEMPLAIRE WHERE id_commande = 191", Integer.class)).isZero();
    }

    @Test
    void supprimer_commandeEnLivraison_estRefusee() {
        assertThatThrownBy(() -> service.confirmerSuppression(183))
                .hasMessage("La commande CMD-0183 est « en livraison » : elle ne peut plus être supprimée.");
        assertThatThrownBy(() -> service.supprimer(183)).isInstanceOf(CommandeRefuseeException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM COMMANDE WHERE id_commande = 183", Integer.class)).isOne();
    }

    // ---------------------------------------------------------------- Pièces d'une commande

    @Test
    void creer_avecPieces_creeUnExemplaireAFaireParPiece() {
        // Les identifiants des pièces d'exemple sont libérés : la base les réattribue.
        jdbc.update("DELETE FROM EXEMPLAIRE");

        LigneCommande creee = service.creer(new SaisieCommande("2", "2026-10-01", List.of(1, 1)));
        entityManager.flush();

        assertThat(creee.poids()).isEqualTo("36 kg");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM EXEMPLAIRE WHERE id_etat_exemplaire = ?",
                Integer.class, identifiant(EtatExemplaire.A_FAIRE))).isEqualTo(2);
    }

    @Test
    void ajouterPiece_commandePrete_repasseEnPreparation() {
        jdbc.update("DELETE FROM EXEMPLAIRE");

        assertThat(service.ajouterPiece(193, 1)).isEqualTo("Platine de fixation");
        entityManager.flush();

        assertThat(jdbc.queryForObject("SELECT id_etat_commande FROM COMMANDE WHERE id_commande = 193",
                Integer.class)).isEqualTo(identifiant(EtatCommande.EN_FABRICATION));
    }

    @Test
    void ajouterPiece_commandeEnLivraisonOuPieceInconnue_estRefuse() {
        assertThatThrownBy(() -> service.ajouterPiece(183, 1))
                .hasMessage("La commande CMD-0183 est « en livraison » : elle ne peut plus être complétée.");
        assertThatThrownBy(() -> service.ajouterPiece(191, 99)).hasMessage("Choisissez une pièce du catalogue.");
    }

    // ---------------------------------------------------------------- Données

    private void client(int id, String nom, String ville) {
        jdbc.update("INSERT INTO CLIENT (id_client, nom_client, telephone, adresse_numero_voie, adresse_code_postal, "
                + "adresse_ville) VALUES (?, ?, '0565000000', '1 rue', '12000', ?)", id, nom, ville);
    }

    /** Identifiant en base d'un état : position de l'enum + 1 (voir IdentifiantEnumConverter, migration V5). */
    private static int identifiant(Enum<?> etat) {
        return etat.ordinal() + 1;
    }

    private void commande(int id, int idClient, String datePrevue, String etat) {
        jdbc.update("INSERT INTO COMMANDE (id_commande, id_client, date_saisie, date_prevue, id_etat_commande) "
                + "VALUES (?, ?, '2026-09-20 10:00:00', ?, ?)", id, idClient, datePrevue,
                identifiant(EtatCommande.valueOf(etat)));
    }

    private void exemplaire(int id, int idCommande, String etat) {
        jdbc.update("INSERT INTO EXEMPLAIRE (id_exemplaire, id_commande, id_piece_catalogue, id_etat_exemplaire) "
                + "VALUES (?, ?, 1, ?)", id, idCommande, identifiant(EtatExemplaire.valueOf(etat)));
    }
}
