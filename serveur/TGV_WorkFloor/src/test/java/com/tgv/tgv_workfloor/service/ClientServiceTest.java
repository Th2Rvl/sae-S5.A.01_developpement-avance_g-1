package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.ClientFormulaire;
import com.tgv.tgv_workfloor.dto.ListeClientsVue;
import com.tgv.tgv_workfloor.exception.ClientIntrouvableException;
import com.tgv.tgv_workfloor.exception.ClientNonSupprimableException;
import com.tgv.tgv_workfloor.model.converter.EtatCommandeConverter;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;
import com.tgv.tgv_workfloor.repository.ClientRepository;

import jakarta.persistence.EntityManager;

/**
 * Clients lus et enregistrés en base (profil test : H2, schéma généré depuis les entités).
 * Chaque test travaille dans une transaction annulée à la fin.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClientServiceTest {

    @Autowired
    private ClientService service;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    /** Géocodage simulé : par défaut, aucune adresse n'est trouvée (Optional vide). */
    @MockitoBean
    private GeocodageService geocodage;

    @Test
    void lister_trieParNomEtCompteLesCommandes() {
        int marty = creer("Scierie Marty", "Druelle");
        creer("Bâti-Rouergue", "Olemps");
        creer("Hydro Aveyron", "Rodez");
        commande(marty);
        commande(marty);

        ListeClientsVue liste = service.lister(null, 1);

        assertThat(liste.clients()).extracting(ListeClientsVue.Ligne::nom)
                .containsExactly("Bâti-Rouergue", "Hydro Aveyron", "Scierie Marty");
        assertThat(liste.clients()).extracting(ListeClientsVue.Ligne::commandes).containsExactly(0L, 0L, 2L);
        assertThat(liste.total()).isEqualTo(3);
        assertThat(liste.recherche()).isNull();
    }

    @Test
    void lister_rechercheSurLeNomOuLaVille_insensibleALaCasse() {
        creer("Scierie Marty", "Druelle");
        creer("Hydro Aveyron", "Rodez");
        creer("Garage Fabre PL", "Sébazac-Concourès");

        assertThat(service.lister("  RODEZ ", 1).clients()).extracting(ListeClientsVue.Ligne::nom)
                .containsExactly("Hydro Aveyron");
        assertThat(service.lister("marty", 1).clients()).extracting(ListeClientsVue.Ligne::nom)
                .containsExactly("Scierie Marty");
        assertThat(service.lister("rodez", 1).recherche()).isEqualTo("rodez");
        // %, _ sont cherchés tels quels, pas comme jokers
        assertThat(service.lister("%", 1).clients()).isEmpty();
    }

    @Test
    void lister_paginationParHuit_pageHorsBornesRameneeALaDerniere() {
        for (int i = 1; i <= 10; i++) {
            creer("Client %02d".formatted(i), "Rodez");
        }

        ListeClientsVue page1 = service.lister(null, 1);
        ListeClientsVue page9 = service.lister(null, 9);

        assertThat(page1.clients()).hasSize(ClientService.TAILLE_PAGE);
        assertThat(page1.pages()).isEqualTo(2);
        assertThat(page9.page()).isEqualTo(2);
        assertThat(page9.clients()).extracting(ListeClientsVue.Ligne::nom).containsExactly("Client 09", "Client 10");
    }

    @Test
    void lister_baseVide_unePageSansClient() {
        ListeClientsVue liste = service.lister(null, 3);

        assertThat(liste.clients()).isEmpty();
        assertThat(liste.page()).isEqualTo(1);
        assertThat(liste.pages()).isEqualTo(1);
    }

    @Test
    void enregistrer_creation_nettoieLesSaisies() {
        ClientFormulaire formulaire = formulaire(null, "  Scierie   Marty ", "0565421890", " ");

        String nom = service.enregistrer(formulaire).nom();

        assertThat(nom).isEqualTo("Scierie Marty");
        ListeClientsVue.Ligne ligne = service.lister("marty", 1).clients().getFirst();
        assertThat(ligne.telephone()).isEqualTo("05 65 42 18 90");
        assertThat(ligne.ville()).isEqualTo("12510 Druelle");
        assertThat(service.formulaire(ligne.id()).getEmail()).isNull();
    }

    @Test
    void enregistrer_creation_enregistreLaPositionDeLAdresse() {
        when(geocodage.localiser("12 rue des Forges", "12850", "Onet-le-Château"))
                .thenReturn(Optional.of(new GeocodageService.Coordonnees(new BigDecimal("44.366001"), new BigDecimal("2.593805"))));
        ClientFormulaire formulaire = formulaire(null, "Métallerie Causse", "0565774420", null);
        formulaire.setAdresseNumeroVoie("12 rue des Forges");
        formulaire.setCodePostal("12850");
        formulaire.setVille("Onet-le-Château");

        boolean localise = service.enregistrer(formulaire).localise();
        relireDepuisLaBase();

        assertThat(localise).isTrue();
        int id = service.lister("causse", 1).clients().getFirst().id();
        assertThat(clientRepository.findById(id).orElseThrow().getLatitude()).isEqualByComparingTo("44.366001");
        assertThat(clientRepository.findById(id).orElseThrow().getLongitude()).isEqualByComparingTo("2.593805");
    }

    @Test
    void enregistrer_adresseIntrouvable_enregistreSansPosition() {
        boolean localise = service.enregistrer(formulaire(null, "Scierie Marty", "0565421890", null)).localise();

        assertThat(localise).isFalse();
        assertThat(service.lister("marty", 1).clients()).hasSize(1);
    }

    @Test
    void enregistrer_modification_metAJourEtOublieLaPositionSiLAdresseChange() {
        int id = creerAvecPosition("Scierie Marty");

        ClientFormulaire formulaire = service.formulaire(id);
        formulaire.setNom("Scierie Marty SARL");
        formulaire.setAdresseNumeroVoie("3 chemin du Moulin");
        service.enregistrer(formulaire);
        relireDepuisLaBase();

        assertThat(service.trouver(id).nom()).isEqualTo("Scierie Marty SARL");
        assertThat(service.trouver(id).adresse()).isEqualTo("3 chemin du Moulin");
        assertThat(clientRepository.findById(id).orElseThrow().getLatitude()).isNull();
    }

    @Test
    void enregistrer_modificationSansChangerLAdresse_gardeLaPosition() {
        int id = creerAvecPosition("Scierie Marty");
        clearInvocations(geocodage);   // la création du client a déjà interrogé le géocodeur

        ClientFormulaire formulaire = service.formulaire(id);
        formulaire.setTelephone("05 65 00 00 01");
        service.enregistrer(formulaire);
        relireDepuisLaBase();

        assertThat(service.trouver(id).telephone()).isEqualTo("05 65 00 00 01");
        assertThat(clientRepository.findById(id).orElseThrow().getLatitude()).isEqualByComparingTo("44.364");
        // position déjà connue et adresse inchangée : pas de nouvelle demande au géocodeur
        verify(geocodage, never()).localiser(any(), any(), any());
    }

    @Test
    void enregistrer_clientInexistant_introuvable() {
        assertThatThrownBy(() -> service.enregistrer(formulaire(9999, "Fantôme", "0565000000", null)))
                .isInstanceOf(ClientIntrouvableException.class);
    }

    @Test
    void supprimer_sansCommande_supprimeLeClient() {
        int id = creer("Menuiserie Andrieu", "Baraqueville");

        assertThat(service.supprimer(id)).isEqualTo("Menuiserie Andrieu");
        assertThat(clientRepository.existsById(id)).isFalse();
    }

    @Test
    void supprimer_avecCommandes_refuseEtGardeLeClient() {
        int id = creer("Bâti-Rouergue", "Olemps");
        commande(id);
        commande(id);

        assertThatThrownBy(() -> service.supprimer(id))
                .isInstanceOf(ClientNonSupprimableException.class)
                .hasMessage("Impossible de supprimer « Bâti-Rouergue » : 2 commandes lui sont rattachées.");
        assertThat(clientRepository.existsById(id)).isTrue();
    }

    @Test
    void trouver_clientInexistant_introuvable() {
        assertThatThrownBy(() -> service.trouver(9999)).isInstanceOf(ClientIntrouvableException.class);
    }

    @Test
    void formaterTelephone_regroupeLesChiffresParDeux() {
        assertThat(ClientService.formaterTelephone("0565421890")).isEqualTo("05 65 42 18 90");
        assertThat(ClientService.formaterTelephone(" 05 65 42 18 90 ")).isEqualTo("05 65 42 18 90");
    }

    /** Crée un client par le service et renvoie son identifiant. */
    private int creer(String nom, String ville) {
        ClientFormulaire formulaire = formulaire(null, nom, "0565000000", null);
        formulaire.setVille(ville);
        service.enregistrer(formulaire);
        return service.lister(nom, 1).clients().getFirst().id();
    }

    /** Crée un client et lui donne une position, comme le ferait le calcul à partir de l'adresse. */
    private int creerAvecPosition(String nom) {
        int id = creer(nom, "Druelle");
        jdbc.update("UPDATE CLIENT SET latitude = 44.364, longitude = 2.501 WHERE id_client = ?", id);
        entityManager.clear();
        return id;
    }

    /** Écrit les modifications en attente et oublie les entités chargées : la lecture suivante vient de la base. */
    private void relireDepuisLaBase() {
        entityManager.flush();
        entityManager.clear();
    }

    private static ClientFormulaire formulaire(Integer id, String nom, String telephone, String email) {
        ClientFormulaire formulaire = new ClientFormulaire();
        formulaire.setId(id);
        formulaire.setNom(nom);
        formulaire.setTelephone(telephone);
        formulaire.setEmail(email);
        formulaire.setAdresseNumeroVoie("Lieu-dit La Roque");
        formulaire.setCodePostal("12510");
        formulaire.setVille("Druelle");
        return formulaire;
    }

    private void commande(int idClient) {
        clientRepository.flush();
        jdbc.update("INSERT INTO COMMANDE (id_client, date_saisie, date_prevue, id_etat_commande) "
                + "VALUES (?, '2026-09-20 10:00:00', '2026-10-01', ?)", idClient,
                new EtatCommandeConverter().convertToDatabaseColumn(EtatCommande.EN_FABRICATION));
    }
}
