package com.tgv.tgv_workfloor.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.tgv.tgv_workfloor.dto.MessageFlash;
import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue.Colis;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue.CommandePrete;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue.PieceAEmballer;
import com.tgv.tgv_workfloor.dto.PreparationLivraisonVue.PieceColis;
import com.tgv.tgv_workfloor.dto.ResultatPreparation;
import com.tgv.tgv_workfloor.service.ExemplesPreparation.CommandeExemple;
import com.tgv.tgv_workfloor.service.ExemplesPreparation.PieceExemple;
import com.tgv.tgv_workfloor.service.PreparationEnCours.ColisEnCours;

/**
 * Préparation de la livraison du jeudi (maquette A11, annexe du cahier des charges § 2.2) :
 * l'opérateur retient des commandes prêtes et répartit leurs pièces en colis ; l'application vérifie
 * qu'il y a au plus {@value #COLIS_MAX} colis et qu'aucun ne dépasse {@value #POIDS_MAX_COLIS} kg.
 *
 * <p>En attendant l'API, les commandes viennent d'ExemplesPreparation et la préparation est gardée
 * dans la session de l'opérateur (PreparationEnCours) ; la validation n'est pas encore enregistrée en base.
 */
@Service
public class PreparationLivraisonService {

    /** Nombre maximum de colis sur le camion-plateau (annexe, § 2.1). */
    public static final int COLIS_MAX = 8;
    /** Poids maximum d'un colis, en kg (annexe, § 2.2). */
    public static final int POIDS_MAX_COLIS = 50;
    /** Une commande est signalée quand sa pièce la plus ancienne attend depuis plus de 14 jours. */
    static final int JOURS_AVANT_SIGNALEMENT = 14;

    static final String URL_PREPARATION = "/atelier/commandes/preparation";
    static final String URL_COMMANDES = "/atelier/commandes";
    static final String NOUVEAU_COLIS = "nouveau";
    private static final String CHAMP_COLIS_PIECE = "colisPiece";

    private static final DateTimeFormatter FORMAT_JOUR = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM");

    private final Clock horloge;

    public PreparationLivraisonService(Clock horloge) {
        this.horloge = horloge;
    }

    /** Vue de la préparation en cours ; la première fois, elle reprend l'exemple de la maquette A11. */
    public PreparationLivraisonVue preparer(PreparationEnCours etat) {
        initialiserSiBesoin(etat);
        return assembler(etat);
    }

    /**
     * Traite l'envoi du formulaire de la page : les cases cochées deviennent les commandes retenues
     * (les colis des commandes décochées sont défaits), puis l'action du bouton est appliquée.
     *
     * @param action         actualiser | emballer-&lt;id pièce&gt; | retirer-&lt;id pièce&gt;
     *                       | retirer-colis-&lt;id colis&gt; | valider
     * @param commandesCochees identifiants des commandes cochées (null : aucune)
     * @param champs         tous les champs du formulaire (colisPiece&lt;id&gt; : colis choisi pour la pièce)
     */
    public ResultatPreparation traiter(PreparationEnCours etat, String action, Collection<Integer> commandesCochees,
                                       Map<String, String> champs) {
        initialiserSiBesoin(etat);
        retenir(etat, commandesCochees == null ? List.of() : commandesCochees);

        String a = action == null ? "" : action;
        if (a.startsWith("emballer-")) {
            entier(a.substring("emballer-".length()))
                    .ifPresent(piece -> emballer(etat, piece, champs.get(CHAMP_COLIS_PIECE + piece)));
        } else if (a.startsWith("retirer-colis-")) {
            entier(a.substring("retirer-colis-".length())).ifPresent(colis -> retirerColis(etat, colis));
        } else if (a.startsWith("retirer-")) {
            entier(a.substring("retirer-".length())).ifPresent(piece -> retirer(etat, piece));
        } else if ("valider".equals(a)) {
            return valider(etat);
        }
        return new ResultatPreparation(null, URL_PREPARATION);
    }

    /** Retient les commandes cochées (inconnues ignorées) et défait les colis des autres. */
    void retenir(PreparationEnCours etat, Collection<Integer> commandesCochees) {
        etat.retenues().clear();
        ExemplesPreparation.COMMANDES.stream()
                .map(CommandeExemple::id)
                .filter(commandesCochees::contains)
                .forEach(etat.retenues()::add);
        etat.colis().removeIf(c -> !etat.retenues().contains(c.getCommandeId()));
    }

