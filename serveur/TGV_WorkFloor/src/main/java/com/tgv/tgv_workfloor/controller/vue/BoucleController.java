package com.tgv.tgv_workfloor.controller.vue;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.tgv.tgv_workfloor.dto.BouclesVue;
import com.tgv.tgv_workfloor.service.BoucleService;

/**
 * Page Boucles de livraison de l'interface Atelier (maquette A9), affichée dans le layout app.html :
 * liste des boucles à gauche, boucle choisie à droite (résumé, carte Leaflet, arrêts).
 * Vues sur données statiques (BoucleService) en attendant l'API des boucles.
 */
@Controller
@RequestMapping("/atelier/boucles")
public class BoucleController {

    private static final String LISTE = "feature/bouclesDeLivraison/liste";
    private static final String PAGE_ACTIVE = "bouclesDeLivraison";

    private static final Map<String, String> ATELIER = Map.of("libelle", "Atelier", "url", "/atelier");

    private final BoucleService boucleService;

    public BoucleController(BoucleService boucleService) {
        this.boucleService = boucleService;
    }

    /** A9 : boucle en cours (ou la plus récente). */
    @GetMapping
    public String afficher(Model model) {
        return page(model, boucleService.page(null));
    }

    /** A9 : boucle choisie dans la liste (404 si elle n'existe pas). */
    @GetMapping("/{id}")
    public String afficher(@PathVariable Integer id, Model model) {
        return page(model, boucleService.page(id));
    }

    /** Attributs du layout app.html : feature, entrée de navbar, fil d'Ariane. */
    private String page(Model model, BouclesVue vue) {
        model.addAttribute("vue", vue);
        model.addAttribute("feature", LISTE);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", List.of(ATELIER, Map.of("libelle", "Boucles de livraison")));
        return "app";
    }
}
