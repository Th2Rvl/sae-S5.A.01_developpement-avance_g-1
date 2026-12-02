package com.tgv.tgv_workfloor.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Page de test des composants (style Storybook), réservée au développement. */
@Controller
public class LibrairieController {

    private static final String FEATURE = "feature/librairie/librairie";

    @GetMapping("/librairie")
    public String afficher(Model model) {
        model.addAttribute("feature", FEATURE);
        // La librairie a son propre volet de navigation : pas de navbar ni de header
        model.addAttribute("masquerNavigation", true);
        return "app";
    }
}