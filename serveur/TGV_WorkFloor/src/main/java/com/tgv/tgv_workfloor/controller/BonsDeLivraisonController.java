package com.tgv.tgv_workfloor.controller;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.tgv.tgv_workfloor.service.BonsDeLivraisonService;

/** Page Bons de livraison de l'interface Atelier, affichée dans le layout app.html. */
@Controller
class BonsDeLivraisonController {

    private static final String FEATURE = "feature/bonDeLivraison/bonDeLivraison";
    private static final String PAGE_ACTIVE = "bonDeLivraison";
    private static final List<Map<String, String>> FIL_ARIANE = List.of(
            Map.of("libelle", "Atelier", "url", "/atelier"),
            Map.of("libelle", "Bons de livraison"));

    private final BonsDeLivraisonService bonsDeLivraisonService;

    BonsDeLivraisonController(BonsDeLivraisonService bonsDeLivraisonService) {
        this.bonsDeLivraisonService = bonsDeLivraisonService;
    }

    /** Liste des bons de la tournée choisie ; le premier bon établi est affiché à droite. */
    @GetMapping("/atelier/bons")
    public String afficher(@RequestParam(name = "tournee", required = false) String tournee, Model model) {
        return page(tournee, null, model);
    }

    /** Même page avec le bon cliqué dans la liste affiché dans le panneau de détail. */
    @GetMapping("/atelier/bons/{reference}")
    public String afficherBon(@PathVariable("reference") String reference, Model model) {
        return page(null, reference, model);
    }

    private String page(String tournee, String reference, Model model) {
        model.addAttribute("feature", FEATURE);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", FIL_ARIANE);
        model.addAttribute("bonsDeLivraison", bonsDeLivraisonService.obtenir(tournee, reference));
        return "app";
    }
}
