package com.tgv.tgv_workfloor.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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

import com.tgv.tgv_workfloor.controller.vue.ClientController;
import com.tgv.tgv_workfloor.dto.ClientEnregistre;
import com.tgv.tgv_workfloor.dto.ClientFormulaire;
import com.tgv.tgv_workfloor.dto.ListeClientsVue;
import com.tgv.tgv_workfloor.exception.ClientIntrouvableException;
import com.tgv.tgv_workfloor.exception.ClientNonSupprimableException;
import com.tgv.tgv_workfloor.config.JwtConfig;
import com.tgv.tgv_workfloor.security.SecurityConfig;
import com.tgv.tgv_workfloor.service.ClientService;
import com.tgv.tgv_workfloor.service.UtilisateurDetailsService;

@WebMvcTest(ClientController.class)
@Import({SecurityConfig.class, JwtConfig.class})   // JwtConfig : décodeur JWT exigé par la chaîne /api/**
@ActiveProfiles("test")                             // fournit tgv.jwt.secret (application-test.yaml)
@WithMockUser
class ClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClientService clientService;

    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;

    @Test
    void lister_afficheLesClientsDuService() throws Exception {
        when(clientService.lister("rodez", 1)).thenReturn(new ListeClientsVue(List.of(
                new ListeClientsVue.Ligne(5, "Hydro Aveyron", "14 rue de Cantaranne", "12000 Rodez", "05 65 68 90 31", 3)),
                1, 1, 1, "rodez"));

        mockMvc.perform(get("/atelier/clients").param("q", "rodez"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("feature", "feature/clients/liste"))
                .andExpect(content().string(containsString("Hydro Aveyron")))
                .andExpect(content().string(containsString("12000 Rodez")));
    }

    @Test
    void lister_supprimerOuvreLaModale_ouEstGriseSIlYADesCommandes() throws Exception {
        when(clientService.lister(null, 1)).thenReturn(new ListeClientsVue(List.of(
                new ListeClientsVue.Ligne(5, "Hydro Aveyron", "14 rue de Cantaranne", "12000 Rodez", "05 65 68 90 31", 3),
                new ListeClientsVue.Ligne(6, "Menuiserie Andrieu", "4 avenue du Ségala", "12160 Baraqueville", "05 65 69 05 66", 0)),
                2, 1, 1, null));

        mockMvc.perform(get("/atelier/clients"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"modale-suppression-client\"")))
                .andExpect(content().string(containsString("data-modale-action=\"/atelier/clients/6/supprimer\"")))
                .andExpect(content().string(containsString("Supprimer « Menuiserie Andrieu » ?")))
                .andExpect(content().string(containsString("Suppression impossible : 3 commandes lui sont rattachées")))
                .andExpect(content().string(not(containsString("/atelier/clients/5/supprimer"))));
    }

    @Test
    void enregistrer_creationValide_enregistreEtRevientALaListe() throws Exception {
        when(clientService.enregistrer(any())).thenReturn(new ClientEnregistre("Scierie Marty", true));

        mockMvc.perform(post("/atelier/clients").with(csrf())
                        .param("nom", "Scierie Marty")
                        .param("adresseNumeroVoie", "Lieu-dit La Roque")
                        .param("codePostal", "12510")
                        .param("ville", "Druelle")
                        .param("telephone", "05 65 42 18 90"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/atelier/clients"))
                .andExpect(flash().attribute("typeMessage", "succes"))
                .andExpect(flash().attribute("message", "Client « Scierie Marty » ajouté."));
        verify(clientService).enregistrer(any(ClientFormulaire.class));
    }

    @Test
    void enregistrer_adresseNonLocalisee_avertitQueLeClientNeSeraPasSurLaCarte() throws Exception {
        when(clientService.enregistrer(any())).thenReturn(new ClientEnregistre("Scierie Marty", false));

        mockMvc.perform(post("/atelier/clients").with(csrf())
                        .param("nom", "Scierie Marty")
                        .param("adresseNumeroVoie", "Lieu-dit La Roque")
                        .param("codePostal", "12510")
                        .param("ville", "Druelle")
                        .param("telephone", "05 65 42 18 90"))
                .andExpect(redirectedUrl("/atelier/clients"))
                .andExpect(flash().attribute("typeMessage", "avertissement"))
                .andExpect(flash().attribute("message", containsString("n’a pas pu être localisée")));
    }

    @Test
    void enregistrer_saisieInvalide_reafficheLeFormulaireSansEnregistrer() throws Exception {
        mockMvc.perform(post("/atelier/clients").with(csrf())
                        .param("nom", "Scierie Marty")
                        .param("adresseNumeroVoie", "Lieu-dit La Roque")
                        .param("codePostal", "12510")
                        .param("ville", "Druelle")
                        .param("telephone", "05 65 42"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("feature", "feature/clients/formulaire"))
                .andExpect(content().string(containsString("Numéro invalide : 10 chiffres attendus.")));
        verify(clientService, never()).enregistrer(any());
    }

    @Test
    void enregistrer_champsVides_unSeulMessageParChamp() throws Exception {
        mockMvc.perform(post("/atelier/clients").with(csrf())
                        .param("nom", "Scierie Marty")
                        .param("adresseNumeroVoie", "")
                        .param("codePostal", "")
                        .param("ville", "")
                        .param("telephone", " "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Le formulaire contient 4 erreurs.")))
                .andExpect(content().string(containsString("Le code postal est obligatoire.")))
                .andExpect(content().string(containsString("Le téléphone est obligatoire.")))
                .andExpect(content().string(not(containsString("Code postal invalide"))))
                .andExpect(content().string(not(containsString("Numéro invalide"))));
        verify(clientService, never()).enregistrer(any());
    }

    @Test
    void modifier_clientInexistant_404() throws Exception {
        when(clientService.formulaire(9999)).thenThrow(new ClientIntrouvableException(9999));

        mockMvc.perform(get("/atelier/clients/9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void supprimer_sansCommande_supprimeEtRevientALaListe() throws Exception {
        when(clientService.supprimer(6)).thenReturn("Menuiserie Andrieu");

        mockMvc.perform(post("/atelier/clients/6/supprimer").with(csrf()))
                .andExpect(redirectedUrl("/atelier/clients"))
                .andExpect(flash().attribute("typeMessage", "succes"))
                .andExpect(flash().attribute("message", "Client « Menuiserie Andrieu » supprimé."));
    }

    @Test
    void supprimer_avecCommandes_afficheLErreur() throws Exception {
        when(clientService.supprimer(2)).thenThrow(new ClientNonSupprimableException(
                "Impossible de supprimer « Bâti-Rouergue » : 2 commandes lui sont rattachées."));

        mockMvc.perform(post("/atelier/clients/2/supprimer").with(csrf()))
                .andExpect(redirectedUrl("/atelier/clients"))
                .andExpect(flash().attribute("typeMessage", "erreur"))
                .andExpect(flash().attribute("message",
                        "Impossible de supprimer « Bâti-Rouergue » : 2 commandes lui sont rattachées."));
    }
}
