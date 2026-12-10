package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tgv.tgv_workfloor.dto.TableauDeBordVue;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.BonRecu;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.CommandeLivraison;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Indicateur;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Livraison;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Tournee;
import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.TableauDeBordService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;

@WebMvcTest(TableauDeBordController.class)
@Import({SecurityConfig.class, JwtConfig.class})   // JwtConfig : décodeur JWT exigé par la chaîne /api/**
@ActiveProfiles("test")                             // fournit tgv.jwt.secret (application-test.yaml)
@WithMockUser
class TableauDeBordControllerTest {

    private static final List<Indicateur> INDICATEURS = List.of(
            new Indicateur("Tournée du jour", "2 / 3", "arrêts livrés · 72,1 km", "/atelier/bons"),
            new Indicateur("Pièces à faire", "2", "dont 2 pour le 01/10", "/atelier/pieces"),
            new Indicateur("En fabrication", "1", "sur 1 commande", "/atelier/pieces"),
            new Indicateur("Fabriquées, à livrer", "3", "dont 3 pour le 01/10", "/atelier/pieces"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TableauDeBordService tableauDeBordService;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    @Test
    void afficher_avecTournee_afficheIndicateursCommandesEtBons() throws Exception {
        when(tableauDeBordService.obtenir()).thenReturn(new TableauDeBordVue(INDICATEURS,
                new Livraison("Livraison du jeudi 1 octobre", List.of(
                        new CommandeLivraison("CMD-0191", "/atelier/commandes/191", "Bâti-Rouergue", 1, 3, "En préparation", "neutre"))),
                new Tournee("En cours", "attention", "Arrêt 3 sur 3 · Hydro Aveyron, Rodez", 2, 3, List.of(
                        new BonRecu("BL-20261001-002", "/atelier/bons", "SARL Vabre Agri", "Client absent", "attention")),
                        "/atelier/boucles")));

        mockMvc.perform(get("/atelier"))
                .andExpect(status().isOk())
                .andExpect(view().name("app"))
                .andExpect(model().attribute("feature", "feature/tableauDeBord/tableauDeBord"))
                .andExpect(content().string(containsString("Livraison du jeudi 1 octobre")))
                .andExpect(content().string(containsString("CMD-0191")))
                .andExpect(content().string(containsString("Arrêt 3 sur 3 · Hydro Aveyron, Rodez")))
                .andExpect(content().string(containsString("BL-20261001-002")));
    }

    @Test
    void afficher_sansCommandeNiTournee_afficheLesMessagesVides() throws Exception {
        when(tableauDeBordService.obtenir()).thenReturn(new TableauDeBordVue(INDICATEURS,
                new Livraison("Livraison du jeudi 1 octobre", List.of()), null));

        mockMvc.perform(get("/atelier"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune commande pour cette livraison.")))
                .andExpect(content().string(not(containsString("Tournée en cours"))));
    }
}
