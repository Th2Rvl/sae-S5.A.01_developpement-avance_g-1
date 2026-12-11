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
import com.tgv.tgv_workfloor.dto.MessageFlash;
import com.tgv.tgv_workfloor.dto.PieceFormulaire;
import com.tgv.tgv_workfloor.exception.PieceNonSupprimableException;
import com.tgv.tgv_workfloor.exception.PieceVerrouilleeException;
import com.tgv.tgv_workfloor.exception.ReferenceDejaUtiliseeException;
import com.tgv.tgv_workfloor.service.CatalogueService;

import jakarta.validation.Valid;

/**
 * Pages Catalogue des pièces de l'interface Atelier (maquette A10 pour la liste ; formulaire et suppression
 * sur le modèle des clients, A3 / A4), affichées dans le layout app.html.
 * Les pièces sont lues, enregistrées et retirées en base par CatalogueService.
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
            MessageFlash.erreur(catalogueService.messageVerrouillee(ligne)).ajouterA(redirection);
            return REDIRECTION_LISTE;
        }
        model.addAttribute("piece", catalogueService.formulaire(id));
        return pageFormulaire(model, ligne.designation());
    }

    /**
     * Validation puis enregistrement (création si id est vide, sinon modification ; 404 si la pièce
     * n'existe plus). En cas d'erreur de saisie ou de référence déjà utilisée, le formulaire est
     * réaffiché avec les messages.
     */
    @PostMapping
    public String enregistrer(@Valid @ModelAttribute("piece") PieceFormulaire piece,
                              BindingResult erreurs, Model model, RedirectAttributes redirection) {
        boolean creation = piece.getId() == null;
        if (erreurs.hasErrors()) {
            return pageFormulaire(model, creation ? "Nouvelle pièce" : libellePiece(piece));
        }
        String designation;
        try {
            designation = catalogueService.enregistrer(piece);
        } catch (ReferenceDejaUtiliseeException e) {
            erreurs.rejectValue("reference", "reference.dejaUtilisee", e.getMessage());
            return pageFormulaire(model, creation ? "Nouvelle pièce" : libellePiece(piece));
        } catch (PieceVerrouilleeException e) {
            MessageFlash.erreur(e.getMessage()).ajouterA(redirection);
            return REDIRECTION_LISTE;
        }
        MessageFlash.succes("Pièce « " + designation + " » "
                + (creation ? "ajoutée au catalogue." : "enregistrée.")).ajouterA(redirection);
        return REDIRECTION_LISTE;
    }

    /** Page de confirmation (pas de fenêtre modale) ; refusée si la pièce est sur une commande non livrée. */
    @GetMapping("/{id}/supprimer")
    public String confirmerSuppression(@PathVariable Integer id, Model model, RedirectAttributes redirection) {
        ListeCatalogueVue.Ligne piece = catalogueService.trouver(id);
        if (piece.verrouillee()) {
            MessageFlash.erreur(catalogueService.messageVerrouillee(piece)).ajouterA(redirection);
            return REDIRECTION_LISTE;
        }
        model.addAttribute("piece", piece);
        return page(model, SUPPRESSION, List.of(ATELIER, CATALOGUE, Map.of("libelle", "Supprimer")));
    }

    /**
     * Retrait confirmé, retour à la liste. La pièce est désactivée : elle disparaît du catalogue mais les
     * commandes passées la conservent. Refusé (message d'erreur) si une commande non livrée l'utilise encore.
     */
    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Integer id, RedirectAttributes redirection) {
        try {
            String designation = catalogueService.supprimer(id);
            MessageFlash.succes("Pièce « " + designation + " » retirée du catalogue.").ajouterA(redirection);
        } catch (PieceNonSupprimableException e) {
            MessageFlash.erreur(e.getMessage()).ajouterA(redirection);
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
}
