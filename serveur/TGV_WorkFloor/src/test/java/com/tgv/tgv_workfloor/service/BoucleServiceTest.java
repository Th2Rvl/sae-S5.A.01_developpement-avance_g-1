package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.BouclesVue;
import com.tgv.tgv_workfloor.exception.BoucleIntrouvableException;
import com.tgv.tgv_workfloor.model.converter.AlgorithmeTourneeConverter;
import com.tgv.tgv_workfloor.model.converter.EtatCommandeConverter;
import com.tgv.tgv_workfloor.model.converter.EtatExemplaireConverter;
import com.tgv.tgv_workfloor.model.converter.RoleConverter;
import com.tgv.tgv_workfloor.model.converter.StatutLivraisonConverter;
import com.tgv.tgv_workfloor.model.converter.StatutTourneeConverter;
import com.tgv.tgv_workfloor.model.converter.TypeEtapeConverter;
import com.tgv.tgv_workfloor.model.enums.AlgorithmeTournee;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;
import com.tgv.tgv_workfloor.model.enums.Role;
import com.tgv.tgv_workfloor.model.enums.StatutLivraison;
import com.tgv.tgv_workfloor.model.enums.StatutTournee;
import com.tgv.tgv_workfloor.model.enums.TypeEtape;

/**
 * Boucles de livraison lues en base (profil test : H2, schéma généré depuis les entités).
 * Chaque test insère ses données dans une transaction annulée à la fin.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BoucleServiceTest {

    @Autowired
    private BoucleService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void page_baseVide_aucuneBoucle() {
        BouclesVue vue = service.page(null);

        assertThat(vue.boucles()).isEmpty();
        assertThat(vue.boucle()).isNull();
    }

    @Test
    void page_sansIdentifiant_afficheLaTourneeEnCoursEtListeToutesLesTournees() {
        insererJeuDeDonnees();

        BouclesVue vue = service.page(null);

        assertThat(vue.boucles())
                .extracting(BouclesVue.Resume::id, BouclesVue.Resume::date, BouclesVue.Resume::distance,
                        BouclesVue.Resume::nbArrets, BouclesVue.Resume::methode, BouclesVue.Resume::selectionnee)
                .containsExactly(
                        tuple(10, "Jeudi 1 octobre 2026", "72,1 km", 3, "Approchée — algorithme maison", true),
                        tuple(11, "Jeudi 24 septembre 2026", "—", 2, "Saisie manuelle", false));
        assertThat(vue.boucles().getFirst().statut().libelle()).isEqualTo("En cours");
    }

    @Test
    void page_detail_chiffresArretsEtRetourAvecTrajetsRamenesALaDistanceTotale() {
        insererJeuDeDonnees();

        BouclesVue.Detail boucle = service.page(null).boucle();

        assertThat(boucle.titre()).isEqualTo("Boucle du jeudi 1 octobre 2026");
        assertThat(boucle.distance()).isEqualTo("72,1 km");
        assertThat(boucle.nbArrets()).isEqualTo(3);
        assertThat(boucle.nbColis()).isEqualTo(4);
        assertThat(boucle.poids()).isEqualTo("66\u00A0kg");
        assertThat(boucle.precision()).isEqualTo("Approchée");
        assertThat(boucle.outil()).isEqualTo("algorithme maison");
        assertThat(boucle.atelier().libelle()).isEqualTo("Atelier T.G.V");
        assertThat(boucle.arrets())
                .extracting(BouclesVue.Arret::numero, BouclesVue.Arret::libelle, BouclesVue.Arret::ville,
                        BouclesVue.Arret::colis)
                .containsExactly(
                        tuple(1, "Garage Fabre PL", "Sébazac-Concourès", 1),
                        tuple(2, "Métallerie Causse", "Onet-le-Château", 2),
                        tuple(3, "Hydro Aveyron", "Rodez", 1));
        assertThat(boucle.retour().libelle()).isEqualTo("Retour atelier");
        assertThat(boucle.retour().ville()).isEqualTo("Rodez");
        // les trajets estimés s'additionnent jusqu'à la distance totale enregistrée
        assertThat(boucle.retour().cumul()).isEqualTo("72,1 km");
    }

    @Test
    void page_positionManquante_trajetsNonAffiches() {
        insererJeuDeDonnees();

        BouclesVue.Detail boucle = service.page(11).boucle();

        assertThat(boucle.distance()).isEqualTo("—");
        assertThat(boucle.precision()).isEqualTo("Manuelle");
        assertThat(boucle.arrets()).extracting(BouclesVue.Arret::trajet).containsOnly("—");
        assertThat(boucle.retour().cumul()).isEqualTo("—");
        assertThat(service.page(11).boucles()).extracting(BouclesVue.Resume::selectionnee).containsExactly(false, true);
    }

    @Test
    void page_identifiantInconnu_introuvable() {
        assertThatThrownBy(() -> service.page(999)).isInstanceOf(BoucleIntrouvableException.class);
    }

    @Test
    void trajetsEstimes_ramenesAuProrataDeLaDistanceTotale() {
        List<Double[]> points = List.of(new Double[] {44.3422, 2.5537}, new Double[] {44.4053, 2.6030},
                new Double[] {44.3422, 2.5537});

        double[] trajets = BoucleService.trajetsEstimes(points, new BigDecimal("20.00"));

        assertThat(Arrays.stream(trajets).sum()).isCloseTo(20.0, Offset.offset(1e-9));
        assertThat(trajets[0]).isCloseTo(trajets[1], Offset.offset(1e-9));
    }

    @Test
    void volDOiseau_rodezSebazac_environHuitKilometres() {
        double distance = BoucleService.volDOiseau(new Double[] {44.3422, 2.5537}, new Double[] {44.4053, 2.6030});

        assertThat(distance).isBetween(7.5, 8.5);
    }

    /**
     * Tournée 10 du jeudi 1er octobre, EN_COURS : 3 arrêts puis retour à l'atelier, 4 colis (66 kg).
     * Tournée 11 du 24 septembre, TERMINEE, saisie à la main, sans distance ; Scierie Marty n'a pas de position.
     */
    private void insererJeuDeDonnees() {
        jdbc.update("INSERT INTO UTILISATEUR (id_utilisateur, login, mot_de_passe, nom, prenom, id_role, actif) "
                + "VALUES (50, 'livreur', 'x', 'Durand', 'Paul', ?, TRUE)", new RoleConverter().convertToDatabaseColumn(Role.LIVREUR));
        jdbc.update("INSERT INTO CAMION (id_camion, immatriculation, capacite_max_poids, capacite_max_nb_colis) "
                + "VALUES (1, 'AB-123-CD', 1500.00, 8)");
        jdbc.update("INSERT INTO ATELIER (id_atelier, nom_atelier, adresse, latitude, longitude) "
                + "VALUES (1, 'Atelier T.G.V', '3 rue des Artisans, 12000 Rodez', 44.342200, 2.553700)");
        client(1, "Garage Fabre PL", "Sébazac-Concourès", 44.4053, 2.6030);
        client(2, "Métallerie Causse", "Onet-le-Château", 44.3660, 2.5938);
        client(3, "Hydro Aveyron", "Rodez", 44.3510, 2.5745);
        client(4, "Scierie Marty", "Druelle", null, null);
        jdbc.update("INSERT INTO PIECE_CATALOGUE (id_piece_catalogue, reference, designation, poids, actif) "
                + "VALUES (1, 'CAT-101', 'Platine de fixation', 18.00, TRUE), (2, 'CAT-103', 'Lot de visserie', 6.00, TRUE)");

        tournee(10, "2026-10-01", StatutTournee.EN_COURS, AlgorithmeTournee.APPROCHE, new BigDecimal("72.10"));
        etapeClient(1, 10, 1, 1);
        etapeClient(2, 10, 2, 2);
        etapeClient(3, 10, 3, 3);
        jdbc.update("INSERT INTO ETAPE (id_etape, id_tournee, ordre, id_type_etape) VALUES (4, 10, 4, ?)",
                new TypeEtapeConverter().convertToDatabaseColumn(TypeEtape.ATELIER));

        tournee(11, "2026-09-24", StatutTournee.TERMINEE, AlgorithmeTournee.MANUEL, null);
        etapeClient(5, 11, 1, 4);
        etapeClient(6, 11, 2, 3);

        commande(100, 1);
        commande(101, 2);
        commande(102, 3);
        colis(1, 100, 1, 1);
        colis(2, 101, 2, 2);
        colis(3, 101, 2, 3);
        colis(4, 102, 3, 4);
        exemplaire(1, 100, 1, 1);      // 18 kg
        exemplaire(2, 101, 1, 2);      // 18 kg
        exemplaire(3, 101, 1, 3);      // 18 kg
        exemplaire(4, 102, 2, 4);      //  6 kg
        exemplaire(5, 102, 2, 4);      //  6 kg : 66 kg en tout
    }

    private void client(int id, String nom, String ville, Double latitude, Double longitude) {
        jdbc.update("INSERT INTO CLIENT (id_client, nom_client, telephone, adresse_numero_voie, adresse_code_postal, "
                + "adresse_ville, latitude, longitude) VALUES (?, ?, '0565000000', '1 rue', '12000', ?, ?, ?)",
                id, nom, ville, latitude, longitude);
    }

    private void tournee(int id, String date, StatutTournee statut, AlgorithmeTournee algorithme, BigDecimal distance) {
        jdbc.update("INSERT INTO TOURNEE (id_tournee, id_livreur, id_camion, id_atelier_depart, date_tournee, "
                + "id_statut_tournee, id_algorithme, distance_km) VALUES (?, 50, 1, 1, ?, ?, ?, ?)",
                id, date, new StatutTourneeConverter().convertToDatabaseColumn(statut),
                new AlgorithmeTourneeConverter().convertToDatabaseColumn(algorithme), distance);
    }

    private void etapeClient(int id, int idTournee, int ordre, int idClient) {
        jdbc.update("INSERT INTO ETAPE (id_etape, id_tournee, ordre, id_type_etape, id_client) VALUES (?, ?, ?, ?, ?)",
                id, idTournee, ordre, new TypeEtapeConverter().convertToDatabaseColumn(TypeEtape.CLIENT), idClient);
    }

    private void commande(int id, int idClient) {
        jdbc.update("INSERT INTO COMMANDE (id_commande, id_client, date_saisie, date_prevue, id_etat_commande) "
                + "VALUES (?, ?, '2026-09-20 10:00:00', '2026-10-01', ?)", id, idClient,
                new EtatCommandeConverter().convertToDatabaseColumn(EtatCommande.EN_COURS_LIVRAISON));
    }

    private void colis(int id, int idCommande, int idEtape, int ordreChargement) {
        jdbc.update("INSERT INTO COLIS (id_colis, id_commande, id_tournee, id_etape, ordre_chargement, "
                + "id_statut_livraison, bon_synchronise) VALUES (?, ?, 10, ?, ?, ?, FALSE)", id, idCommande, idEtape,
                ordreChargement, new StatutLivraisonConverter().convertToDatabaseColumn(StatutLivraison.A_LIVRER));
    }

    private void exemplaire(int id, int idCommande, int idPiece, int idColis) {
        jdbc.update("INSERT INTO EXEMPLAIRE (id_exemplaire, id_commande, id_piece_catalogue, id_colis, "
                + "id_etat_exemplaire, date_fabrication) VALUES (?, ?, ?, ?, ?, '2026-09-28')", id, idCommande, idPiece,
                idColis, new EtatExemplaireConverter().convertToDatabaseColumn(EtatExemplaire.FABRIQUEE));
    }
}
