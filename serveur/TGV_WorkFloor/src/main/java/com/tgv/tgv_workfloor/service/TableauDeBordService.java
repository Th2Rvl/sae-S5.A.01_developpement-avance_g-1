package com.tgv.tgv_workfloor.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.TableauDeBordVue;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.BonRecu;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.CommandeLivraison;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Indicateur;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Livraison;
import com.tgv.tgv_workfloor.model.Colis;
import com.tgv.tgv_workfloor.model.Commande;
import com.tgv.tgv_workfloor.model.Etape;
import com.tgv.tgv_workfloor.model.Tournee;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;
import com.tgv.tgv_workfloor.model.enums.StatutLivraison;
import com.tgv.tgv_workfloor.model.enums.StatutTournee;
import com.tgv.tgv_workfloor.model.enums.TypeEtape;
import com.tgv.tgv_workfloor.repository.AvancementCommande;
import com.tgv.tgv_workfloor.repository.ColisRepository;
import com.tgv.tgv_workfloor.repository.CommandeRepository;
import com.tgv.tgv_workfloor.repository.EtapeRepository;
import com.tgv.tgv_workfloor.repository.ExemplaireRepository;
import com.tgv.tgv_workfloor.repository.TourneeRepository;

/**
 * Prépare les données de la page Tableau de bord à partir de la base :
 * indicateurs de fabrication, commandes de la prochaine livraison (le jeudi), tournée en cours.
 */
@Service
@Transactional(readOnly = true)
public class TableauDeBordService {

    private static final Locale FR = Locale.FRENCH;
    private static final DateTimeFormatter JOUR_MOIS = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter JOUR_LIVRAISON = DateTimeFormatter.ofPattern("EEEE d MMMM", FR);
    private static final DateTimeFormatter DATE_BON = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** Jour des livraisons (cahier des charges : livraison chaque jeudi). */
    private static final DayOfWeek JOUR_DE_LIVRAISON = DayOfWeek.THURSDAY;

    /** États d'un exemplaire comptés comme « fabriqué » dans l'avancement d'une commande. */
    private static final EnumSet<EtatExemplaire> ETATS_FABRIQUES = EnumSet.of(EtatExemplaire.FABRIQUEE, EtatExemplaire.LIVREE);

    private static final String URL_PIECES = "/atelier/pieces";
    private static final String URL_BONS = "/atelier/bons";
    private static final String URL_BOUCLES = "/atelier/boucles";

    private final ExemplaireRepository exemplaireRepository;
    private final CommandeRepository commandeRepository;
    private final TourneeRepository tourneeRepository;
    private final EtapeRepository etapeRepository;
    private final ColisRepository colisRepository;
    private final Clock horloge;

    public TableauDeBordService(ExemplaireRepository exemplaireRepository, CommandeRepository commandeRepository,
                                TourneeRepository tourneeRepository, EtapeRepository etapeRepository,
                                ColisRepository colisRepository, Clock horloge) {
        this.exemplaireRepository = exemplaireRepository;
        this.commandeRepository = commandeRepository;
        this.tourneeRepository = tourneeRepository;
        this.etapeRepository = etapeRepository;
        this.colisRepository = colisRepository;
        this.horloge = horloge;
    }

    /** Tableau de bord du jour. */
    public TableauDeBordVue obtenir() {
        return obtenir(LocalDate.now(horloge));
    }

    /**
     * Tableau de bord tel qu'il apparaît à une date.
     * @param aujourdHui date du jour (la prochaine livraison est le jeudi suivant, ou ce jour si c'est un jeudi)
     */
    public TableauDeBordVue obtenir(LocalDate aujourdHui) {
        LocalDate prochaineLivraison = aujourdHui.with(TemporalAdjusters.nextOrSame(JOUR_DE_LIVRAISON));
        List<Indicateur> indicateurs = List.of(
                indicateurTourneeDuJour(aujourdHui),
                indicateurExemplaires("Pièces à faire", EtatExemplaire.A_FAIRE, prochaineLivraison),
                indicateurEnFabrication(),
                indicateurExemplaires("Fabriquées, à livrer", EtatExemplaire.FABRIQUEE, prochaineLivraison));
        TableauDeBordVue.Tournee tournee = tourneeRepository
                .findFirstByStatutOrderByDateTourneeDescIdDesc(StatutTournee.EN_COURS)
                .map(this::tourneeEnCours)
                .orElse(null);
        return new TableauDeBordVue(indicateurs, livraison(prochaineLivraison), tournee);
    }

