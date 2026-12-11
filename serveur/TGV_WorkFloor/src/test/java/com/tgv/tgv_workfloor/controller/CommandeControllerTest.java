package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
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
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.tgv.tgv_workfloor.controller.vue.CommandeController;
import com.tgv.tgv_workfloor.dto.CommandeVue;
import com.tgv.tgv_workfloor.dto.CommandeVue.Formulaire;
import com.tgv.tgv_workfloor.dto.CommandeVue.Pieces;
import com.tgv.tgv_workfloor.dto.CommandesVue;
import com.tgv.tgv_workfloor.dto.CommandesVue.Filtres;
import com.tgv.tgv_workfloor.dto.CommandesVue.LigneCommande;
import com.tgv.tgv_workfloor.dto.CommandesVue.Pagination;
import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.SaisieCommande;
import com.tgv.tgv_workfloor.exception.CommandeRefuseeException;
import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.CommandeService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;

/**
 * Pages Commandes (A5, A6) et leurs écritures (US03 création, US04 modification et suppression) :
 * le service est simulé, ses règles sont testées par CommandeServiceTest.
 */
@WebMvcTest(CommandeController.class)
@Import({SecurityConfig.class, JwtConfig.class, CommandeService.class, PreparationLivraisonService.class, PreparationEnCours.class, HorlogeConfig.class})
@ActiveProfiles("test")   // tgv.jwt.secret pour JwtConfig (décodeur exigé par la chaîne /api/**)
@Import({SecurityConfig.class, JwtConfig.class})   // JwtConfig : décodeur JWT exigé par la chaîne /api/**
@ActiveProfiles("test")                             // fournit tgv.jwt.secret (application-test.yaml)
@WithMockUser
class CommandeControllerTest {

    private static final List<Option> CLIENTS = List.of(new Option("2", "Bâti-Rouergue"));
    private static final LigneCommande CMD_191 = new LigneCommande("CMD-0191", "/atelier/commandes/191",
            "Bâti-Rouergue", "01/10/2026", 1, 3, "210 kg", "En préparation", "neutre");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommandeService commandeService;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    private static CommandeVue detail191() {
        Formulaire formulaire = new Formulaire(CLIENTS, "2", "45 avenue de Rodez, 12510 Olemps", "2026-10-01",
                "/atelier/commandes/191", "/atelier/commandes/191/suppression");
        return new CommandeVue("CMD-0191", "En préparation", "neutre", formulaire, new Pieces("210 kg", List.of()));
    }

    // ---------------------------------------------------------------- Lecture

    @Test
    void afficherListe_transmetLesFiltresAuServiceEtAfficheLesCommandes() throws Exception {
        when(commandeService.lister("2", "PRETE_A_LIVRER", null, 1)).thenReturn(new CommandesVue(
                new Filtres("2", "PRETE_A_LIVRER", null), CLIENTS, List.of(), List.of(CMD_191),
                new Pagination(1, 1, 1, null, null)));

        mockMvc.perform(get("/atelier/commandes").param("client", "2").param("etat", "PRETE_A_LIVRER"))
                .andExpect(status().isOk())
                .andExpect(view().name("app"))
                .andExpect(model().attribute("feature", "feature/commandes/commandes"))
                .andExpect(content().string(containsString("CMD-0191")))
                .andExpect(content().string(containsString("Page 1 sur 1")));
    }

