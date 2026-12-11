package com.tgv.tgv_workfloor.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.tgv.tgv_workfloor.dto.CommandesVue.LigneCommande;
import com.tgv.tgv_workfloor.dto.MessageFlash;
import com.tgv.tgv_workfloor.dto.Onglet;
import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.SuiviPiecesVue;
import com.tgv.tgv_workfloor.dto.SuiviPiecesVue.Ligne;
import com.tgv.tgv_workfloor.exception.PieceCommandeIntrouvableException;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;

/**
 * Données de la page Suivi de l'état des pièces (maquette A7) : les pièces fabriquées pour les commandes,
 * leur état et le changement d'état.
 * Le client, la référence et la livraison viennent de la commande (CommandeService).
 * TODO : remplacer ces données par l'entité Exemplaire et son repository (table EXEMPLAIRE) ;
 * enregistrer le changement d'état (et date_fabrication à partir de « Fabriquée »).
 */
@Service
public class SuiviPieceService {

    /** Pièces par page : la liste tient à l'écran sans défilement (maquette A7, écran de 900px de haut). */
    static final int TAILLE_PAGE = 9;

    private static final String URL_LISTE = "/atelier/pieces";

    /** Valeur de l'onglet qui n'applique aucun filtre. */
    public static final String TOUTES = "TOUTES";

    /** États affichés en onglets et proposés dans « Changer l'état », dans l'ordre du cycle de fabrication. */
    private static final List<EtatExemplaire> ETATS = List.of(
            EtatExemplaire.A_FAIRE, EtatExemplaire.EN_FABRICATION, EtatExemplaire.FABRIQUEE, EtatExemplaire.LIVREE);

    /** Pièce de démonstration (données de la maquette) ; idCommande : commande pour laquelle elle est fabriquée. */
    private record PieceSuivie(int id, String designation, int poidsKg, int idCommande, EtatExemplaire etat) {

        String reference() {
            return "P-" + id;
        }
    }

    /** Pièces de la maquette A7 : 40 pièces (6 à faire, 8 en fabrication, 14 fabriquées, 12 livrées). */
    private static final List<PieceSuivie> PIECES = List.of(
            new PieceSuivie(2053, "Garde-corps 2,5 m", 96, 191, EtatExemplaire.A_FAIRE),
            new PieceSuivie(2061, "Couvercle de cuve", 230, 192, EtatExemplaire.A_FAIRE),
            new PieceSuivie(2062, "Bride de tuyauterie DN 200", 14, 192, EtatExemplaire.A_FAIRE),
            new PieceSuivie(2063, "Cadre de portail", 120, 194, EtatExemplaire.A_FAIRE),
            new PieceSuivie(2064, "Support de palier", 22, 194, EtatExemplaire.A_FAIRE),
            new PieceSuivie(2065, "Équerre renforcée 200 mm", 5, 191, EtatExemplaire.A_FAIRE),

            new PieceSuivie(2052, "Platine de fixation", 18, 191, EtatExemplaire.EN_FABRICATION),
            new PieceSuivie(2060, "Cuve inox 500 L", 310, 192, EtatExemplaire.EN_FABRICATION),
            new PieceSuivie(2066, "Rampe d'accès", 85, 194, EtatExemplaire.EN_FABRICATION),
            new PieceSuivie(2067, "Grille de protection 1 × 2 m", 31, 194, EtatExemplaire.EN_FABRICATION),
            new PieceSuivie(2068, "Marchepied", 26, 193, EtatExemplaire.EN_FABRICATION),
            new PieceSuivie(2069, "Poutre IPN 200 — 3 m", 96, 194, EtatExemplaire.EN_FABRICATION),
            new PieceSuivie(2070, "Flasque de cuve", 44, 192, EtatExemplaire.EN_FABRICATION),
            new PieceSuivie(2071, "Chape de vérin", 12, 194, EtatExemplaire.EN_FABRICATION),

            new PieceSuivie(2040, "Garde-corps 2,5 m", 96, 190, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2041, "Platine acier 600 × 400", 28, 190, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2042, "Lot de visserie M16", 6, 190, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2043, "Support de palier", 22, 189, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2044, "Équerre renforcée 200 mm", 5, 189, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2045, "Poutre IPN 200 — 3 m", 96, 189, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2046, "Bride de tuyauterie DN 200", 14, 185, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2047, "Cadre de portail", 120, 184, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2048, "Marchepied", 26, 184, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2049, "Rampe d'accès", 85, 190, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2050, "Flasque de cuve", 44, 189, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2051, "Poutre IPN 200 — 3 m", 96, 191, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2056, "Châssis de remorque", 300, 193, EtatExemplaire.FABRIQUEE),
            new PieceSuivie(2057, "Timon de remorque", 80, 193, EtatExemplaire.FABRIQUEE),

            new PieceSuivie(2021, "Cadre de portail", 120, 187, EtatExemplaire.LIVREE),
            new PieceSuivie(2022, "Timon de remorque", 80, 186, EtatExemplaire.LIVREE),
            new PieceSuivie(2030, "Poutre IPN 200 — 3 m", 96, 188, EtatExemplaire.LIVREE),
            new PieceSuivie(2031, "Platine acier 600 × 400", 28, 187, EtatExemplaire.LIVREE),
            new PieceSuivie(2032, "Garde-corps 2,5 m", 96, 188, EtatExemplaire.LIVREE),
            new PieceSuivie(2033, "Couvercle de cuve", 230, 188, EtatExemplaire.LIVREE),
            new PieceSuivie(2034, "Support de palier", 22, 188, EtatExemplaire.LIVREE),
            new PieceSuivie(2035, "Lot de visserie M16", 6, 187, EtatExemplaire.LIVREE),
            new PieceSuivie(2036, "Équerre renforcée 200 mm", 5, 186, EtatExemplaire.LIVREE),
            new PieceSuivie(2037, "Bride de tuyauterie DN 200", 14, 186, EtatExemplaire.LIVREE),
            new PieceSuivie(2038, "Platine de fixation", 18, 186, EtatExemplaire.LIVREE),
            new PieceSuivie(2039, "Marchepied", 26, 187, EtatExemplaire.LIVREE));