    // ---------------------------------------------------------------- Indicateurs

    /** « Tournée du jour » : arrêts livrés sur arrêts prévus et distance, ou « — » sans tournée ce jour. */
    private Indicateur indicateurTourneeDuJour(LocalDate aujourdHui) {
        Optional<Tournee> duJour = tourneeRepository.findFirstByDateTourneeOrderByIdDesc(aujourdHui);
        if (duJour.isEmpty()) {
            return new Indicateur("Tournée du jour", "—", "aucune tournée aujourd’hui", URL_BOUCLES);
        }
        Tournee tournee = duJour.get();
        List<Etape> arrets = arretsClients(tournee);
        long livres = arrets.stream().filter(a -> a.getHeurePassage() != null).count();
        String detail = "arrêts livrés" + (tournee.getDistanceKm() == null ? "" : " · " + km(tournee.getDistanceKm()));
        return new Indicateur("Tournée du jour", livres + " / " + arrets.size(), detail, URL_BONS);
    }

    /** Nombre d'exemplaires dans un état, dont ceux de la prochaine livraison. */
    private Indicateur indicateurExemplaires(String libelle, EtatExemplaire etat, LocalDate prochaineLivraison) {
        long total = exemplaireRepository.countByEtat(etat);
        long pourLivraison = exemplaireRepository.countByEtatAndCommandeDatePrevue(etat, prochaineLivraison);
        return new Indicateur(libelle, String.valueOf(total),
                "dont " + pourLivraison + " pour le " + prochaineLivraison.format(JOUR_MOIS), URL_PIECES);
    }

    /** « En fabrication » : exemplaires en cours et nombre de commandes concernées. */
    private Indicateur indicateurEnFabrication() {
        long total = exemplaireRepository.countByEtat(EtatExemplaire.EN_FABRICATION);
        long commandes = exemplaireRepository.compterCommandesAvecEtat(EtatExemplaire.EN_FABRICATION);
        return new Indicateur("En fabrication", String.valueOf(total),
                "sur " + commandes + (commandes > 1 ? " commandes" : " commande"), URL_PIECES);
    }

    // ---------------------------------------------------------------- Prochaine livraison

    /** Carte « Livraison du jeudi … » : commandes prévues ce jour-là et avancement de leurs pièces. */
    private Livraison livraison(LocalDate date) {
        List<Commande> commandes = commandeRepository.findAvecClientByDatePrevue(date);
        Map<Integer, AvancementCommande> avancements = commandes.isEmpty()
                ? Map.of()
                : exemplaireRepository
                        .avancementDesCommandes(commandes.stream().map(Commande::getId).toList(), ETATS_FABRIQUES)
                        .stream()
                        .collect(Collectors.toMap(AvancementCommande::idCommande, Function.identity()));
        List<CommandeLivraison> lignes = commandes.stream()
                .map(c -> ligneCommande(c, avancements.get(c.getId())))
                .toList();
        return new Livraison("Livraison du " + date.format(JOUR_LIVRAISON), lignes);
    }

    private static CommandeLivraison ligneCommande(Commande commande, AvancementCommande avancement) {
        int fabriques = avancement == null ? 0 : avancement.fabriques().intValue();
        int total = avancement == null ? 0 : avancement.exemplaires().intValue();
        Badge etat = badge(commande.getEtat());
        return new CommandeLivraison(commande.getReference(), "/atelier/commandes/" + commande.getId(),
                commande.getClient().getNom(), fabriques, total, etat.libelle(), etat.ton());
    }

