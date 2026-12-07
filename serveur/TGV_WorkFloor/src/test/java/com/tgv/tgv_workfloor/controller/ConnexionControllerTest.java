package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.controller.vue.ConnexionController;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ConnexionController.class)
@Import({SecurityConfig.class, JwtConfig.class})   // JwtConfig : décodeur JWT exigé par la chaîne /api/**
@ActiveProfiles("test")                             // fournit tgv.jwt.secret (application-test.yaml)
class ConnexionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    @Test
    void afficherConnexion_renvoieLaPageDeConnexion() throws Exception {
        mockMvc.perform(get("/connexion"))
                .andExpect(status().isOk())
                .andExpect(view().name("feature/connexion/connexion"))
                .andExpect(content().string(containsString("Se connecter")));
    }

    @Test
    void afficherConnexion_apresEchec_afficheLeMessageDErreur() throws Exception {
        mockMvc.perform(get("/connexion").param("error", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Identifiant ou mot de passe incorrect.")));
    }

    @Test
    void pageProtegee_sansConnexion_redirigeVersConnexion() throws Exception {
        mockMvc.perform(get("/atelier"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/connexion"));
    }
}
