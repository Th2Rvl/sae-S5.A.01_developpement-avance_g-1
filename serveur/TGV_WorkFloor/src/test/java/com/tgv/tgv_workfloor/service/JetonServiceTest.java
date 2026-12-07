package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tgv.tgv_workfloor.config.JwtConfig;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

/**
 * Tests unitaires de JetonService, sans contexte Spring : le jeton est signé avec le vrai
 * encodeur de JwtConfig, puis relu avec son décodeur pour vérifier la signature.
 */
class JetonServiceTest {

    private static final String SECRET = "secret-de-test-uniquement-au-moins-32-caracteres";
    private static final Duration DUREE = Duration.ofHours(12);

    private JetonService jetonService;
    private JwtDecoder decodeur;

    @BeforeEach
    void preparer() {
        JwtConfig config = new JwtConfig(SECRET);
        jetonService = new JetonService(config.jwtEncoder(), DUREE);
        decodeur = config.jwtDecoder();
    }

    private Authentication authentification(String login, String... autorites) {
        List<SimpleGrantedAuthority> liste = Arrays.stream(autorites)
                .map(SimpleGrantedAuthority::new)
                .toList();
        return UsernamePasswordAuthenticationToken.authenticated(login, null, liste);
    }

    @Test
    void generer_livreur_contientLoginEtRoleSansPrefixe() {
        Jwt jeton = jetonService.generer(authentification("livreur1", "ROLE_LIVREUR"));

        assertThat(jeton.getSubject()).isEqualTo("livreur1");
        assertThat(jeton.getClaimAsString(JetonService.CLAIM_ROLE)).isEqualTo("LIVREUR");
    }

    @Test
    void generer_expireApresLaDureeDeValidite() {
        Jwt jeton = jetonService.generer(authentification("livreur1", "ROLE_LIVREUR"));

        assertThat(jeton.getIssuedAt()).isNotNull();
        assertThat(Duration.between(jeton.getIssuedAt(), jeton.getExpiresAt())).isEqualTo(DUREE);
    }

    @Test
    void generer_jetonSigne_estAccepteParLeDecodeur() {
        Jwt jeton = jetonService.generer(authentification("livreur1", "ROLE_LIVREUR"));

        Jwt relu = decodeur.decode(jeton.getTokenValue());

        assertThat(relu.getSubject()).isEqualTo("livreur1");
        assertThat(relu.getClaimAsString(JetonService.CLAIM_ROLE)).isEqualTo("LIVREUR");
        assertThat(relu.getHeaders()).containsEntry("alg", "HS256");
    }

    @Test
    void generer_jetonSigneAvecUnAutreSecret_estRefuseParLeDecodeur() {
        JetonService autreService = new JetonService(
                new JwtConfig("un-tout-autre-secret-de-plus-de-32-caracteres").jwtEncoder(), DUREE);
        String jetonEtranger = autreService.generer(authentification("pirate", "ROLE_LIVREUR")).getTokenValue();

        assertThatThrownBy(() -> decodeur.decode(jetonEtranger)).isInstanceOf(JwtException.class);
    }

    @Test
    void generer_ignoreLesAutoritesQuiNeSontPasDesRoles() {
        Jwt jeton = jetonService.generer(authentification("jfabre", "FACTOR_PASSWORD", "ROLE_OPERATEUR"));

        assertThat(jeton.getClaimAsString(JetonService.CLAIM_ROLE)).isEqualTo("OPERATEUR");
    }

    @Test
    void generer_utilisateurSansRole_leveIllegalStateException() {
        Authentication sansRole = authentification("inconnu");

        assertThatThrownBy(() -> jetonService.generer(sansRole))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("inconnu");
    }
}
