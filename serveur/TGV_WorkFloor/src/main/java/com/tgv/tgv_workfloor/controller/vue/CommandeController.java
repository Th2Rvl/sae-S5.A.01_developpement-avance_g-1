package com.tgv.tgv_workfloor.controller.vue;

import java.time.LocalDate;
import java.util.ArrayList;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.tgv.tgv_workfloor.dto.CommandeVue;
import com.tgv.tgv_workfloor.dto.CommandesVue.LigneCommande;
import com.tgv.tgv_workfloor.dto.MessageFlash;
import com.tgv.tgv_workfloor.dto.SaisieCommande;
import com.tgv.tgv_workfloor.exception.CommandeIntrouvableException;
import com.tgv.tgv_workfloor.exception.CommandeRefuseeException;
import com.tgv.tgv_workfloor.dto.ResultatPreparation;
import com.tgv.tgv_workfloor.service.CommandeService;
import com.tgv.tgv_workfloor.service.PreparationEnCours;
import com.tgv.tgv_workfloor.service.PreparationLivraisonService;

/**
 * Pages Commandes de l'interface Atelier, affichées dans le layout app.html : liste filtrée (A5), détail (A6),
 * création (US03), modification et suppression (US04). Chaque écriture est un POST suivi d'une redirection
 * avec un message ; une saisie refusée réaffiche la page avec ses erreurs.
 */
@Controller
public class CommandeController {

