package com.tgv.tgv_workfloor.controller;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.tgv.tgv_workfloor.service.TableauDeBordService;

/** Page Tableau de bord de l'interface Atelier, affichée dans le layout app.html. */
@Controller
class TableauDeBordController {

    private static final String FEATURE = "feature/tableauDeBord/tableauDeBord";
    private static final String PAGE_ACTIVE = "tableauDeBord";
    private static final List<Map<String, String>> FIL_ARIANE = List.of(Map.of("libelle", "Atelier"));

    private final TableauDeBordService tableauDeBordService;

    TableauDeBordController(TableauDeBordService tableauDeBordService) {
        this.tableauDeBordService = tableauDeBordService;
    }

    /** GET / : la racine du site mène au tableau de bord. */
    @GetMapping("/")
    public String racine() {
        return "redirect:/atelier";
    }

    @GetMapping("/atelier")
    public String afficher(Model model) {
        model.addAttribute("feature", FEATURE);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", FIL_ARIANE);
        model.addAttribute("tableauDeBord", tableauDeBordService.obtenir());
        return "app";
    }
}