    // ---------------------------------------------------------------- Tournée en cours

    /** Carte « Tournée en cours » : progression des arrêts et trois derniers bons reçus. */
    private TableauDeBordVue.Tournee tourneeEnCours(Tournee tournee) {
        List<Etape> arrets = arretsClients(tournee);
        int livres = (int) arrets.stream().filter(a -> a.getHeurePassage() != null).count();
        List<BonRecu> bons = colisRepository
                .findTop3ByTourneeIdAndBonSynchroniseTrueOrderByDateBonDesc(tournee.getId())
                .stream()
                .map(TableauDeBordService::bonRecu)
                .toList();
        Badge statut = badge(tournee.getStatut());
        return new TableauDeBordVue.Tournee(statut.libelle(), statut.ton(), progression(arrets),
                livres, arrets.size(), bons, URL_BOUCLES + "/" + tournee.getId());
    }

    /** « Arrêt 3 sur 7 · Hydro Aveyron, Rodez » : prochain arrêt où le livreur n'est pas encore passé. */
    private static String progression(List<Etape> arrets) {
        if (arrets.isEmpty()) {
            return "Aucun arrêt prévu";
        }
        for (int i = 0; i < arrets.size(); i++) {
            Etape arret = arrets.get(i);
            if (arret.getHeurePassage() == null) {
                return "Arrêt " + (i + 1) + " sur " + arrets.size() + " · "
                        + arret.getClient().getNom() + ", " + arret.getClient().getAdresseVille();
            }
        }
        return "Tous les arrêts sont livrés";
    }

    /**
     * Bon de livraison reçu, ex. « BL-20261008-023 » : date du bon et numéro du colis
     * (un bon par colis ; plusieurs colis peuvent être livrés au même arrêt).
     */
    private static BonRecu bonRecu(Colis colis) {
        String reference = "BL-%s-%03d".formatted(colis.getDateBon().format(DATE_BON), colis.getId());
        Badge statut = badge(colis.getStatutLivraison());
        return new BonRecu(reference, URL_BONS, colis.getCommande().getClient().getNom(), statut.libelle(), statut.ton());
    }

    private List<Etape> arretsClients(Tournee tournee) {
        return etapeRepository.findByTourneeIdAndTypeOrderByOrdre(tournee.getId(), TypeEtape.CLIENT);
    }

    // ---------------------------------------------------------------- Libellés et tons des badges

    /** Libellé et ton d'un badge (component/utils/badge : 'neutre', 'info', 'attention', 'succes'). */
    private record Badge(String libelle, String ton) {
    }

    private static Badge badge(EtatCommande etat) {
        return switch (etat) {
            case EN_FABRICATION -> new Badge("En préparation", "neutre");
            case PRETE_A_LIVRER -> new Badge("Prête", "info");
            case EN_COURS_LIVRAISON -> new Badge("En livraison", "attention");
            case LIVREE -> new Badge("Livrée", "succes");
            case PARTIELLEMENT_LIVREE -> new Badge("Partiellement livrée", "attention");
        };
    }

    private static Badge badge(StatutTournee statut) {
        return switch (statut) {
            case EN_PREPARATION -> new Badge("En préparation", "neutre");
            case BOUCLE_VALIDEE -> new Badge("Boucle validée", "info");
            case EN_COURS -> new Badge("En cours", "attention");
            case TERMINEE -> new Badge("Terminée", "succes");
        };
    }

    private static Badge badge(StatutLivraison statut) {
        return switch (statut) {
            case LIVRE -> new Badge("Conforme", "succes");
            case REFUSE -> new Badge("Refusé", "attention");
            case CLIENT_ABSENT -> new Badge("Client absent", "attention");
            case A_LIVRER -> new Badge("À livrer", "neutre");
        };
    }

    /** Distance affichée à la française : « 72,1 km ». */
    private static String km(BigDecimal distance) {
        return new DecimalFormat("0.0", DecimalFormatSymbols.getInstance(FR)).format(distance) + " km";
    }
}
