package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.tgv.tgv_workfloor.controller.vue.SuiviPieceController;
import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.security.SecurityConfig;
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
import org.springframework.test.web.servlet.MockMvc;

/** Page Suivi de l'état des pièces (maquette A7) : onglets, pagination et changement d'état. */
@WebMvcTest(SuiviPieceController.class)
@Import({SecurityConfig.class, JwtConfig.class, SuiviPieceService.class, CommandeService.class})
@ActiveProfiles("test")   // tgv.jwt.secret pour JwtConfig (décodeur exigé par la chaîne /api/**)
@WithMockUser
class SuiviPieceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    /** Commandes lues en base : simulées ici, une pièce s'affiche alors avec la seule référence de sa commande. */
    @MockitoBean
    private CommandeService commandeService;

    @Test
    void lister_sansFiltre_afficheLaPremierePageDeToutesLesPieces() throws Exception {
        mockMvc.perform(get("/atelier/pieces"))
                .andExpect(status().isOk())
                .andExpect(view().name("app"))
                .andExpect(model().attribute("feature", "feature/pieces/pieces"))
                .andExpect(model().attribute("pageActive", "pieces"))
                .andExpect(content().string(containsString("Suivi des pièces")))
                .andExpect(content().string(containsString("P-2053")))
                .andExpect(content().string(containsString("40 pièces")))
                .andExpect(content().string(containsString("Page 1 sur 5")))
                // onglets avec leur nombre, construits par le service
                .andExpect(content().string(containsString("Fabriquées")))
                .andExpect(content().string(containsString("/atelier/pieces?etat=LIVREE")));
    }

    @Test
    void lister_ongletLivrees_neMontreQueLesPiecesLivrees() throws Exception {
        mockMvc.perform(get("/atelier/pieces").param("etat", "LIVREE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("12 pièces")))
                .andExpect(content().string(containsString("P-2021")))
                .andExpect(content().string(not(containsString("P-2053"))));
    }

    @Test
    void lister_etatInconnu_afficheToutesLesPieces() throws Exception {
        mockMvc.perform(get("/atelier/pieces").param("etat", "INCONNU"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("40 pièces")));
    }

    @Test
    void lister_pageHorsBornes_estRamenee() throws Exception {
        mockMvc.perform(get("/atelier/pieces").param("page", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 5 sur 5")));
    }

    @Test
    void lister_changerEtat_libelleDeLaListeEtChampsCaches() throws Exception {
        mockMvc.perform(get("/atelier/pieces"))
                .andExpect(content().string(containsString("Nouvel état de P-2053")))
                .andExpect(content().string(containsString("changer-etat__champ")))
                // champs cachés : onglet et page d'origine
                .andExpect(content().string(containsString("name=\"onglet\" value=\"TOUTES\"")));
    }

    @Test
    void changerEtat_versUnEtatSuivant_revientSurLOngletAvecUnSucces() throws Exception {
        mockMvc.perform(post("/atelier/pieces/2053/etat").with(csrf())
                        .param("etat", "EN_FABRICATION").param("onglet", "A_FAIRE").param("page", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/atelier/pieces?etat=A_FAIRE&page=1"))
                .andExpect(flash().attribute("typeMessage", "succes"))
                .andExpect(flash().attribute("message", containsString("En fabrication")));
    }

    @Test
    void changerEtat_retourEnArriere_estRefuse() throws Exception {
        mockMvc.perform(post("/atelier/pieces/2051/etat").with(csrf()).param("etat", "A_FAIRE"))
                .andExpect(redirectedUrl("/atelier/pieces?page=1"))
                .andExpect(flash().attribute("typeMessage", "erreur"));
    }

    @Test
    void changerEtat_memeEtat_estUneInformation() throws Exception {
        mockMvc.perform(post("/atelier/pieces/2021/etat").with(csrf()).param("etat", "LIVREE"))
                .andExpect(flash().attribute("typeMessage", "information"));
    }

    @Test
    void changerEtat_pieceInconnue_repond404() throws Exception {
        mockMvc.perform(post("/atelier/pieces/9999/etat").with(csrf()).param("etat", "LIVREE"))
                .andExpect(status().isNotFound());
    }
}