    @Test
    void afficherDetail_commandeConnue_afficheLeFormulaireEtLaSuppression() throws Exception {
        when(commandeService.obtenir(191)).thenReturn(Optional.of(detail191()));

        mockMvc.perform(get("/atelier/commandes/191"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("feature", "feature/commandes/commande"))
                .andExpect(content().string(containsString("Enregistrer la commande")))
                .andExpect(content().string(containsString("/atelier/commandes/191/suppression")));
    }

    @Test
    void afficherDetail_commandeInconnue_renvoie404() throws Exception {
        when(commandeService.obtenir(999)).thenReturn(Optional.empty());

        mockMvc.perform(get("/atelier/commandes/999")).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- Création (US03)

    @Test
    void creer_saisieValide_redirigeVersLaCommandeAvecUnMessage() throws Exception {
        when(commandeService.creer(new SaisieCommande("2", "2026-10-01")))
                .thenReturn(CMD_191);

        mockMvc.perform(post("/atelier/commandes").with(csrf())
                        .param("client", "2").param("livraisonPrevue", "2026-10-01"))
                .andExpect(redirectedUrl("/atelier/commandes/191"))
                .andExpect(flash().attribute("typeMessage", "succes"))
                .andExpect(flash().attribute("message", "Commande CMD-0191 créée."));
    }

    @Test
    void creer_saisieRefusee_reafficheLeFormulaireAvecLesErreurs() throws Exception {
        SaisieCommande saisie = new SaisieCommande("", "2026-10-02");
        when(commandeService.creer(saisie)).thenThrow(new CommandeRefuseeException(
                List.of("Choisissez un client.", "Les livraisons ont lieu le jeudi : choisissez un jeudi.")));
        when(commandeService.saisieRefusee(null, saisie)).thenReturn(new CommandeVue(null, null, null,
                new Formulaire(CLIENTS, "", null, "2026-10-02", "/atelier/commandes", null),
                new Pieces("0 kg", List.of())));

        mockMvc.perform(post("/atelier/commandes").with(csrf())
                        .param("client", "").param("livraisonPrevue", "2026-10-02"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("typeMessage", "erreur"))
                .andExpect(content().string(containsString("Choisissez un client.")))
                .andExpect(content().string(containsString("2026-10-02")));
    }

    // ---------------------------------------------------------------- Modification et suppression (US04)

    @Test
    void modifier_saisieValide_redirigeVersLaCommandeAvecUnMessage() throws Exception {
        when(commandeService.modifier(eq(191), any())).thenReturn(CMD_191);

        mockMvc.perform(post("/atelier/commandes/191").with(csrf())
                        .param("client", "2").param("livraisonPrevue", "2026-10-08"))
                .andExpect(redirectedUrl("/atelier/commandes/191"))
                .andExpect(flash().attribute("message", "Commande CMD-0191 enregistrée."));
        verify(commandeService).modifier(191, new SaisieCommande("2", "2026-10-08"));
    }

    @Test
    void modifier_commandeEnLivraison_reafficheLaCommandeAvecLErreur() throws Exception {
        when(commandeService.modifier(eq(191), any())).thenThrow(new CommandeRefuseeException(
                "La commande CMD-0191 est « en livraison » : elle ne peut plus être modifiée."));
        when(commandeService.saisieRefusee(eq(191), any())).thenReturn(detail191());

        mockMvc.perform(post("/atelier/commandes/191").with(csrf())
                        .param("client", "2").param("livraisonPrevue", "2026-10-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("elle ne peut plus être modifiée")));
    }

    @Test
    void confirmerSuppression_afficheLaPageDeConfirmation() throws Exception {
        when(commandeService.confirmerSuppression(191)).thenReturn(CMD_191);

        mockMvc.perform(get("/atelier/commandes/191/suppression"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("feature", "feature/commandes/supprimer"))
                .andExpect(content().string(containsString("Supprimer la commande CMD-0191 ?")))
                .andExpect(content().string(containsString("Supprimer définitivement")));
    }

    @Test
    void confirmerSuppression_commandeEnLivraison_revientAuDetailAvecLErreur() throws Exception {
        when(commandeService.confirmerSuppression(183)).thenThrow(new CommandeRefuseeException(
                "La commande CMD-0183 est « en livraison » : elle ne peut plus être supprimée."));

        mockMvc.perform(get("/atelier/commandes/183/suppression"))
                .andExpect(redirectedUrl("/atelier/commandes/183"))
                .andExpect(flash().attribute("typeMessage", "erreur"));
    }

    @Test
    void supprimer_revientALaListeAvecUnMessage() throws Exception {
        when(commandeService.supprimer(191)).thenReturn("CMD-0191");

        mockMvc.perform(post("/atelier/commandes/191/suppression").with(csrf()))
                .andExpect(redirectedUrl("/atelier/commandes"))
                .andExpect(flash().attribute("message", "Commande CMD-0191 supprimée."));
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
    void supprimer_commandeEnLivraison_revientAuDetailAvecLErreur() throws Exception {
        when(commandeService.supprimer(183)).thenThrow(new CommandeRefuseeException("refusée"));

        mockMvc.perform(post("/atelier/commandes/183/suppression").with(csrf()))
                .andExpect(redirectedUrl("/atelier/commandes/183"))
                .andExpect(flash().attribute("typeMessage", "erreur"));
    }
}
