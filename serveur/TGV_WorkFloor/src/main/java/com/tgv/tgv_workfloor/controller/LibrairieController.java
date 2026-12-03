package com.tgv.tgv_workfloor.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;

import com.tgv.tgv_workfloor.dto.ClientFormulaire;

/** Page de test des composants (style Storybook), réservée au développement. */
@Controller
public class LibrairieController {

    private static final String FEATURE = "feature/librairie/librairie";

    @GetMapping("/librairie")
    public String afficher(Model model) {
        model.addAttribute("feature", FEATURE);
        // La librairie a son propre volet de navigation : pas de navbar ni de header
        model.addAttribute("masquerNavigation", true);
        ajouterClientExemple(model);
        return "app";
    }

    /**
     * Formulaire client d'exemple (maquette A3, erreur sur le téléphone) pour les stories du groupe Clients :
     * un formulaire lié (th:object / th:field) exige un vrai objet et ses erreurs dans le modèle.
     */
    private void ajouterClientExemple(Model model) {
        ClientFormulaire client = new ClientFormulaire();
        client.setId(8);
        client.setNom("Scierie Marty");
        client.setAdresseNumeroVoie("Lieu-dit La Roque");
        client.setCodePostal("12510");
        client.setVille("Druelle");
        client.setTelephone("05 65 42");

        BindingResult erreurs = new BeanPropertyBindingResult(client, "client");
        erreurs.rejectValue("telephone", "Pattern", "Numéro invalide : 10 chiffres attendus.");

        model.addAttribute("client", client);
        model.addAttribute(BindingResult.MODEL_KEY_PREFIX + "client", erreurs);
    }
}
