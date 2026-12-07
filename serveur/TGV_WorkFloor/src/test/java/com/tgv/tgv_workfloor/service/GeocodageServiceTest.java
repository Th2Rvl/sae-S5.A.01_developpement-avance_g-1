package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Géocodage par Nominatim (OpenStreetMap), sur un serveur simulé. */
class GeocodageServiceTest {

    private MockRestServiceServer serveur;
    private GeocodageService service;

    @BeforeEach
    void preparer() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://nominatim.test")
                .defaultHeader(HttpHeaders.USER_AGENT, "TGV-WorkFloor/test");
        serveur = MockRestServiceServer.bindTo(builder).build();
        service = new GeocodageService(builder.build(), true);
    }

    @Test
    void localiser_rechercheStructuree_renvoieLaPositionArrondie() {
        serveur.expect(requestTo(allOf(containsString("/search?"), containsString("street="),
                        containsString("postalcode=12850"), containsString("countrycodes=fr"), containsString("format=jsonv2"))))
                .andExpect(header(HttpHeaders.USER_AGENT, "TGV-WorkFloor/test"))
                .andRespond(withSuccess("[{\"lat\":\"44.36600123\",\"lon\":\"2.59380456\",\"display_name\":\"12 Rue des Forges\"}]",
                        MediaType.APPLICATION_JSON));

        Optional<GeocodageService.Coordonnees> position = service.localiser("12 rue des Forges", "12850", "Onet-le-Château");

        assertThat(position).isPresent();
        assertThat(position.get().latitude()).isEqualByComparingTo("44.366001");
        assertThat(position.get().longitude()).isEqualByComparingTo("2.593805");
        serveur.verify();
    }

    @Test
    void localiser_lieuDitInconnuCommeVoie_rechercheLibreSansLeMotLieuDit() {
        serveur.expect(requestTo(containsString("street=")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        serveur.expect(requestTo(allOf(containsString("q="), containsString("La%20Roque"), not(containsString("Lieu")))))
                .andRespond(withSuccess("[{\"lat\":\"44.364\",\"lon\":\"2.501\"}]", MediaType.APPLICATION_JSON));

        Optional<GeocodageService.Coordonnees> position = service.localiser("Lieu-dit La Roque", "12510", "Druelle");

        assertThat(position).map(GeocodageService.Coordonnees::latitude).hasValueSatisfying(
                latitude -> assertThat(latitude).isEqualByComparingTo("44.364"));
        serveur.verify();
    }

    @Test
    void localiser_adresseIntrouvable_vide() {
        serveur.expect(requestTo(containsString("street="))).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        serveur.expect(requestTo(containsString("q="))).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(service.localiser("1 rue Imaginaire", "12000", "Rodez")).isEmpty();
        serveur.verify();
    }

    @Test
    void localiser_serviceEnErreur_videSansException() {
        serveur.expect(requestTo(containsString("street="))).andRespond(withServerError());

        assertThat(service.localiser("12 rue des Forges", "12850", "Onet-le-Château")).isEmpty();
    }

    @Test
    void localiser_desactive_aucunAppel() {
        GeocodageService desactive = new GeocodageService(RestClient.builder().baseUrl("https://nominatim.test").build(), false);

        assertThat(desactive.localiser("12 rue des Forges", "12850", "Onet-le-Château")).isEmpty();
    }
}