    /**
     * Met la pièce dans le colis choisi s'il appartient à la même commande, sinon dans un nouveau colis.
     * Sans effet si la pièce est inconnue, déjà emballée ou si sa commande n'est pas retenue.
     */
    void emballer(PreparationEnCours etat, int pieceId, String choixColis) {
        Optional<CommandeExemple> commande = ExemplesPreparation.commandeDeLaPiece(pieceId);
        if (commande.isEmpty() || !etat.retenues().contains(commande.get().id())
                || etat.colisContenant(pieceId).isPresent()) {
            return;
        }
        int commandeId = commande.get().id();
        ColisEnCours colis = entier(choixColis)
                .flatMap(id -> etat.colis().stream().filter(c -> c.getId() == id).findFirst())
                .filter(c -> c.getCommandeId() == commandeId)
                .orElseGet(() -> etat.nouveauColis(commandeId));
        colis.getPieces().add(pieceId);
    }

    /** Sort la pièce de son colis ; un colis vidé disparaît. */
    void retirer(PreparationEnCours etat, int pieceId) {
        etat.colisContenant(pieceId).ifPresent(colis -> {
            colis.getPieces().remove(Integer.valueOf(pieceId));
            if (colis.getPieces().isEmpty()) {
                etat.colis().remove(colis);
            }
        });
    }

    /** Défait le colis : ses pièces reviennent dans les pièces à emballer, la commande reste retenue. */
    void retirerColis(PreparationEnCours etat, int colisId) {
        etat.colis().removeIf(c -> c.getId() == colisId);
    }

    /** Valide la préparation si toutes les règles sont respectées, puis repart d'une préparation neuve. */
    ResultatPreparation valider(PreparationEnCours etat) {
        PreparationLivraisonVue vue = assembler(etat);
        if (!vue.validable()) {
            return new ResultatPreparation(
                    MessageFlash.erreur("La préparation ne peut pas être validée : " + String.join(" ", vue.erreurs())),
                    URL_PREPARATION);
        }
        etat.reinitialiser();
        String commandes = vue.retenues() > 1 ? vue.retenues() + " commandes passent" : "1 commande passe";
        return new ResultatPreparation(MessageFlash.succes(vue.dateLivraison() + " : préparation validée, "
                + vue.nombreColis() + " colis (" + vue.poidsEmballe() + "). " + commandes
                + " « en cours de livraison »."), URL_COMMANDES);
    }

    /** Construit la vue et vérifie les règles de l'annexe. */
    PreparationLivraisonVue assembler(PreparationEnCours etat) {
        LocalDate aujourdHui = LocalDate.now(horloge);
        LocalDate jeudi = aujourdHui.with(TemporalAdjusters.nextOrSame(DayOfWeek.THURSDAY));

        List<CommandePrete> commandes = ExemplesPreparation.COMMANDES.stream()
                .sorted(Comparator.comparingInt(CommandeExemple::joursEnStock).reversed())
                .map(c -> commandePrete(c, etat.retenues().contains(c.id()), jeudi, aujourdHui))
                .toList();

        List<Colis> colis = new ArrayList<>();
        for (ColisEnCours c : etat.colis()) {
            colis.add(colis(c, colis.size() + 1));
        }

        List<PieceAEmballer> aEmballer = new ArrayList<>();
        for (CommandeExemple commande : ExemplesPreparation.COMMANDES) {
            if (!etat.retenues().contains(commande.id())) {
                continue;
            }
            for (PieceExemple piece : commande.pieces()) {
                if (etat.colisContenant(piece.id()).isEmpty()) {
                    aEmballer.add(pieceAEmballer(commande, piece, colis));
                }
            }
        }

        int retenues = etat.retenues().size();
        int poidsEmballe = colis.stream().mapToInt(Colis::poids).sum();
        List<String> erreurs = erreurs(retenues, colis, aEmballer.size());
        return new PreparationLivraisonVue(capitaliser(jeudi.format(FORMAT_JOUR)), COLIS_MAX, POIDS_MAX_COLIS,
                commandes, retenues, colis, colis.size(), poidsEmballe + " kg", aEmballer, erreurs, erreurs.isEmpty());
    }

