package com.tgv.tgv_workfloor.controller.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tgv.tgv_workfloor.dto.CommandeVue;
import com.tgv.tgv_workfloor.dto.ResultatPreparation;
import com.tgv.tgv_workfloor.service.CommandeService;
import com.tgv.tgv_workfloor.service.PreparationEnCours;
import com.tgv.tgv_workfloor.service.PreparationLivraisonService;

/**
 * Pages Commandes de l'interface Atelier (liste filtrée, détail et préparation de la livraison du jeudi),
 * affichées dans le layout app.html.
 */
@Controller
public class CommandeController {

    private static final String FEATURE_LISTE = "feature/commandes/commandes";
    private static final String FEATURE_DETAIL = "feature/commandes/commande";
    private static final String FEATURE_PREPARATION = "feature/commandes/preparation";
    private static final String PAGE_ACTIVE = "commandes";

    private static final Map<String, String> FIL_ATELIER = Map.of("libelle", "Atelier", "url", "/atelier");
    private static final Map<String, String> FIL_COMMANDES = Map.of("libelle", "Commandes", "url", "/atelier/commandes");

    private final CommandeService commandeService;
    private final PreparationLivraisonService preparationLivraisonService;
    /** Préparation de l'opérateur connecté (bean de session), en attendant son enregistrement en base. */
    private final PreparationEnCours preparationEnCours;

    public CommandeController(CommandeService commandeService, PreparationLivraisonService preparationLivraisonService,
                              PreparationEnCours preparationEnCours) {
        this.commandeService = commandeService;
        this.preparationLivraisonService = preparationLivraisonService;
        this.preparationEnCours = preparationEnCours;
    }

    @GetMapping("/atelier/commandes")
    public String afficherListe(@RequestParam(required = false) String client,
                                @RequestParam(required = false) String etat,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
                                @RequestParam(defaultValue = "1") int page,
                                Model model) {
        model.addAttribute("feature", FEATURE_LISTE);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", List.of(FIL_ATELIER, Map.of("libelle", "Commandes")));
        model.addAttribute("commandes", commandeService.lister(client, etat, dateDebut, page));
        return "app";
    }

    @GetMapping("/atelier/commandes/nouvelle")
    public String afficherCreation(Model model) {
        model.addAttribute("feature", FEATURE_DETAIL);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", List.of(FIL_ATELIER, FIL_COMMANDES, Map.of("libelle", "Nouvelle commande")));
        model.addAttribute("commande", commandeService.nouvelle());
        return "app";
    }

    /** A11 : choix des commandes à livrer jeudi et composition des colis. */
    @GetMapping("/atelier/commandes/preparation")
    public String afficherPreparation(Model model) {
        model.addAttribute("feature", FEATURE_PREPARATION);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", List.of(FIL_ATELIER, FIL_COMMANDES, Map.of("libelle", "Préparer la livraison")));
        model.addAttribute("preparation", preparationLivraisonService.preparer(preparationEnCours));
        return "app";
    }

    /**
     * A11 : envoi du formulaire de préparation (cases cochées + bouton : actualiser, emballer-&lt;id&gt;,
     * retirer-&lt;id&gt;, valider), puis redirection (vers la préparation, ou la liste des commandes une fois validée).
     */
    @PostMapping("/atelier/commandes/preparation")
    public String traiterPreparation(@RequestParam(defaultValue = "actualiser") String action,
                                     @RequestParam(required = false) List<Integer> commandes,
                                     @RequestParam Map<String, String> champs,
                                     RedirectAttributes redirection) {
        ResultatPreparation resultat = preparationLivraisonService.traiter(preparationEnCours, action, commandes, champs);
        if (resultat.message() != null) {
            resultat.message().ajouterA(redirection);
        }
        return "redirect:" + resultat.redirection();
    }

    @GetMapping("/atelier/commandes/{id}")
    public String afficherDetail(@PathVariable int id, Model model) {
        CommandeVue commande = commandeService.obtenir(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("feature", FEATURE_DETAIL);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", List.of(FIL_ATELIER, FIL_COMMANDES, Map.of("libelle", commande.reference())));
        model.addAttribute("commande", commande);
        return "app";
    }
}
