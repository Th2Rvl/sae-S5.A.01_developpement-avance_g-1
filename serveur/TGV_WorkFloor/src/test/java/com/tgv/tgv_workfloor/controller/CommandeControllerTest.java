package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.tgv.tgv_workfloor.config.HorlogeConfig;
import com.tgv.tgv_workfloor.controller.vue.CommandeController;
import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.CommandeService;
import com.tgv.tgv_workfloor.service.PreparationEnCours;
import com.tgv.tgv_workfloor.service.PreparationLivraisonService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CommandeController.class)
@Import({SecurityConfig.class, JwtConfig.class, CommandeService.class, PreparationLivraisonService.class, PreparationEnCours.class, HorlogeConfig.class})
@ActiveProfiles("test")   // tgv.jwt.secret pour JwtConfig (décodeur exigé par la chaîne /api/**)
@WithMockUser
class CommandeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    @Test
    void afficherListe_sansFiltre_afficheLaPremierePageDeNeufCommandes() throws Exception {
        mockMvc.perform(get("/atelier/commandes"))
                .andExpect(status().isOk())
                .andExpect(view().name("app"))
                .andExpect(model().attribute("feature", "feature/commandes/commandes"))
                .andExpect(content().string(containsString("CMD-0194")))
                .andExpect(content().string(containsString("CMD-0186")))
                .andExpect(content().string(not(containsString("CMD-0185"))))
                .andExpect(content().string(containsString("11 commandes")))
                .andExpect(content().string(containsString("Page 1 sur 2")))
                .andExpect(content().string(containsString("/atelier/commandes?page=2")));
    }

    @Test
    void afficherListe_pageDeux_afficheLesDernieresCommandesEtLePrecedent() throws Exception {
        mockMvc.perform(get("/atelier/commandes").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CMD-0184")))
                .andExpect(content().string(not(containsString("CMD-0194"))))
                .andExpect(content().string(containsString("Page 2 sur 2")))
                .andExpect(content().string(containsString("/atelier/commandes?page=1")));
    }

    @Test
    void afficherListe_pageHorsBornes_estRamenee() throws Exception {
        mockMvc.perform(get("/atelier/commandes").param("page", "99"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 2 sur 2")));
        mockMvc.perform(get("/atelier/commandes").param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Page 1 sur 2")));
    }

    @Test
    void afficherListe_pagination_conserveLesFiltres() throws Exception {
        mockMvc.perform(get("/atelier/commandes").param("dateDebut", "2026-10-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dateDebut=2026-10-01&amp;page=2")));
    }

    @Test
    void afficherListe_filtreParEtat_neGardeQueLesCommandesDeCetEtat() throws Exception {
        mockMvc.perform(get("/atelier/commandes").param("etat", "PRETE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CMD-0193")))
                .andExpect(content().string(not(containsString("CMD-0194"))))
                .andExpect(content().string(containsString("1 commande<")));
    }

    @Test
    void afficherListe_filtresVides_sontIgnores() throws Exception {
        mockMvc.perform(get("/atelier/commandes").param("client", "").param("etat", "").param("dateDebut", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("11 commandes")));
    }

    @Test
    void afficherListe_filtreParDate_ecarteLesLivraisonsAnterieures() throws Exception {
        mockMvc.perform(get("/atelier/commandes").param("dateDebut", "2026-10-08"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("4 commandes")))
                .andExpect(content().string(not(containsString("CMD-0190"))));
    }

    @Test
    void afficherListe_sansResultat_afficheLeMessageVide() throws Exception {
        mockMvc.perform(get("/atelier/commandes").param("client", "8").param("etat", "PRETE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucune commande ne correspond aux filtres.")));
    }

    @Test
    void afficherDetail_commandeConnue_afficheLeFormulaireEtLaCartePieces() throws Exception {
        mockMvc.perform(get("/atelier/commandes/191"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("feature", "feature/commandes/commande"))
                .andExpect(content().string(containsString("CMD-0191")))
                .andExpect(content().string(containsString("Pièces (0)")))
                .andExpect(content().string(containsString("Poids total")))
                .andExpect(content().string(containsString("Supprimer la commande…")));
    }

    @Test
    void afficherCreation_afficheLeFormulaireVideSansSuppression() throws Exception {
        mockMvc.perform(get("/atelier/commandes/nouvelle"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("feature", "feature/commandes/commande"))
                .andExpect(content().string(containsString("Enregistrer la commande")))
                .andExpect(content().string(not(containsString("Supprimer la commande"))))
                .andExpect(content().string(not(containsString("CMD-"))));
    }

    @Test
    void afficherListe_proposeLaPreparationDeLaLivraison() throws Exception {
        mockMvc.perform(get("/atelier/commandes"))
                .andExpect(content().string(containsString("/atelier/commandes/preparation")))
                .andExpect(content().string(containsString("Préparer la livraison")));
    }

    @Test
    void afficherPreparation_afficheCommandesColisEtReglesNonRespectees() throws Exception {
        mockMvc.perform(get("/atelier/commandes/preparation"))
                .andExpect(status().isOk())
                .andExpect(view().name("app"))
                .andExpect(model().attribute("feature", "feature/commandes/preparation"))
                .andExpect(content().string(containsString("Commandes prêtes à livrer")))
                .andExpect(content().string(containsString("CMD-0181")))
                .andExpect(content().string(containsString("5 / 8 colis")))
                .andExpect(content().string(containsString("60 / 50 kg")))
                .andExpect(content().string(containsString("Le colis 5 pèse 60 kg (maximum 50 kg).")))
                .andExpect(content().string(containsString("Pièces à emballer (1)")))
                .andExpect(content().string(containsString("Valider la préparation")));
    }

    @Test
    void traiterPreparation_emballer_redirigeEtGardeLaPreparationEnSession() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/atelier/commandes/preparation").session(session).with(csrf())
                        .param("commandes", "181", "186", "189")
                        .param("colisPiece2058", "nouveau")
                        .param("action", "emballer-2058"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/atelier/commandes/preparation"));

        mockMvc.perform(get("/atelier/commandes/preparation").session(session))
                .andExpect(content().string(containsString("6 / 8 colis")))
                .andExpect(content().string(not(containsString("Pièces à emballer"))));
    }

    @Test
    void traiterPreparation_validerNonConforme_afficheLErreur() throws Exception {
        mockMvc.perform(post("/atelier/commandes/preparation").with(csrf())
                        .param("commandes", "181", "186", "189")
                        .param("action", "valider"))
                .andExpect(redirectedUrl("/atelier/commandes/preparation"))
                .andExpect(flash().attribute("typeMessage", "erreur"));
    }

    @Test
    void traiterPreparation_validerConforme_retourneALaListe() throws Exception {
        mockMvc.perform(post("/atelier/commandes/preparation").with(csrf())
                        .param("commandes", "181", "186")
                        .param("action", "valider"))
                .andExpect(redirectedUrl("/atelier/commandes"))
                .andExpect(flash().attribute("typeMessage", "succes"));
    }

    @Test
    void afficherDetail_commandeInconnue_renvoie404() throws Exception {
        mockMvc.perform(get("/atelier/commandes/9999"))
                .andExpect(status().isNotFound());
    }
}