    /** Règles non respectées, dans l'ordre où l'opérateur doit les traiter. */
    static List<String> erreurs(int retenues, List<Colis> colis, int piecesAEmballer) {
        List<String> erreurs = new ArrayList<>();
        if (retenues == 0) {
            erreurs.add("Retenez au moins une commande.");
        }
        if (colis.size() > COLIS_MAX) {
            int enTrop = colis.size() - COLIS_MAX;
            erreurs.add("Le camion emporte au plus " + COLIS_MAX + " colis : " + enTrop
                    + (enTrop > 1 ? " colis sont en trop." : " colis est en trop."));
        }
        for (Colis c : colis) {
            if (c.depasse()) {
                erreurs.add("Le colis " + c.numero() + " pèse " + c.poids() + " kg (maximum " + POIDS_MAX_COLIS + " kg).");
            }
        }
        if (piecesAEmballer > 0) {
            erreurs.add(piecesAEmballer > 1 ? piecesAEmballer + " pièces restent à emballer." : "1 pièce reste à emballer.");
        }
        return erreurs;
    }

    /** Préparation de la maquette A11 : trois commandes retenues, cinq colis, une pièce à emballer. */
    private static void initialiserSiBesoin(PreparationEnCours etat) {
        if (etat.estInitialisee()) {
            return;
        }
        etat.reinitialiser();
        etat.retenues().addAll(List.of(181, 186, 189));
        remplir(etat.nouveauColis(181), 2031, 2032);
        remplir(etat.nouveauColis(181), 2033);
        remplir(etat.nouveauColis(186), 2044, 2045);
        remplir(etat.nouveauColis(189), 2056);
        remplir(etat.nouveauColis(189), 2057, 2059);
        etat.marquerInitialisee();
    }

    private static void remplir(ColisEnCours colis, Integer... pieces) {
        colis.getPieces().addAll(List.of(pieces));
    }

    private static CommandePrete commandePrete(CommandeExemple c, boolean retenue, LocalDate jeudi, LocalDate aujourdHui) {
        LocalDate fabrication = jeudi.minusDays(c.joursEnStock());
        long jours = ChronoUnit.DAYS.between(fabrication, aujourdHui);
        String anciennete = jours > JOURS_AVANT_SIGNALEMENT ? (jours / 7) + " sem." : null;
        return new CommandePrete(c.id(), c.reference(), URL_COMMANDES + "/" + c.id(), c.client(), c.pieces().size(),
                c.poids() + " kg", fabrication.format(FORMAT_DATE), anciennete, retenue);
    }

    private static Colis colis(ColisEnCours c, int numero) {
        CommandeExemple commande = ExemplesPreparation.commande(c.getCommandeId()).orElseThrow();
        List<PieceColis> pieces = new ArrayList<>();
        int poids = 0;
        for (Integer id : c.getPieces()) {
            PieceExemple p = ExemplesPreparation.piece(id).orElseThrow();
            pieces.add(new PieceColis(p.id(), p.reference(), p.designation(), p.kg() + " kg"));
            poids += p.kg();
        }
        return new Colis(c.getId(), numero, commande.reference(), commande.client(), pieces, poids,
                poids > POIDS_MAX_COLIS);
    }

    private static PieceAEmballer pieceAEmballer(CommandeExemple commande, PieceExemple piece, List<Colis> colis) {
        List<Option> options = new ArrayList<>();
        String propose = NOUVEAU_COLIS;
        for (Colis c : colis) {
            if (c.commande().equals(commande.reference())) {
                options.add(new Option(String.valueOf(c.id()), "Colis " + c.numero()));
                if (NOUVEAU_COLIS.equals(propose) && c.poids() + piece.kg() <= POIDS_MAX_COLIS) {
                    propose = String.valueOf(c.id());
                }
            }
        }
        options.add(new Option(NOUVEAU_COLIS, "Nouveau colis"));
        return new PieceAEmballer(piece.id(), piece.reference(), piece.designation(), piece.kg() + " kg",
                commande.reference(), options, propose);
    }

    private static Optional<Integer> entier(String texte) {
        try {
            return Optional.of(Integer.parseInt(texte));
        } catch (NumberFormatException | NullPointerException e) {
            return Optional.empty();
        }
    }

    private static String capitaliser(String texte) {
        return texte.isEmpty() ? texte : Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
    }
}
