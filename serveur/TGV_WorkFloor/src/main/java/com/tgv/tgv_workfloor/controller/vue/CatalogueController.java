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

import com.tgv.tgv_workfloor.dto.ListeCatalogueVue;
import com.tgv.tgv_workfloor.dto.PieceFormulaire;
import com.tgv.tgv_workfloor.service.CatalogueService;

import jakarta.validation.Valid;

/**
 * Pages Catalogue des pièces de l'interface Atelier (maquette A10 pour la liste ; formulaire et suppression
 * sur le modèle des clients, A3 / A4), affichées dans le layout app.html.
 * Vues sur données statiques (CatalogueService) : les POST valident le formulaire et affichent
 * le message de la maquette, sans rien enregistrer ni supprimer.
 * Une pièce sur une commande non livrée est verrouillée : modification et suppression renvoient à la liste.
 */
@Controller
@RequestMapping("/atelier/catalogue")
public class CatalogueController {

    private static final String LISTE = "feature/catalogue/liste";
    private static final String FORMULAIRE = "feature/catalogue/formulaire";
    private static final String SUPPRESSION = "feature/catalogue/supprimer";
    private static final String PAGE_ACTIVE = "catalogue";
    private static final String REDIRECTION_LISTE = "redirect:/atelier/catalogue";

    private static final Map<String, String> ATELIER = Map.of("libelle", "Atelier", "url", "/atelier");
    private static final Map<String, String> CATALOGUE = Map.of("libelle", "Catalogue des pièces", "url", "/atelier/catalogue");

    private final CatalogueService catalogueService;

    public CatalogueController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    /** A10 : liste du catalogue, recherche (?q=), onglet (?filtre=), pagination (?page=). */
    @GetMapping
    public String lister(@RequestParam(name = "q", required = false) String recherche,
                         @RequestParam(name = "filtre", required = false) String filtre,
                         @RequestParam(name = "page", defaultValue = "1") int page,
                         Model model) {
        model.addAttribute("liste", catalogueService.lister(recherche, filtre, page));
        return page(model, LISTE, List.of(ATELIER, Map.of("libelle", "Catalogue des pièces")));
    }

    /** Formulaire vide. */
    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("piece", new PieceFormulaire());
        return pageFormulaire(model, "Nouvelle pièce");
    }

    /** Formulaire pré-rempli (404 si la pièce n'existe pas ; retour à la liste si elle est verrouillée). */
    @GetMapping("/{id}")
    public String modifier(@PathVariable Integer id, Model model, RedirectAttributes redirection) {
        ListeCatalogueVue.Ligne ligne = catalogueService.trouver(id);
        if (ligne.verrouillee()) {
            flash(redirection, "erreur", catalogueService.messageVerrouillee(ligne));
            return REDIRECTION_LISTE;
        }
        model.addAttribute("piece", catalogueService.formulaire(id));
        return pageFormulaire(model, ligne.designation());
    }

    /**
     * Validation du formulaire ; en cas d'erreur, il est réaffiché avec les messages.
     * TODO : enregistrer la pièce (référence unique, pièce non verrouillée) quand l'entité existera.
     */
    @PostMapping
    public String enregistrer(@Valid @ModelAttribute("piece") PieceFormulaire piece,
                              BindingResult erreurs, Model model, RedirectAttributes redirection) {
        if (erreurs.hasErrors()) {
            return pageFormulaire(model, piece.getId() == null ? "Nouvelle pièce" : libellePiece(piece));
        }
        String designation = piece.getDesignation().trim();
        flash(redirection, "succes", piece.getId() == null
                ? "Pièce « " + designation + " » ajoutée au catalogue."
                : "Pièce « " + designation + " » enregistrée.");
        return REDIRECTION_LISTE;
    }

    /** Page de confirmation (pas de fenêtre modale) ; refusée si la pièce est sur une commande non livrée. */
    @GetMapping("/{id}/supprimer")
    public String confirmerSuppression(@PathVariable Integer id, Model model, RedirectAttributes redirection) {
        ListeCatalogueVue.Ligne piece = catalogueService.trouver(id);
        if (piece.verrouillee()) {
            flash(redirection, "erreur", catalogueService.messageVerrouillee(piece));
            return REDIRECTION_LISTE;
        }
        model.addAttribute("piece", piece);
        return page(model, SUPPRESSION, List.of(ATELIER, CATALOGUE, Map.of("libelle", "Supprimer")));
    }

    /**
     * Suppression confirmée, retour à la liste.
     * TODO : supprimer (ou désactiver, colonne actif) la pièce quand l'entité existera.
     */
    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id, RedirectAttributes redirection) {
        ListeCatalogueVue.Ligne piece = catalogueService.trouver(id);
        if (piece.verrouillee()) {
            flash(redirection, "erreur", catalogueService.messageVerrouillee(piece));
        } else {
            flash(redirection, "succes", "Pièce « " + piece.designation() + " » retirée du catalogue.");
        }
        return REDIRECTION_LISTE;
    }

    /** Désignation pour le fil d'Ariane ; elle peut être vide après une erreur. */
    private static String libellePiece(PieceFormulaire piece) {
        return piece.getDesignation() == null || piece.getDesignation().isBlank()
                ? "Modifier la pièce" : piece.getDesignation();
    }

    private String pageFormulaire(Model model, String libelleFil) {
        return page(model, FORMULAIRE, List.of(ATELIER, CATALOGUE, Map.of("libelle", libelleFil)));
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
