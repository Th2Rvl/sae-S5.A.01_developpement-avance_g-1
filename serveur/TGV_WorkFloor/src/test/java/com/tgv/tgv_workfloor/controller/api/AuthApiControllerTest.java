package com.tgv.tgv_workfloor.controller.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.dto.AuthentificationReponseDto;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.AuthService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests de POST /api/connexion avec la vraie configuration de sécurité ; AuthService est simulé.
 */
@WebMvcTest(AuthApiController.class)
@Import({SecurityConfig.class, JwtConfig.class})
@ActiveProfiles("test")
class AuthApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;   // exigé par SecurityConfig

    @Test
    void connexion_identifiantsValides_renvoie200AvecLeJeton() throws Exception {
        when(authService.connecter(any())).thenReturn(new AuthentificationReponseDto(
                "valeur.du.jeton", Instant.parse("2026-12-07T20:00:00Z"), "LIVREUR"));

        mockMvc.perform(post("/api/connexion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifiant": "livreur1", "motDePasse": "motDePasse"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jeton").value("valeur.du.jeton"))
                .andExpect(jsonPath("$.expireLe").value("2026-12-07T20:00:00Z"))
                .andExpect(jsonPath("$.role").value("LIVREUR"));
    }

    @Test
    void connexion_mauvaisMotDePasse_renvoie401() throws Exception {
        when(authService.connecter(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/connexion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifiant": "livreur1", "motDePasse": "faux"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erreur").value("Identifiants invalides"));
    }

    @Test
    void connexion_champVide_renvoie422SansAppelerLeService() throws Exception {
        mockMvc.perform(post("/api/connexion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifiant": "livreur1", "motDePasse": ""}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erreur").value("Identifiants manquants"));
        verifyNoInteractions(authService);
    }

    @Test
    void connexion_champAbsent_renvoie422SansAppelerLeService() throws Exception {
        mockMvc.perform(post("/api/connexion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifiant": "livreur1"}
                                """))
                .andExpect(status().isUnprocessableContent());
        verifyNoInteractions(authService);
    }
}
