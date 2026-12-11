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
import com.tgv.tgv_workfloor.service.SuiviPieceService;

/** Page de test des composants (style Storybook), réservée au développement. */
@Controller
public class LibrairieController {

    private static final String FEATURE = "feature/librairie/librairie";

    private final BoucleService boucleService;
    private final SuiviPieceService suiviPieceService;

    public LibrairieController(BoucleService boucleService, SuiviPieceService suiviPieceService) {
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
        // Boucles de la maquette A9 (la boucle en cours est affichée à droite)
        model.addAttribute("bouclesExemple", boucleService.page(null));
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
     * Données du groupe Catalogue : exemples de la maquette A10 (les lignes ont la méthode verrouillee(),
     * qu'une map ne peut pas imiter), une pièce à retirer et un formulaire en erreur (poids au-delà de 50 kg).
     * La librairie reste indépendante de la base : ces pièces ne sont pas enregistrées.
     */
    private void ajouterCatalogueExemple(Model model) {
        ListeCatalogueVue.Ligne verrouillee = new ListeCatalogueVue.Ligne(101, "CAT-101", "Platine de fixation",
                "18 kg", "CMD-0191", 191);
        ListeCatalogueVue.Ligne libre = new ListeCatalogueVue.Ligne(102, "CAT-102", "Platine acier 600 × 400",
                "28 kg", null, null);
        List<Onglet> onglets = List.of(
                new Onglet("Toutes", 9L, "/atelier/catalogue?filtre=toutes", true),
                new Onglet("Modifiables", 6L, "/atelier/catalogue?filtre=modifiables", false),
                new Onglet("Sur commande en cours", 3L, "/atelier/catalogue?filtre=commande", false));
        model.addAttribute("catalogueExemple",
                new ListeCatalogueVue(List.of(verrouillee, libre), 2, 1, 1, null, "toutes", onglets));
        model.addAttribute("pieceExemple", libre);

        PieceFormulaire piece = new PieceFormulaire();
        piece.setId(105);
        piece.setReference("CAT-105");
        piece.setDesignation("Équerre renforcée 200 mm");
        piece.setPoids(new BigDecimal("54.5"));
        BindingResult erreurs = new BeanPropertyBindingResult(piece, "piece");
        erreurs.rejectValue("poids", "DecimalMax", "Poids maximum d’une pièce : 50 kg.");

        model.addAttribute("piece", piece);
        model.addAttribute(BindingResult.MODEL_KEY_PREFIX + "piece", erreurs);
    }
}