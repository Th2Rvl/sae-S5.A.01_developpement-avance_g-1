package com.tgv.tgv_workfloor.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import com.tgv.tgv_workfloor.dto.ListeCatalogueVue;
import com.tgv.tgv_workfloor.dto.Onglet;
import com.tgv.tgv_workfloor.dto.PieceFormulaire;
import com.tgv.tgv_workfloor.exception.PieceIntrouvableException;
import com.tgv.tgv_workfloor.exception.PieceNonSupprimableException;
import com.tgv.tgv_workfloor.exception.PieceVerrouilleeException;
import com.tgv.tgv_workfloor.exception.ReferenceDejaUtiliseeException;
import com.tgv.tgv_workfloor.model.Commande;
import com.tgv.tgv_workfloor.model.PieceCatalogue;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;
import com.tgv.tgv_workfloor.repository.PieceCatalogueRepository;
import com.tgv.tgv_workfloor.repository.PieceEnCommande;

/**
 * Pages Catalogue des pièces : liste (recherche, onglets, pagination), création, modification et retrait,
 * lues et enregistrées dans la table PIECE_CATALOGUE.
 * « Sur commande en cours » = la pièce figure sur un exemplaire d'une commande non livrée (table EXEMPLAIRE).
 */
@Service
@Transactional(readOnly = true)
public class CatalogueService {

    /** Pièces par page : la liste tient à l'écran sans défilement (comme la liste des clients). */
    static final int TAILLE_PAGE = 8;

    public static final String FILTRE_TOUTES = "toutes";
    public static final String FILTRE_MODIFIABLES = "modifiables";
    public static final String FILTRE_COMMANDE = "commande";

    private static final String URL_LISTE = "/atelier/catalogue";

    private final PieceCatalogueRepository pieceRepository;

    public CatalogueService(PieceCatalogueRepository pieceRepository) {
        this.pieceRepository = pieceRepository;
    }

    /**
     * Liste paginée du catalogue, filtrée par référence ou désignation (recherche) et par onglet (filtre).
     * @param filtre « toutes » (défaut, ou valeur inconnue), « modifiables » ou « commande »
     * @param page numéro de page à partir de 1 (ramené dans les bornes)
     */
    public ListeCatalogueVue lister(String recherche, String filtre, int page) {
        String texte = recherche == null ? "" : recherche.trim();
        String texteMinuscule = texte.toLowerCase(Locale.FRENCH);
        List<PieceCatalogue> trouvees = pieceRepository.findByActifTrueOrderByReferenceAsc().stream()
                .filter(p -> texte.isEmpty()
                        || p.getReference().toLowerCase(Locale.FRENCH).contains(texteMinuscule)
                        || p.getDesignation().toLowerCase(Locale.FRENCH).contains(texteMinuscule))
                .toList();
        Map<Integer, Integer> commandes = commandesNonLivrees(trouvees);

        String filtreActif = switch (filtre == null ? "" : filtre) {
            case FILTRE_MODIFIABLES -> FILTRE_MODIFIABLES;
            case FILTRE_COMMANDE -> FILTRE_COMMANDE;
            default -> FILTRE_TOUTES;
        };
        Predicate<PieceCatalogue> condition = switch (filtreActif) {
            case FILTRE_MODIFIABLES -> p -> !commandes.containsKey(p.getId());
            case FILTRE_COMMANDE -> p -> commandes.containsKey(p.getId());
            default -> p -> true;
        };
        List<PieceCatalogue> resultat = trouvees.stream().filter(condition).toList();
        long nbSurCommande = trouvees.stream().filter(p -> commandes.containsKey(p.getId())).count();

        PageDeListe<PieceCatalogue> decoupage = PageDeListe.decouper(resultat, page, TAILLE_PAGE);
        List<ListeCatalogueVue.Ligne> lignes = decoupage.elements().stream()
                .map(p -> ligne(p, commandes.get(p.getId())))
                .toList();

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
                .queryParamIfPresent("q", Optional.ofNullable(recherche))
                .queryParam("filtre", filtre)
                .encode()
                .toUriString();
        return new Onglet(libelle, nombre, url, filtre.equals(filtreActif));
    }

    /** Ligne de la pièce, ou PieceIntrouvableException (404). */
    public ListeCatalogueVue.Ligne trouver(Integer id) {
        PieceCatalogue piece = piece(id);
        return ligne(piece, commandesNonLivrees(List.of(piece)).get(id));
    }

