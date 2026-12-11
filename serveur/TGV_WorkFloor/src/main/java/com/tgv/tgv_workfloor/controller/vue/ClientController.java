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

import com.tgv.tgv_workfloor.dto.ClientEnregistre;
import com.tgv.tgv_workfloor.dto.ClientFormulaire;
import com.tgv.tgv_workfloor.dto.MessageFlash;
import com.tgv.tgv_workfloor.exception.ClientNonSupprimableException;
import com.tgv.tgv_workfloor.service.ClientService;

import jakarta.validation.Valid;

/**
 * Pages Clients de l'interface Atelier (maquettes A2, A3), affichées dans le layout app.html ;
 * la suppression (A4) se confirme dans une modale de la liste.
 * Les clients sont lus, enregistrés et supprimés en base par ClientService.
 */
@Controller
@RequestMapping("/atelier/clients")
public class ClientController {

    private static final String LISTE = "feature/clients/liste";
    private static final String FORMULAIRE = "feature/clients/formulaire";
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
     * A3 : validation puis enregistrement (création si id est vide, sinon modification ; 404 si le client
     * n'existe plus). En cas d'erreur de saisie, le formulaire est réaffiché avec les messages.
     * Si l'adresse n'a pas pu être localisée, le message d'enregistrement devient un avertissement.
     */
    @PostMapping
    public String enregistrer(@Valid @ModelAttribute("client") ClientFormulaire client,
                              BindingResult erreurs, Model model, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return pageFormulaire(model, client.getId() == null ? "Nouveau client" : libelleClient(client));
        }
        boolean creation = client.getId() == null;
        ClientEnregistre resultat = clientService.enregistrer(client);
        String message = "Client « " + resultat.nom() + " » " + (creation ? "ajouté" : "enregistré");
        if (resultat.localise()) {
            MessageFlash.succes(message + ".").ajouterA(redirection);
        } else {
            MessageFlash.avertissement(message + ", mais son adresse n’a pas pu être localisée : "
                    + "vérifiez-la, sans quoi il ne pourra pas être placé sur la carte des boucles.").ajouterA(redirection);
        }
        return REDIRECTION_LISTE;
    }

    /**
     * A4 : suppression confirmée dans la modale de la liste, retour à la liste. Refusée (message d'erreur)
     * si des commandes sont rattachées au client (ex. ajoutées entre l'affichage de la liste et l'envoi).
     */
    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id, RedirectAttributes redirection) {
        try {
            String nom = clientService.supprimer(id);
            MessageFlash.succes("Client « " + nom + " » supprimé.").ajouterA(redirection);
        } catch (ClientNonSupprimableException e) {
            MessageFlash.erreur(e.getMessage()).ajouterA(redirection);
        }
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
}
