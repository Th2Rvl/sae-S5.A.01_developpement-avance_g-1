package com.tgv.tgv_workfloor.controller.vue;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Affiche la page de connexion. L'envoi du formulaire (POST /connexion)
 * est traité par Spring Security, pas par ce contrôleur.
 */
@Controller
public class ConnexionController {

    /** GET /connexion : renvoie le template feature/connexion/connexion. */
    @GetMapping("/connexion")
    public String afficherConnexion() {
        throw new UnsupportedOperationException("À implémenter");
    }
}
