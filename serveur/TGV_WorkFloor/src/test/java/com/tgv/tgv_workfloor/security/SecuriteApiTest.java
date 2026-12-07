package com.tgv.tgv_workfloor.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.controller.vue.ConnexionController;
import com.tgv.tgv_workfloor.service.JetonService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Non-régression de SecurityConfig : la chaîne /api/** (jeton JWT, sans session) et la chaîne web
 * (session, page /connexion) doivent rester séparées. Une route /api/test/protegee, déclarée
 * uniquement pour ce test, joue le rôle d'une future route protégée de l'API mobile.
 */
@WebMvcTest(ConnexionController.class)
@Import({SecurityConfig.class, JwtConfig.class, JetonService.class, SecuriteApiTest.RouteProtegee.class})
@ActiveProfiles("test")
class SecuriteApiTest {

    private static final String ROUTE_PROTEGEE = "/api/test/protegee";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JetonService jetonService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;   // exigé par SecurityConfig

    /** Route d'API protégée qui renvoie le nom et les autorités de l'appelant. */
    @RestController
    static class RouteProtegee {
        @GetMapping(ROUTE_PROTEGEE)
        Appelant appelant(Authentication authentication) {
            return new Appelant(authentication.getName(),
                    authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
        }
    }

    record Appelant(String login, List<String> autorites) {}

    private String jetonLivreur(JetonService service) {
        Authentication livreur = UsernamePasswordAuthenticationToken.authenticated(
                "livreur1", null, List.of(new SimpleGrantedAuthority("ROLE_LIVREUR")));
        return service.generer(livreur).getTokenValue();
    }

    @Test
    void api_sansJeton_renvoie401SansRedirection() throws Exception {
        mockMvc.perform(get(ROUTE_PROTEGEE))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION));
    }

    @Test
    void api_jetonIllisible_renvoie401() throws Exception {
        mockMvc.perform(get(ROUTE_PROTEGEE).header(HttpHeaders.AUTHORIZATION, "Bearer ceci.nest.pas-un-jeton"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void api_jetonSigneAvecUnAutreSecret_renvoie401() throws Exception {
        JetonService faussaire = new JetonService(
                new JwtConfig("un-tout-autre-secret-de-plus-de-32-caracteres").jwtEncoder(), Duration.ofHours(12));

        mockMvc.perform(get(ROUTE_PROTEGEE).header(HttpHeaders.AUTHORIZATION, "Bearer " + jetonLivreur(faussaire)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void api_jetonExpire_renvoie401() throws Exception {
        // Bon secret, mais expiré depuis 2 h (au-delà de la tolérance d'horloge de 60 s du décodeur)
        Instant maintenant = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("livreur1")
                .issuedAt(maintenant.minus(Duration.ofHours(14)))
                .expiresAt(maintenant.minus(Duration.ofHours(2)))
                .claim(JetonService.CLAIM_ROLE, "LIVREUR")
                .build();
        String jetonPerime = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get(ROUTE_PROTEGEE).header(HttpHeaders.AUTHORIZATION, "Bearer " + jetonPerime))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void api_jetonValide_renvoie200AvecLeRoleLivreur() throws Exception {
        mockMvc.perform(get(ROUTE_PROTEGEE).header(HttpHeaders.AUTHORIZATION, "Bearer " + jetonLivreur(jetonService)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("livreur1"))
                .andExpect(jsonPath("$.autorites").value(hasItem("ROLE_LIVREUR")));
    }

    @Test
    void api_jetonValide_neCreePasDeSession() throws Exception {
        mockMvc.perform(get(ROUTE_PROTEGEE).header(HttpHeaders.AUTHORIZATION, "Bearer " + jetonLivreur(jetonService)))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andExpect(result -> assertThat(result.getRequest().getSession(false)).isNull());
    }

    @Test
    void web_atelierSansSession_redirigeVersConnexion() throws Exception {
        mockMvc.perform(get("/atelier"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/connexion"));
    }

    @Test
    void web_jetonDeLApi_nOuvrePasLAtelier() throws Exception {
        // Le jeton n'est lu que sur /api/** : sur l'interface web, seule la session compte
        mockMvc.perform(get("/atelier").header(HttpHeaders.AUTHORIZATION, "Bearer " + jetonLivreur(jetonService)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/connexion"));
    }
}
