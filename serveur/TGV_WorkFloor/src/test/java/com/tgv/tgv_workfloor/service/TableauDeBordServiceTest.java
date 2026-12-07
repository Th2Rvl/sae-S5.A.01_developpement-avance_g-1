package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.TableauDeBordVue;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.BonRecu;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.CommandeLivraison;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Indicateur;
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
 * Tableau de bord calculé depuis la base (profil test : H2, schéma généré depuis les entités).
 * Chaque test insère ses données dans une transaction annulée à la fin.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TableauDeBordServiceTest {

    /** Jeudi : la prochaine livraison est ce jour-là. */
    private static final LocalDate JEUDI_1_OCTOBRE = LocalDate.of(2026, 10, 1);

    @Autowired
    private TableauDeBordService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void obtenir_baseVide_afficheDesIndicateursAZeroSansTournee() {
        TableauDeBordVue vue = service.obtenir(JEUDI_1_OCTOBRE);

        assertThat(vue.indicateurs()).extracting(Indicateur::valeur).containsExactly("—", "0", "0", "0");
        assertThat(vue.indicateurs().get(0).detail()).isEqualTo("aucune tournée aujourd’hui");
        assertThat(vue.livraison().titre()).isEqualTo("Livraison du jeudi 1 octobre");
        assertThat(vue.livraison().commandes()).isEmpty();
        assertThat(vue.tournee()).isNull();
    }

    @Test
    void obtenir_indicateurs_compteLesExemplairesEtLaTourneeDuJour() {
        insererJeuDeDonnees();

        TableauDeBordVue vue = service.obtenir(JEUDI_1_OCTOBRE);

        assertThat(vue.indicateurs()).extracting(Indicateur::libelle, Indicateur::valeur, Indicateur::detail)
                .containsExactly(
                        tuple("Tournée du jour", "2 / 3", "arrêts livrés · 72,1 km"),
                        tuple("Pièces à faire", "2", "dont 2 pour le 01/10"),
                        tuple("En fabrication", "1", "sur 1 commande"),
                        tuple("Fabriquées, à livrer", "3", "dont 3 pour le 01/10"));
    }

    @Test
    void obtenir_livraison_listeLesCommandesDuJeudiAvecLeurAvancement() {
        insererJeuDeDonnees();

        TableauDeBordVue vue = service.obtenir(LocalDate.of(2026, 9, 29));   // mardi : livraison du jeudi 1er

        assertThat(vue.livraison().titre()).isEqualTo("Livraison du jeudi 1 octobre");
        assertThat(vue.livraison().commandes())
                .extracting(CommandeLivraison::reference, CommandeLivraison::client,
                        CommandeLivraison::piecesFabriquees, CommandeLivraison::piecesTotal, CommandeLivraison::etat)
                .containsExactly(
                        tuple("CMD-0191", "Bâti-Rouergue", 1, 3, "En préparation"),
                        tuple("CMD-0193", "SARL Vabre Agri", 2, 2, "Prête"));
    }

    @Test
    void obtenir_tourneeEnCours_donneLeProchainArretEtLesDerniersBonsRecus() {
        insererJeuDeDonnees();

        TableauDeBordVue.Tournee tournee = service.obtenir(JEUDI_1_OCTOBRE).tournee();

        assertThat(tournee).isNotNull();
        assertThat(tournee.statut()).isEqualTo("En cours");
        assertThat(tournee.progression()).isEqualTo("Arrêt 3 sur 3 · Hydro Aveyron, Rodez");
        assertThat(tournee.arretsLivres()).isEqualTo(2);
        assertThat(tournee.arretsTotal()).isEqualTo(3);
        // seuls les bons reçus par le serveur, du plus récent au plus ancien
        assertThat(tournee.bons()).extracting(BonRecu::reference, BonRecu::client, BonRecu::statut)
                .containsExactly(
                        tuple("BL-20261001-002", "SARL Vabre Agri", "Client absent"),
                        tuple("BL-20261001-001", "Bâti-Rouergue", "Conforme"));
    }

    /**
     * Livraison du jeudi 1er octobre : CMD-0191 (1 pièce fabriquée sur 3) et CMD-0193 (2 sur 2) ;
     * CMD-0195 pour le 8 octobre (1 pièce en fabrication). Tournée du 1er en cours : 2 arrêts clients sur 3 passés, puis retour à l'atelier.
     */
    private void insererJeuDeDonnees() {
        jdbc.update("INSERT INTO UTILISATEUR (id_utilisateur, login, mot_de_passe, nom, prenom, id_role, actif) "
                + "VALUES (50, 'livreur', 'x', 'Durand', 'Paul', ?, TRUE)", new RoleConverter().convertToDatabaseColumn(Role.LIVREUR));
        jdbc.update("INSERT INTO CAMION (id_camion, immatriculation, capacite_max_poids, capacite_max_nb_colis) "
                + "VALUES (1, 'AB-123-CD', 1500.00, 8)");
        jdbc.update("INSERT INTO ATELIER (id_atelier, nom_atelier, adresse) VALUES (1, 'Atelier T.G.V', 'Rodez')");
        client(1, "Bâti-Rouergue", "Olemps");
        client(2, "SARL Vabre Agri", "Luc-la-Primaube");
        client(3, "Hydro Aveyron", "Rodez");
        jdbc.update("INSERT INTO PIECE_CATALOGUE (id_piece_catalogue, reference, designation, poids, actif) "
                + "VALUES (1, 'CAT-101', 'Platine de fixation', 18.00, TRUE)");

        commande(191, 1, "2026-10-01", "EN_FABRICATION");
        commande(193, 2, "2026-10-01", "PRETE_A_LIVRER");
        commande(195, 3, "2026-10-08", "EN_FABRICATION");
        exemplaire(1, 191, "FABRIQUEE");
        exemplaire(2, 191, "A_FAIRE");
        exemplaire(3, 191, "A_FAIRE");
        exemplaire(4, 193, "FABRIQUEE");
        exemplaire(5, 193, "FABRIQUEE");
        exemplaire(6, 195, "EN_FABRICATION");

        jdbc.update("INSERT INTO TOURNEE (id_tournee, id_livreur, id_camion, id_atelier_depart, date_tournee, "
                + "id_statut_tournee, id_algorithme, distance_km) VALUES (10, 50, 1, 1, '2026-10-01', ?, ?, 72.10)",
                new StatutTourneeConverter().convertToDatabaseColumn(StatutTournee.EN_COURS),
                new AlgorithmeTourneeConverter().convertToDatabaseColumn(AlgorithmeTournee.APPROCHE));
        etape(1, 1, "CLIENT", 1, "2026-10-01 08:40:00");
        etape(2, 2, "CLIENT", 2, "2026-10-01 09:05:00");
        etape(3, 3, "CLIENT", 3, null);
        jdbc.update("INSERT INTO ETAPE (id_etape, id_tournee, ordre, id_type_etape) VALUES (4, 10, 4, ?)",
                new TypeEtapeConverter().convertToDatabaseColumn(TypeEtape.ATELIER));

        colis(1, 191, 1, "LIVRE", "2026-10-01 08:41:00", true);
        colis(2, 193, 2, "CLIENT_ABSENT", "2026-10-01 09:06:00", true);
        colis(3, 191, 1, "LIVRE", "2026-10-01 08:42:00", false);          // bon pas encore reçu par le serveur
    }

    private void client(int id, String nom, String ville) {
        jdbc.update("INSERT INTO CLIENT (id_client, nom_client, telephone, adresse_numero_voie, adresse_code_postal, "
                + "adresse_ville) VALUES (?, ?, '0565000000', '1 rue', '12000', ?)", id, nom, ville);
    }

    private void commande(int id, int idClient, String datePrevue, String etat) {
        jdbc.update("INSERT INTO COMMANDE (id_commande, id_client, date_saisie, date_prevue, id_etat_commande) "
                + "VALUES (?, ?, '2026-09-20 10:00:00', ?, ?)", id, idClient, datePrevue,
                new EtatCommandeConverter().convertToDatabaseColumn(EtatCommande.valueOf(etat)));
    }

    private void exemplaire(int id, int idCommande, String etat) {
        jdbc.update("INSERT INTO EXEMPLAIRE (id_exemplaire, id_commande, id_piece_catalogue, id_etat_exemplaire) "
                + "VALUES (?, ?, 1, ?)", id, idCommande,
                new EtatExemplaireConverter().convertToDatabaseColumn(EtatExemplaire.valueOf(etat)));
    }

    private void etape(int id, int ordre, String type, int idClient, String passage) {
        jdbc.update("INSERT INTO ETAPE (id_etape, id_tournee, ordre, id_type_etape, id_client, heure_passage) "
                + "VALUES (?, 10, ?, ?, ?, ?)", id, ordre,
                new TypeEtapeConverter().convertToDatabaseColumn(TypeEtape.valueOf(type)), idClient, passage);
    }

    private void colis(int id, int idCommande, int idEtape, String statut, String dateBon, boolean synchronise) {
        jdbc.update("INSERT INTO COLIS (id_colis, id_commande, id_tournee, id_etape, id_statut_livraison, date_bon, "
                + "bon_synchronise) VALUES (?, ?, 10, ?, ?, ?, ?)", id, idCommande, idEtape,
                new StatutLivraisonConverter().convertToDatabaseColumn(StatutLivraison.valueOf(statut)), dateBon, synchronise);
    }
}
