package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.BoucleService;
import com.tgv.tgv_workfloor.service.CatalogueService;
import com.tgv.tgv_workfloor.service.CommandeService;
import com.tgv.tgv_workfloor.service.SuiviPieceService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Librairie de composants (/librairie) : la page rend toutes les stories, donc tous les composants utils et les
 * features présentées. Une erreur dans un composant ou une story fait échouer ce test.
 */
@WebMvcTest(LibrairieController.class)
@Import({SecurityConfig.class, JwtConfig.class, CatalogueService.class, SuiviPieceService.class, CommandeService.class})
@ActiveProfiles("test")   // tgv.jwt.secret pour JwtConfig (décodeur exigé par la chaîne /api/**)
@WithMockUser
class LibrairieControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    /** Utilisé par SuiviPieceService (commandes lues en base) : simulé. */
    @MockitoBean
    private CommandeService commandeService;

    @Test
    void afficher_rendToutesLesStories() throws Exception {
        mockMvc.perform(get("/librairie"))
                .andExpect(status().isOk())
                // composants utils ajoutés ou modifiés pour la feature A7
                .andExpect(content().string(containsString("utils--champsCaches--simple")))
                .andExpect(content().string(containsString("utils--changerEtat--suivant")))
                // feature Suivi des pièces
                .andExpect(content().string(containsString("pieces--feature--liste")))
                .andExpect(content().string(containsString("pieces--ligneSuiviPiece--livree")))
                .andExpect(content().string(containsString("Nouvel état de P-2053")))
                // catalogue : onglets construits par CatalogueService (recherche gardée, filtre)
                .andExpect(content().string(containsString("/atelier/catalogue?filtre=modifiables")))
                .andExpect(content().string(containsString("Sur commande en cours")));
    }
}
