package com.tgv.tgv_workfloor.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;

import com.tgv.tgv_workfloor.dto.ClientFormulaire;
import com.tgv.tgv_workfloor.dto.ListeCatalogueVue;
import com.tgv.tgv_workfloor.dto.Onglet;
import com.tgv.tgv_workfloor.dto.PieceFormulaire;
import com.tgv.tgv_workfloor.service.BoucleService;
import com.tgv.tgv_workfloor.service.CatalogueService;
import com.tgv.tgv_workfloor.service.SuiviPieceService;

/** Page de test des composants (style Storybook), réservée au développement. */
@Controller
public class LibrairieController {

    private static final String FEATURE = "feature/librairie/librairie";

    private final CatalogueService catalogueService;
    private final BoucleService boucleService;
    private final SuiviPieceService suiviPieceService;

    public LibrairieController(CatalogueService catalogueService, BoucleService boucleService,
                               SuiviPieceService suiviPieceService) {
        this.catalogueService = catalogueService;
        this.boucleService = boucleService;
        this.suiviPieceService = suiviPieceService;
    }

    @GetMapping("/librairie")
    public String afficher(Model model) {
        model.addAttribute("feature", FEATURE);
        // La librairie a son propre volet de navigation : pas de navbar ni de header
        model.addAttribute("masquerNavigation", true);
        ajouterClientExemple(model);
        ajouterCatalogueExemple(model);
        // Boucles de la maquette A9 (données d'exemple : les stories ne dépendent pas de la base)
        model.addAttribute("bouclesExemple", ExemplesBoucles.vue());
        // Groupe Suivi des pièces : première page (toutes les pièces) et onglet Livrées
        model.addAttribute("suiviExemple", suiviPieceService.lister(null, 1));
        model.addAttribute("suiviLivreesExemple", suiviPieceService.lister("LIVREE", 1));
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

    /**
     * Données du groupe Catalogue : la liste de la maquette A10 (les lignes ont la méthode verrouillee(),
     * qu'une map ne peut pas imiter), une pièce à supprimer et un formulaire en erreur (poids au-delà de 50 kg).
     */
    private void ajouterCatalogueExemple(Model model) {
        model.addAttribute("catalogueExemple", catalogueService.lister(null, null, 1));
        model.addAttribute("pieceExemple", catalogueService.trouver(102));

        PieceFormulaire piece = catalogueService.formulaire(105);
        piece.setPoids(new BigDecimal("54.5"));
        BindingResult erreurs = new BeanPropertyBindingResult(piece, "piece");
        erreurs.rejectValue("poids", "DecimalMax", "Poids maximum d’une pièce : 50 kg.");

        model.addAttribute("piece", piece);
        model.addAttribute(BindingResult.MODEL_KEY_PREFIX + "piece", erreurs);
    }
}