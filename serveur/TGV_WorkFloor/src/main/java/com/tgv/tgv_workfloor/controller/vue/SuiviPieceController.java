package com.tgv.tgv_workfloor.controller.vue;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tgv.tgv_workfloor.service.SuiviPieceService;

/**
 * Page Suivi de l'état des pièces de l'interface Atelier (maquette A7), affichée dans le layout app.html.
 * Vue sur données statiques (SuiviPieceService) : le changement d'état est contrôlé et son message affiché,
 * sans rien enregistrer.
 */
@Controller
@RequestMapping("/atelier/pieces")
public class SuiviPieceController {

    private static final String LISTE = "feature/pieces/pieces";
    private static final String PAGE_ACTIVE = "pieces";
    private static final String REDIRECTION_LISTE = "redirect:/atelier/pieces";

    private static final Map<String, String> ATELIER = Map.of("libelle", "Atelier", "url", "/atelier");

    private final SuiviPieceService suiviPieceService;

    public SuiviPieceController(SuiviPieceService suiviPieceService) {
        this.suiviPieceService = suiviPieceService;
    }

    /** A7 : suivi des pièces, onglet par état (?etat=), pagination (?page=). */
    @GetMapping
    public String lister(@RequestParam(name = "etat", required = false) String etat,
                         @RequestParam(name = "page", defaultValue = "1") int page,
                         Model model) {
        model.addAttribute("liste", suiviPieceService.lister(etat, page));
        model.addAttribute("feature", LISTE);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", List.of(ATELIER, Map.of("libelle", "Pièces")));
        return "app";
    }

    /**
     * A7 : changement d'état d'une pièce (404 si elle n'existe pas) ; retour sur l'onglet et la page d'origine.
     * TODO : enregistrer le nouvel état quand l'entité existera.
     */
    @PostMapping("/{id}/etat")
    public String changerEtat(@PathVariable Integer id,
                              @RequestParam String etat,
                              @RequestParam(name = "onglet", required = false) String onglet,
                              @RequestParam(name = "page", defaultValue = "1") int page,
                              RedirectAttributes redirection) {
        suiviPieceService.changerEtat(id, etat).ajouterA(redirection);
        if (onglet != null && !onglet.isBlank()) {
            redirection.addAttribute("etat", onglet);
        }
        redirection.addAttribute("page", page);
        return REDIRECTION_LISTE;
    }
}