    /** Formulaire pré-rempli avec les informations de la pièce. */
    public PieceFormulaire formulaire(Integer id) {
        PieceCatalogue p = piece(id);
        PieceFormulaire formulaire = new PieceFormulaire();
        formulaire.setId(p.getId());
        formulaire.setReference(p.getReference());
        formulaire.setDesignation(p.getDesignation());
        formulaire.setPoids(p.getPoids());
        return formulaire;
    }

    /**
     * Crée la pièce (id null) ou met à jour la pièce existante, à partir d'un formulaire déjà validé.
     * La référence est unique (les pièces retirées du catalogue la réservent aussi, pour l'historique).
     * @return la désignation enregistrée
     * @throws ReferenceDejaUtiliseeException si une autre pièce porte déjà la référence
     * @throws PieceVerrouilleeException si la pièce figure sur une commande non livrée
     * @throws PieceIntrouvableException si la pièce à modifier n'existe pas ou est retirée
     */
    @Transactional
    public String enregistrer(PieceFormulaire formulaire) {
        String reference = nettoyer(formulaire.getReference());
        String designation = nettoyer(formulaire.getDesignation());

        PieceCatalogue existante = formulaire.getId() == null ? null : piece(formulaire.getId());
        if (existante != null) {
            Integer idCommande = commandesNonLivrees(List.of(existante)).get(existante.getId());
            if (idCommande != null) {
                throw new PieceVerrouilleeException(messageVerrouillee(ligne(existante, idCommande)));
            }
        }
        verifierReferenceDisponible(reference, formulaire.getId());

        if (existante == null) {
            pieceRepository.save(new PieceCatalogue(reference, designation, formulaire.getPoids()));
        } else {
            existante.modifier(reference, designation, formulaire.getPoids());
        }
        return designation;
    }

    /**
     * Retire la pièce du catalogue (colonne actif = false) : les commandes passées gardent leur historique.
     * @return la désignation de la pièce retirée
     * @throws PieceIntrouvableException si la pièce n'existe pas ou est déjà retirée
     * @throws PieceNonSupprimableException si la pièce figure sur une commande non livrée
     */
    @Transactional
    public String supprimer(Integer id) {
        PieceCatalogue piece = piece(id);
        Integer idCommande = commandesNonLivrees(List.of(piece)).get(id);
        if (idCommande != null) {
            throw new PieceNonSupprimableException(messageVerrouillee(ligne(piece, idCommande)));
        }
        piece.desactiver();
        return piece.getDesignation();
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

    private PieceCatalogue piece(Integer id) {
        return pieceRepository.findById(id)
                .filter(PieceCatalogue::isActif)
                .orElseThrow(() -> new PieceIntrouvableException(id));
    }

    /**
     * Première commande non livrée de chaque pièce (la plus ancienne, les commandes étant triées par id).
     * Une pièce absente de la map n'est sur aucune commande en cours.
     */
    private Map<Integer, Integer> commandesNonLivrees(List<PieceCatalogue> pieces) {
        if (pieces.isEmpty()) {
            return Map.of();
        }
        Map<Integer, Integer> parPiece = new HashMap<>();
        for (PieceEnCommande pieceEnCommande : pieceRepository.trouverCommandesNonLivrees(
                pieces.stream().map(PieceCatalogue::getId).toList(), EtatCommande.LIVREE)) {
            parPiece.putIfAbsent(pieceEnCommande.idPiece(), pieceEnCommande.idCommande());
        }
        return parPiece;
    }

    private void verifierReferenceDisponible(String reference, Integer id) {
        boolean dejaUtilisee = id == null
                ? pieceRepository.existsByReferenceIgnoreCase(reference)
                : pieceRepository.existsByReferenceIgnoreCaseAndIdNot(reference, id);
        if (dejaUtilisee) {
            throw new ReferenceDejaUtiliseeException(
                    "La référence " + reference + " est déjà utilisée par une autre pièce.");
        }
    }

    private static ListeCatalogueVue.Ligne ligne(PieceCatalogue p, Integer idCommande) {
        return new ListeCatalogueVue.Ligne(p.getId(), p.getReference(), p.getDesignation(),
                poidsAffiche(p.getPoids()),
                idCommande == null ? null : Commande.reference(idCommande),
                idCommande);
    }

    /** Espaces en trop retirés : «  Platine   de fixation » → « Platine de fixation ». */
    private static String nettoyer(String texte) {
        return texte.trim().replaceAll("\\s+", " ");
    }
}
