package com.tgv.tgv_workfloor.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import com.tgv.tgv_workfloor.dto.ListeCatalogueVue;
import com.tgv.tgv_workfloor.dto.Onglet;
import com.tgv.tgv_workfloor.dto.PieceFormulaire;
import com.tgv.tgv_workfloor.exception.PieceIntrouvableException;

/**
 * Données des pages Catalogue des pièces.
 * TODO : remplacer ces données par l'entité PieceCatalogue et son repository (table PIECE_CATALOGUE) ;
 * « sur commande en cours » = la pièce figure sur une ligne d'une commande non encore livrée.
 */
@Service
public class CatalogueService {

    /** Pièces par page : la liste tient à l'écran sans défilement (comme la liste des clients). */
    static final int TAILLE_PAGE = 8;

    public static final String FILTRE_TOUTES = "toutes";
    public static final String FILTRE_MODIFIABLES = "modifiables";
    public static final String FILTRE_COMMANDE = "commande";

    private static final String URL_LISTE = "/atelier/catalogue";

    /** Pièces de la maquette A10, triées par référence. */
    private static final List<PieceExemple> PIECES = List.of(
            new PieceExemple(101, "CAT-101", "Platine de fixation", "Acier S235", new BigDecimal("18"), "CMD-0191", 191),
            new PieceExemple(102, "CAT-102", "Platine acier 600 × 400", "Acier S235", new BigDecimal("28"), null, null),
            new PieceExemple(103, "CAT-103", "Lot de visserie M16", "Acier zingué", new BigDecimal("6"), null, null),
            new PieceExemple(104, "CAT-104", "Garde-corps 2,5 m", "Acier galvanisé", new BigDecimal("42"), "CMD-0191", 191),
            new PieceExemple(105, "CAT-105", "Équerre renforcée 200 mm", "Acier S355", new BigDecimal("4.5"), null, null),
            new PieceExemple(106, "CAT-106", "Couvercle de cuve Ø 800", "Inox 304L", new BigDecimal("35"), "CMD-0192", 192),
            new PieceExemple(107, "CAT-107", "Timon de remorque", "Acier S355", new BigDecimal("48"), "CMD-0193", 193),
            new PieceExemple(108, "CAT-108", "Support de palier", "Fonte GS", new BigDecimal("22"), null, null),
            new PieceExemple(109, "CAT-109", "Grille de protection 1 × 2 m", "Acier galvanisé", new BigDecimal("31"), null, null));

    /**
     * Liste paginée du catalogue, filtrée par référence ou désignation (recherche) et par onglet (filtre).
     * @param filtre « toutes » (défaut, ou valeur inconnue), « modifiables » ou « commande »
     * @param page numéro de page à partir de 1 (ramené dans les bornes)
     */
    public ListeCatalogueVue lister(String recherche, String filtre, int page) {
        String texte = recherche == null ? "" : recherche.trim();
        String texteMinuscule = texte.toLowerCase(Locale.FRENCH);
        List<PieceExemple> trouvees = PIECES.stream()
                .filter(p -> texte.isEmpty()
                        || p.reference().toLowerCase(Locale.FRENCH).contains(texteMinuscule)
                        || p.designation().toLowerCase(Locale.FRENCH).contains(texteMinuscule))
                .toList();

        String filtreActif = switch (filtre == null ? "" : filtre) {
            case FILTRE_MODIFIABLES -> FILTRE_MODIFIABLES;
            case FILTRE_COMMANDE -> FILTRE_COMMANDE;
            default -> FILTRE_TOUTES;
        };
        Predicate<PieceExemple> condition = switch (filtreActif) {
            case FILTRE_MODIFIABLES -> p -> p.commande() == null;
            case FILTRE_COMMANDE -> p -> p.commande() != null;
            default -> p -> true;
        };
        List<PieceExemple> resultat = trouvees.stream().filter(condition).toList();
        long nbSurCommande = trouvees.stream().filter(p -> p.commande() != null).count();

        PageDeListe<PieceExemple> decoupage = PageDeListe.decouper(resultat, page, TAILLE_PAGE);
        List<ListeCatalogueVue.Ligne> lignes = decoupage.elements().stream().map(CatalogueService::ligne).toList();

        String rechercheGardee = texte.isEmpty() ? null : texte;
        List<Onglet> onglets = List.of(
                onglet("Toutes", trouvees.size(), rechercheGardee, FILTRE_TOUTES, filtreActif),
                onglet("Modifiables", trouvees.size() - nbSurCommande, rechercheGardee, FILTRE_MODIFIABLES, filtreActif),
                onglet("Sur commande en cours", nbSurCommande, rechercheGardee, FILTRE_COMMANDE, filtreActif));

        return new ListeCatalogueVue(lignes, decoupage.total(), decoupage.page(), decoupage.pages(), rechercheGardee,
                filtreActif, onglets);
    }

    /** Onglet de filtre : il garde la recherche en cours et mène à la première page de la liste filtrée. */
    private static Onglet onglet(String libelle, long nombre, String recherche, String filtre, String filtreActif) {
        String url = UriComponentsBuilder.fromPath(URL_LISTE)
                .queryParamIfPresent("q", java.util.Optional.ofNullable(recherche))
                .queryParam("filtre", filtre)
                .encode()
                .toUriString();
        return new Onglet(libelle, nombre, url, filtre.equals(filtreActif));
    }

    /** Ligne de la pièce, ou PieceIntrouvableException (404). */
    public ListeCatalogueVue.Ligne trouver(Integer id) {
        return ligne(exemple(id));
    }

    /** Formulaire pré-rempli avec les informations de la pièce. */
    public PieceFormulaire formulaire(Integer id) {
        PieceExemple p = exemple(id);
        PieceFormulaire formulaire = new PieceFormulaire();
        formulaire.setId(p.id());
        formulaire.setReference(p.reference());
        formulaire.setDesignation(p.designation());
        formulaire.setMatiere(p.matiere());
        formulaire.setPoids(p.poids());
        return formulaire;
    }

    /** Message affiché quand une pièce figure sur une commande non livrée (ni modification ni suppression). */
    public String messageVerrouillee(ListeCatalogueVue.Ligne piece) {
        return "« " + piece.designation() + " » figure sur la commande " + piece.commande()
                + ", pas encore livrée : elle ne peut être ni modifiée ni supprimée.";
    }

    /** Poids affiché à la française, sans décimales inutiles : « 18 kg », « 4,5 kg ». */
    public static String poidsAffiche(BigDecimal poids) {
        DecimalFormat format = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.FRENCH));
        return format.format(poids) + " kg";
    }

    private static ListeCatalogueVue.Ligne ligne(PieceExemple p) {
        return new ListeCatalogueVue.Ligne(p.id(), p.reference(), p.designation(), p.matiere(), poidsAffiche(p.poids()),
                p.commande(), p.commandeId());
    }

    private PieceExemple exemple(Integer id) {
        return PIECES.stream().filter(p -> p.id().equals(id)).findFirst()
                .orElseThrow(() -> new PieceIntrouvableException(id));
    }

    /** Pièce de démonstration (données de la maquette) ; commande : commande non livrée qui la contient, ou null. */
    private record PieceExemple(Integer id, String reference, String designation, String matiere, BigDecimal poids,
                                String commande, Integer commandeId) {
    }
}