    private static final String FEATURE_LISTE = "feature/commandes/commandes";
    private static final String FEATURE_DETAIL = "feature/commandes/commande";
    private static final String FEATURE_PREPARATION = "feature/commandes/preparation";
    private static final String FEATURE_SUPPRESSION = "feature/commandes/supprimer";
    private static final String PAGE_ACTIVE = "commandes";
    private static final String REDIRECTION_LISTE = "redirect:/atelier/commandes";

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
        model.addAttribute("commandes", commandeService.lister(client, etat, dateDebut, page));
        return page(model, FEATURE_LISTE, List.of(FIL_ATELIER, Map.of("libelle", "Commandes")));
    }

    @GetMapping("/atelier/commandes/nouvelle")
    public String afficherCreation(Model model) {
        model.addAttribute("commande", commandeService.nouvelle());
        return pageCreation(model);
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
        CommandeVue commande = commandeService.obtenir(id).orElseThrow(() -> new CommandeIntrouvableException(id));
        model.addAttribute("commande", commande);
        return pageDetail(model, commande);
    }

    /** US03 : création ; retour au détail de la nouvelle commande, ou formulaire réaffiché avec les erreurs. */
    @PostMapping("/atelier/commandes")
    public String creer(@RequestParam(required = false) String client,
                        @RequestParam(required = false) String livraisonPrevue,
                        @RequestParam(required = false) List<Integer> pieces,
                        @RequestParam(required = false) Integer nouvellePiece,
                        @RequestParam(required = false) String ajouter,
                        @RequestParam(required = false) Integer retirer,
                        Model model, RedirectAttributes redirection) {
        List<Integer> choisies = pieces == null ? new ArrayList<>() : new ArrayList<>(pieces);
        // « Ajouter la pièce » et « Retirer » réaffichent le formulaire sans rien enregistrer.
        if (ajouter != null || retirer != null) {
            if (ajouter != null && nouvellePiece != null) {
                choisies.add(nouvellePiece);
            }
            if (retirer != null) {
                choisies.remove(retirer);
            }
            model.addAttribute("commande", commandeService.saisieRefusee(null,
                    new SaisieCommande(client, livraisonPrevue, choisies)));
            return pageCreation(model);
        }
        SaisieCommande saisie = new SaisieCommande(client, livraisonPrevue, choisies);
        try {
            LigneCommande commande = commandeService.creer(saisie);
            MessageFlash.succes("Commande " + commande.reference() + " créée.").ajouterA(redirection);
            return "redirect:" + commande.url();
        } catch (CommandeRefuseeException e) {
            model.addAttribute("commande", commandeService.saisieRefusee(null, saisie));
            erreurs(model, e);
            return pageCreation(model);
        }
    }

    /** US04 : modification ; retour au détail, ou formulaire réaffiché avec les erreurs. */
    @PostMapping("/atelier/commandes/{id}")
    public String modifier(@PathVariable int id,
                           @RequestParam(required = false) String client,
                           @RequestParam(required = false) String livraisonPrevue,
                           Model model, RedirectAttributes redirection) {
        SaisieCommande saisie = new SaisieCommande(client, livraisonPrevue);
        try {
            LigneCommande commande = commandeService.modifier(id, saisie);
            MessageFlash.succes("Commande " + commande.reference() + " enregistrée.").ajouterA(redirection);
            return "redirect:" + commande.url();
        } catch (CommandeRefuseeException e) {
            CommandeVue commande = commandeService.saisieRefusee(id, saisie);
            model.addAttribute("commande", commande);
            erreurs(model, e);
            return pageDetail(model, commande);
        }
    }

    /** US04 : page de confirmation (pas de fenêtre modale) ; refusée si la commande est partie en livraison. */
    @PostMapping("/atelier/commandes/{id}/pieces")
    public String ajouterPiece(@PathVariable int id,
                               @RequestParam(required = false) Integer nouvellePiece,
                               RedirectAttributes redirection) {
        try {
            String designation = commandeService.ajouterPiece(id, nouvellePiece);
            MessageFlash.succes("Pièce « " + designation + " » ajoutée à la commande.").ajouterA(redirection);
        } catch (CommandeRefuseeException e) {
            MessageFlash.erreur(e.getMessage()).ajouterA(redirection);
        }
        return "redirect:/atelier/commandes/" + id;
    }

    @GetMapping("/atelier/commandes/{id}/suppression")
    public String confirmerSuppression(@PathVariable int id, Model model, RedirectAttributes redirection) {
        try {
            LigneCommande commande = commandeService.confirmerSuppression(id);
            model.addAttribute("commande", commande);
            return page(model, FEATURE_SUPPRESSION, List.of(FIL_ATELIER, FIL_COMMANDES,
                    Map.of("libelle", commande.reference(), "url", commande.url()), Map.of("libelle", "Supprimer")));
        } catch (CommandeRefuseeException e) {
            MessageFlash.erreur(e.getMessage()).ajouterA(redirection);
            return "redirect:/atelier/commandes/" + id;
        }
    }

    /** US04 : suppression confirmée, retour à la liste. */
    @PostMapping("/atelier/commandes/{id}/suppression")
    public String supprimer(@PathVariable int id, RedirectAttributes redirection) {
        try {
            String reference = commandeService.supprimer(id);
            MessageFlash.succes("Commande " + reference + " supprimée.").ajouterA(redirection);
            return REDIRECTION_LISTE;
        } catch (CommandeRefuseeException e) {
            MessageFlash.erreur(e.getMessage()).ajouterA(redirection);
            return "redirect:/atelier/commandes/" + id;
        }
    }

    /** Erreurs de saisie affichées dans le bandeau de la page réaffichée (même attributs qu'un message flash). */
    private static void erreurs(Model model, CommandeRefuseeException e) {
        model.addAttribute("typeMessage", "erreur");
        model.addAttribute("message", String.join(" ", e.getErreurs()));
    }

    private String pageCreation(Model model) {
        return page(model, FEATURE_DETAIL, List.of(FIL_ATELIER, FIL_COMMANDES, Map.of("libelle", "Nouvelle commande")));
    }

    private String pageDetail(Model model, CommandeVue commande) {
        return page(model, FEATURE_DETAIL, List.of(FIL_ATELIER, FIL_COMMANDES, Map.of("libelle", commande.reference())));
    }

    /** Attributs du layout app.html : feature, entrée de navbar, fil d'Ariane. */
    private static String page(Model model, String feature, List<Map<String, String>> filAriane) {
        model.addAttribute("feature", feature);
        model.addAttribute("pageActive", PAGE_ACTIVE);
        model.addAttribute("filAriane", filAriane);
        return "app";
    }
}