    private final CommandeService commandeService;

    public SuiviPieceService(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    /**
     * Liste paginée des pièces, de la première à fabriquer à la dernière livrée, filtrée par onglet.
     * @param etat  'TOUTES' (défaut, ou valeur inconnue) ou le nom d'un état affiché en onglet
     * @param page  numéro de page à partir de 1 (ramené dans les bornes)
     */
    public SuiviPiecesVue lister(String etat, int page) {
        EtatExemplaire filtre = etatAffiche(etat);
        List<PieceSuivie> triees = PIECES.stream()
                .sorted(Comparator.comparing(PieceSuivie::etat).thenComparing(PieceSuivie::reference))
                .toList();
        List<PieceSuivie> resultat = triees.stream().filter(p -> filtre == null || p.etat() == filtre).toList();

        PageDeListe<PieceSuivie> decoupage = PageDeListe.decouper(resultat, page, TAILLE_PAGE);
        List<Ligne> lignes = decoupage.elements().stream().map(this::versLigne).toList();

        return new SuiviPiecesVue(lignes, decoupage.total(), decoupage.page(), decoupage.pages(),
                filtre == null ? TOUTES : filtre.name(), onglets(filtre));
    }

    /**
     * Change l'état d'une pièce : seuls les états à venir sont acceptés, jamais un retour en arrière.
     * @return le message à afficher (succès, information si l'état est inchangé, erreur sinon)
     */
    public MessageFlash changerEtat(Integer id, String etatDemande) {
        PieceSuivie piece = PIECES.stream().filter(p -> p.id() == id).findFirst()
                .orElseThrow(() -> new PieceCommandeIntrouvableException(id));
        EtatExemplaire cible = etatAffiche(etatDemande);
        if (cible == null) {
            return MessageFlash.erreur("État inconnu : la pièce " + piece.reference() + " n'a pas été modifiée.");
        }
        if (cible == piece.etat()) {
            return MessageFlash.information("La pièce " + piece.reference() + " est déjà « " + cible.getLibelle() + " ».");
        }
        if (cible.ordinal() < piece.etat().ordinal()) {
            return MessageFlash.erreur("La pièce " + piece.reference() + " ne peut pas repasser de « "
                    + piece.etat().getLibelle() + " » à « " + cible.getLibelle() + " ».");
        }
        return MessageFlash.succes("Pièce " + piece.reference() + " : état changé en « " + cible.getLibelle() + " ».");
    }

    private Ligne versLigne(PieceSuivie p) {
        // Les commandes viennent de la base ; une pièce de démonstration peut renvoyer à une commande absente
        // du jeu de données : elle s'affiche alors avec sa seule référence, sans lien ni client.
        Optional<LigneCommande> commande = commandeService.resume(p.idCommande());
        List<Option> choix = choixEtat(p.etat());
        // L'état proposé par défaut est le suivant dans le cycle ; une pièce livrée n'a plus que « Livrée »
        String suivant = choix.get(0).valeur();
        return new Ligne(p.id(), p.reference(), p.designation(),
                commande.map(LigneCommande::reference).orElse("CMD-%04d".formatted(p.idCommande())),
                commande.map(LigneCommande::url).orElse(null),
                commande.map(LigneCommande::client).orElse("—"), p.poidsKg() + " kg",
                commande.map(c -> c.livraisonPrevue().substring(0, 5)).orElse("—"),
                p.etat().getLibelle(), p.etat().getTon(), suivant, choix);
    }

    /** États vers lesquels la pièce peut passer : les suivants du cycle, ou son état actuel si elle est livrée. */
    private static List<Option> choixEtat(EtatExemplaire actuel) {
        List<EtatExemplaire> suivants = ETATS.stream().filter(e -> e.ordinal() > actuel.ordinal()).toList();
        List<EtatExemplaire> choix = suivants.isEmpty() ? List.of(actuel) : suivants;
        return choix.stream().map(e -> new Option(e.name(), e.getLibelle())).toList();
    }

    /** Onglets « Toutes » puis un par état ; chacun mène à la première page de la liste filtrée. */
    private List<Onglet> onglets(EtatExemplaire actif) {
        Map<EtatExemplaire, Long> parEtat = PIECES.stream()
                .collect(Collectors.groupingBy(PieceSuivie::etat, Collectors.counting()));
        List<Onglet> onglets = new ArrayList<>();
        onglets.add(new Onglet("Toutes", (long) PIECES.size(), URL_LISTE, actif == null));
        for (EtatExemplaire e : ETATS) {
            onglets.add(new Onglet(e.getLibelleOnglet(), parEtat.getOrDefault(e, 0L), URL_LISTE + "?etat=" + e.name(),
                    e == actif));
        }
        return onglets;
    }

    /** État demandé parmi ceux affichés en onglets, ou null (toutes les pièces) si la valeur est absente ou inconnue. */
    private static EtatExemplaire etatAffiche(String valeur) {
        return Arrays.stream(EtatExemplaire.values())
                .filter(ETATS::contains)
                .filter(e -> e.name().equals(valeur))
                .findFirst()
                .orElse(null);
    }
}
