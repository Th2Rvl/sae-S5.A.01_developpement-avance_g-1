package com.tgv.tgv_workfloor.controller.vue;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tgv.tgv_workfloor.dto.ClientFormulaire;
import com.tgv.tgv_workfloor.dto.ListeClientsVue;
import com.tgv.tgv_workfloor.service.ClientService;

import jakarta.validation.Valid;

/**
 * Pages Clients de l'interface Atelier (maquettes A2, A3, A4), affichées dans le layout app.html.
 * Vues sur données statiques (ClientService) : les POST valident le formulaire et affichent
 * le message de la maquette, sans rien enregistrer ni supprimer.
 */
@Controller
@RequestMapping("/atelier/clients")
public class ClientController {

    private static final String LISTE = "feature/clients/liste";
    private static final String FORMULAIRE = "feature/clients/formulaire";
    private static final String SUPPRESSION = "feature/clients/supprimer";
    private static final String PAGE_ACTIVE = "clients";
    private static final String REDIRECTION_LISTE = "redirect:/atelier/clients";

    private static final Map<String, String> ATELIER = Map.of("libelle", "Atelier", "url", "/atelier");
    private static final Map<String, String> CLIENTS = Map.of("libelle", "Clients", "url", "/atelier/clients");

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    /** A2 : liste des clients, recherche par nom ou ville (?q=), pagination (?page=). */
    @GetMapping
    public String lister(@RequestParam(name = "q", required = false) String recherche,
                         @RequestParam(name = "page", defaultValue = "1") int page,
                         Model model) {
        model.addAttribute("liste", clientService.lister(recherche, page));
        return page(model, LISTE, List.of(ATELIER, Map.of("libelle", "Clients")));
    }

    /** A3 : formulaire vide. */
    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("client", new ClientFormulaire());
        return pageFormulaire(model, "Nouveau client");
    }

    /** A3 : formulaire pré-rempli (404 si le client n'existe pas). */
    @GetMapping("/{id}")
    public String modifier(@PathVariable Integer id, Model model) {
        ClientFormulaire client = clientService.formulaire(id);
        model.addAttribute("client", client);
        return pageFormulaire(model, client.getNom());
    }

    /**
     * A3 : validation du formulaire ; en cas d'erreur, il est réaffiché avec les messages.
     * TODO : enregistrer le client quand l'entité existera.
     */
    @PostMapping
    public String enregistrer(@Valid @ModelAttribute("client") ClientFormulaire client,
                              BindingResult erreurs, Model model, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return pageFormulaire(model, client.getId() == null ? "Nouveau client" : libelleClient(client));
        }
        flash(redirection, "succes", "Client « " + client.getNom().trim() + " » enregistré.");
        return REDIRECTION_LISTE;
    }

    /** A4 : page de confirmation (pas de fenêtre modale) ; refusée si le client a des commandes. */
    @GetMapping("/{id}/supprimer")
    public String confirmerSuppression(@PathVariable Integer id, Model model, RedirectAttributes redirection) {
        ListeClientsVue.Ligne client = clientService.trouver(id);
        if (client.commandes() > 0) {
            flash(redirection, "erreur", clientService.messageNonSupprimable(client));
            return REDIRECTION_LISTE;
        }
        model.addAttribute("client", client);
        return page(model, SUPPRESSION, List.of(ATELIER, CLIENTS, Map.of("libelle", "Supprimer")));
    }

    /**
     * A4 : suppression confirmée, retour à la liste.
     * TODO : supprimer le client quand l'entité existera.
     */
    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id, RedirectAttributes redirection) {
        flash(redirection, "succes", "Client « " + clientService.trouver(id).nom() + " » supprimé.");
        return REDIRECTION_LISTE;
    }

    /** Nom du client pour le fil d'Ariane ; le nom saisi peut être vide après une erreur. */
    private static String libelleClient(ClientFormulaire client) {
        return client.getNom() == null || client.getNom().isBlank() ? "Modifier le client" : client.getNom();
    }

    private String pageFormulaire(Model model, String libelleFil) {
        return page(model, FORMULAIRE, List.of(ATELIER, CLIENTS, Map.of("libelle", libelleFil)));
    }

    /** Attributs du layout app.html : feature, entrée de navbar, fil d'Ariane. */
    private String page(Model model, String feature, List<Map<String, String>> filAriane) {
        model.addAttribute("feature", feature);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", filAriane);
        return "app";
    }

    private void flash(RedirectAttributes redirection, String type, String message) {
        redirection.addFlashAttribute("typeMessage", type);
        redirection.addFlashAttribute("message", message);
    }
}
