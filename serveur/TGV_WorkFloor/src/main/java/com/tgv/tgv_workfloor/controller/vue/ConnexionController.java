package com.tgv.tgv_workfloor.controller.vue;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Affiche la page de connexion. L'envoi du formulaire (POST /connexion)
 * est traité par Spring Security, pas par ce contrôleur.
 */
@Controller
public class ConnexionController {

    /**
     * GET /connexion : renvoie le template feature/connexion/connexion,
     * ou redirige vers le tableau de bord si l'utilisateur est déjà connecté.
     */
    @GetMapping("/connexion")
    public String afficherConnexion(Authentication authentification) {
        if (authentification != null && authentification.isAuthenticated()
                && !(authentification instanceof AnonymousAuthenticationToken)) {
            return "redirect:/atelier";
        }
        return "feature/connexion/connexion";
    }
}
