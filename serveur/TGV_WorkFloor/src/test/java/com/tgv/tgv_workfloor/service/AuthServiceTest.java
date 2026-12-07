package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.tgv.tgv_workfloor.dto.AuthentificationReponseDto;
import com.tgv.tgv_workfloor.dto.AuthentificationRequeteDto;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Tests unitaires d'AuthService : AuthenticationManager et JetonService sont simulés. */
class AuthServiceTest {

    private AuthenticationManager authenticationManager;
    private JetonService jetonService;
    private AuthService authService;

    @BeforeEach
    void preparer() {
        authenticationManager = mock(AuthenticationManager.class);
        jetonService = mock(JetonService.class);
        authService = new AuthService(authenticationManager, jetonService);
    }

    @Test
    void connecter_identifiantsValides_renvoieJetonExpirationEtRole() {
        Authentication authentifie = UsernamePasswordAuthenticationToken.authenticated(
                "livreur1", null, List.of(new SimpleGrantedAuthority("ROLE_LIVREUR")));
        Instant expiration = Instant.parse("2026-12-07T20:00:00Z");
        Jwt jeton = Jwt.withTokenValue("valeur.du.jeton")
                .header("alg", "HS256")
                .subject("livreur1")
                .expiresAt(expiration)
                .claim(JetonService.CLAIM_ROLE, "LIVREUR")
                .build();
        when(authenticationManager.authenticate(any())).thenReturn(authentifie);
        when(jetonService.generer(authentifie)).thenReturn(jeton);

        AuthentificationReponseDto reponse =
                authService.connecter(new AuthentificationRequeteDto("livreur1", "motDePasse"));

        assertThat(reponse.jeton()).isEqualTo("valeur.du.jeton");
        assertThat(reponse.expireLe()).isEqualTo(expiration);
        assertThat(reponse.role()).isEqualTo("LIVREUR");
    }

    @Test
    void connecter_transmetIdentifiantEtMotDePasseAuGestionnaire() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("faux"));

        assertThatThrownBy(() -> authService.connecter(new AuthentificationRequeteDto("livreur1", "secret")));

        ArgumentCaptor<Authentication> capture = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(capture.capture());
        assertThat(capture.getValue().getName()).isEqualTo("livreur1");
        assertThat(capture.getValue().getCredentials()).isEqualTo("secret");
        assertThat(capture.getValue().isAuthenticated()).isFalse();
    }

    @Test
    void connecter_mauvaisMotDePasse_propageLExceptionSansCreerDeJeton() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("faux"));

        assertThatThrownBy(() -> authService.connecter(new AuthentificationRequeteDto("livreur1", "faux")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(jetonService);
    }

    @Test
    void connecter_compteDesactive_propageLExceptionSansCreerDeJeton() {
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("désactivé"));

        assertThatThrownBy(() -> authService.connecter(new AuthentificationRequeteDto("ancien", "motDePasse")))
                .isInstanceOf(DisabledException.class);
        verifyNoInteractions(jetonService);
    }
}
