package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tgv.tgv_workfloor.controller.vue.BoucleController;
import com.tgv.tgv_workfloor.dto.BouclesVue;
import com.tgv.tgv_workfloor.exception.BoucleIntrouvableException;
import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.BoucleService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;

@WebMvcTest(BoucleController.class)
@Import({SecurityConfig.class, JwtConfig.class})   // JwtConfig : décodeur JWT exigé par la chaîne /api/**
@ActiveProfiles("test")                             // fournit tgv.jwt.secret (application-test.yaml)
@WithMockUser
class BoucleControllerTest {

    private static final BouclesVue.Statut EN_COURS = new BouclesVue.Statut("En cours", "attention");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BoucleService boucleService;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    @Test
    void afficher_boucleEnCours_afficheListeCarteEtArrets() throws Exception {
        BouclesVue.Point atelier = new BouclesVue.Point("Atelier T.G.V", 44.3422, 2.5537);
        when(boucleService.page(null)).thenReturn(new BouclesVue(
                List.of(new BouclesVue.Resume(10, "Jeudi 1 octobre 2026", EN_COURS, "72,1 km", 1,
                        "Approchée — algorithme maison", true)),
                new BouclesVue.Detail(10, "Boucle du jeudi 1 octobre 2026", EN_COURS, "72,1 km", 1, 1, "18 kg",
                        "Approchée", "algorithme maison", atelier,
                        List.of(new BouclesVue.Arret(1, "Garage Fabre PL", "Sébazac-Concourès", "36,0 km", "36,0 km", 1,
                                44.4053, 2.6030)),
                        new BouclesVue.Arret(0, "Retour atelier", "Rodez", "36,1 km", "72,1 km", 0, 44.3422, 2.5537))));

        mockMvc.perform(get("/atelier/boucles"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("feature", "feature/bouclesDeLivraison/liste"))
                .andExpect(content().string(containsString("Boucle du jeudi 1 octobre 2026")))
                .andExpect(content().string(containsString("Garage Fabre PL")))
                .andExpect(content().string(containsString("Retour atelier")))
                .andExpect(content().string(containsString("data-lat=\"44.4053\"")));
    }

    @Test
    void afficher_aucuneBoucle_afficheLeMessageVide() throws Exception {
        when(boucleService.page(null)).thenReturn(new BouclesVue(List.of(), null));

        mockMvc.perform(get("/atelier/boucles"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune boucle de livraison pour l’instant.")));
    }

    @Test
    void afficher_boucleInconnue_404() throws Exception {
        when(boucleService.page(999)).thenThrow(new BoucleIntrouvableException(999));

        mockMvc.perform(get("/atelier/boucles/999"))
                .andExpect(status().isNotFound());
    }
}
