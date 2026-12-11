package com.tgv.tgv_workfloor.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import com.tgv.tgv_workfloor.dto.CommandeVue;
import com.tgv.tgv_workfloor.dto.CommandeVue.Formulaire;
import com.tgv.tgv_workfloor.dto.CommandeVue.LignePiece;
import com.tgv.tgv_workfloor.dto.CommandeVue.Pieces;
import com.tgv.tgv_workfloor.dto.CommandesVue;
import com.tgv.tgv_workfloor.dto.CommandesVue.Filtres;
import com.tgv.tgv_workfloor.dto.CommandesVue.LigneCommande;
import com.tgv.tgv_workfloor.dto.CommandesVue.Pagination;
import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.SaisieCommande;
import com.tgv.tgv_workfloor.exception.CommandeIntrouvableException;
import com.tgv.tgv_workfloor.exception.CommandeRefuseeException;
import com.tgv.tgv_workfloor.model.Client;
import com.tgv.tgv_workfloor.model.Commande;
import com.tgv.tgv_workfloor.model.Exemplaire;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;
import com.tgv.tgv_workfloor.repository.ClientRepository;
import com.tgv.tgv_workfloor.repository.ColisRepository;
import com.tgv.tgv_workfloor.repository.CommandeRepository;
import com.tgv.tgv_workfloor.repository.ExemplaireRepository;
import com.tgv.tgv_workfloor.repository.PieceCatalogueRepository;
import com.tgv.tgv_workfloor.model.PieceCatalogue;
import com.tgv.tgv_workfloor.dto.CommandeVue.Ajout;

/**
 * Pages Commandes de l'interface Atelier, sur la base MySQL : liste filtrée (A5), détail (A6),
 * création (US03), modification et suppression (US04).
 * <p>
 * Règles : la livraison prévue est un jeudi, pas encore passé (sauf si elle n'est pas modifiée) ; une commande
 * se modifie et se supprime tant qu'elle n'est pas partie en livraison (en préparation ou prête).
 * Les pièces d'une commande (exemplaires) sont affichées ici ; leur saisie relève du catalogue et du suivi des pièces.
 */
@Service
@Transactional(readOnly = true)
public class CommandeService {

    static final int COMMANDES_PAR_PAGE = 9;

    private static final String URL_LISTE = "/atelier/commandes";
    private static final String URL_PIECES = "/atelier/pieces";
    private static final Locale FR = Locale.FRANCE;
    private static final DateTimeFormatter FORMAT_AFFICHAGE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<EtatExemplaire> ETATS_FABRIQUES = List.of(EtatExemplaire.FABRIQUEE, EtatExemplaire.LIVREE);

    private final CommandeRepository commandeRepository;
    private final ClientRepository clientRepository;
    private final ExemplaireRepository exemplaireRepository;
    private final ColisRepository colisRepository;
    private final PieceCatalogueRepository catalogueRepository;
    private final Clock horloge;

    public CommandeService(CommandeRepository commandeRepository, ClientRepository clientRepository,
                           ExemplaireRepository exemplaireRepository, ColisRepository colisRepository, PieceCatalogueRepository catalogueRepository,
                           Clock horloge) {
        this.commandeRepository = commandeRepository;
        this.clientRepository = clientRepository;
        this.exemplaireRepository = exemplaireRepository;
        this.colisRepository = colisRepository;
        this.catalogueRepository = catalogueRepository;
        this.horloge = horloge;
    }

    // ---------------------------------------------------------------- Lecture (A5, A6)

    /**
     * Liste des commandes correspondant aux filtres (tous facultatifs), de la livraison la plus lointaine à la plus
     * proche.
     *
     * @param client    identifiant du client, ou null/vide pour tous
     * @param etat      nom de l'état (ex. PRETE_A_LIVRER), ou null/vide/inconnu pour tous
     * @param dateDebut livraison prévue à partir de cette date (incluse), ou null
     * @param page      numéro de la page demandée (à partir de 1) ; ramené dans les bornes existantes
     */
    public CommandesVue lister(String client, String etat, LocalDate dateDebut, int page) {
        List<Commande> correspondantes = commandeRepository.rechercher(entier(client), etatCommande(etat), dateDebut);

        PageDeListe<Commande> decoupage = PageDeListe.decouper(correspondantes, page, COMMANDES_PAR_PAGE);
        Map<Integer, List<Exemplaire>> exemplaires = exemplairesDe(decoupage.elements());
        List<LigneCommande> lignes = decoupage.elements().stream()
                .map(c -> versLigne(c, exemplaires.getOrDefault(c.getId(), List.of())))
                .toList();

        String dateTexte = dateDebut == null ? null : dateDebut.toString();
        Pagination pagination = new Pagination(decoupage.page(), decoupage.pages(), decoupage.total(),
                decoupage.aUnePagePrecedente() ? urlListe(client, etat, dateTexte, decoupage.page() - 1) : null,
                decoupage.aUnePageSuivante() ? urlListe(client, etat, dateTexte, decoupage.page() + 1) : null);

        return new CommandesVue(new Filtres(client, etat, dateTexte), optionsClients(), optionsEtats(),
                lignes, pagination);
    }

    /** Détail d'une commande et de ses pièces, ou vide si elle n'existe pas. */
    public Optional<CommandeVue> obtenir(int id) {
        return commandeRepository.findAvecClientById(id).map(c -> versDetail(c, null));
    }

    /** Résumé d'une commande (référence, lien, client, livraison prévue…), ou vide si elle n'existe pas. */
    public Optional<LigneCommande> resume(int id) {
        return commandeRepository.findAvecClientById(id)
                .map(c -> versLigne(c, exemplairesDe(List.of(c)).getOrDefault(c.getId(), List.of())));
    }

    /** Commande vide pour la page de création ; la livraison est proposée au jeudi suivant. */
    public CommandeVue nouvelle() {
        Formulaire formulaire = new Formulaire(optionsClients(), null, null, prochainJeudi().toString(),
                URL_LISTE, null);
        return new CommandeVue(null, null, null, formulaire, piecesChoisies(List.of()));
    }

    /**
     * Page réaffichée après une saisie refusée : les valeurs saisies sont conservées.
     *
     * @param id identifiant de la commande modifiée, ou null pour une création
     */
    public CommandeVue saisieRefusee(Integer id, SaisieCommande saisie) {
        if (id == null) {
            Formulaire formulaire = new Formulaire(optionsClients(), saisie.client(), adresseDuClient(saisie.client()),
                    saisie.livraisonPrevue(), URL_LISTE, null);
            return new CommandeVue(null, null, null, formulaire, piecesChoisies(saisie.pieces()));
        }
        return versDetail(trouver(id), saisie);
    }

    // ---------------------------------------------------------------- Écriture (US03, US04)

    /** US03 : enregistre une nouvelle commande (en préparation) ; CommandeRefuseeException si la saisie est invalide. */
    @Transactional
    public LigneCommande creer(SaisieCommande saisie) {
        SaisieValide valide = verifier(saisie, null);
        List<PieceCatalogue> choisies = saisie.pieces().stream().map(this::pieceActive).toList();
        Commande commande = commandeRepository.save(new Commande(valide.client(), LocalDateTime.now(horloge),
                valide.datePrevue()));
        List<Exemplaire> exemplaires = choisies.stream()
                .map(piece -> exemplaireRepository.save(new Exemplaire(commande, piece)))
                .toList();
        return versLigne(commande, exemplaires);
    }

    /** Ajoute une pièce du catalogue à une commande encore modifiable (A6). */
    @Transactional
    public String ajouterPiece(int id, Integer idPiece) {
        Commande commande = trouverModifiable(id, "complétée");
        PieceCatalogue piece = pieceActive(idPiece);
        exemplaireRepository.save(new Exemplaire(commande, piece));
        commande.remettreEnFabrication();
        return piece.getDesignation();
    }

    private PieceCatalogue pieceActive(Integer idPiece) {
        return Optional.ofNullable(idPiece)
                .flatMap(catalogueRepository::findById)
                .filter(PieceCatalogue::isActif)
                .orElseThrow(() -> new CommandeRefuseeException("Choisissez une pièce du catalogue."));
    }

    /** Pièces choisies sur le formulaire de création, pas encore enregistrées. */
    private Pieces piecesChoisies(List<Integer> ids) {
        List<PieceCatalogue> choisies = ids.stream()
                .map(catalogueRepository::findById)
                .flatMap(Optional::stream)
                .toList();
        List<LignePiece> lignes = choisies.stream()
                .map(p -> new LignePiece(p.getReference(), p.getDesignation(), poids(p.getPoids()),
                        EtatExemplaire.A_FAIRE.getLibelle(), EtatExemplaire.A_FAIRE.getTon(), null, null, p.getId()))
                .toList();
        BigDecimal total = choisies.stream().map(PieceCatalogue::getPoids).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Pieces(poids(total), lignes, new Ajout(optionsCatalogue(), null));
    }

    private List<Option> optionsCatalogue() {
        return catalogueRepository.findByActifTrueOrderByReferenceAsc().stream()
                .map(p -> new Option(String.valueOf(p.getId()),
                        p.getReference() + " — " + p.getDesignation() + " (" + poids(p.getPoids()) + ")"))
                .toList();
    }

    /** US04 : modifie le client et la livraison prévue d'une commande pas encore partie en livraison. */
    @Transactional
    public LigneCommande modifier(int id, SaisieCommande saisie) {
        Commande commande = trouverModifiable(id, "modifiée");
        SaisieValide valide = verifier(saisie, commande.getDatePrevue());
        commande.modifier(valide.client(), valide.datePrevue());
        return versLigne(commande, exemplairesDe(List.of(commande)).getOrDefault(id, List.of()));
    }

    /** US04 : commande à afficher sur la page de confirmation, si elle peut encore être supprimée. */
    public LigneCommande confirmerSuppression(int id) {
        Commande commande = trouverModifiable(id, "supprimée");
        return versLigne(commande, exemplairesDe(List.of(commande)).getOrDefault(id, List.of()));
    }

    /**
     * US04 : supprime une commande pas encore partie en livraison, avec ses pièces (exemplaires) et ses colis.
     * @return la référence de la commande supprimée, ex. « CMD-0191 »
     */
    @Transactional
    public String supprimer(int id) {
        Commande commande = trouverModifiable(id, "supprimée");
        String reference = commande.getReference();
        exemplaireRepository.supprimerDeLaCommande(id);
        colisRepository.supprimerDeLaCommande(id);
        commandeRepository.delete(commande);
        return reference;
    }

    // ---------------------------------------------------------------- Vérifications

    /** Saisie vérifiée, prête à être enregistrée. */
    private record SaisieValide(Client client, LocalDate datePrevue) {
    }

    /**
     * Vérifie la saisie et rassemble toutes les erreurs dans une CommandeRefuseeException.
     * @param dateActuelle livraison actuelle d'une commande modifiée (une date passée inchangée est acceptée),
     *                     null pour une création
     */
    private SaisieValide verifier(SaisieCommande saisie, LocalDate dateActuelle) {
        List<String> erreurs = new ArrayList<>();

        Integer idClient = entier(saisie.client());
        Client client = idClient == null ? null : clientRepository.findById(idClient).orElse(null);
        if (client == null) {
            erreurs.add("Choisissez un client.");
        }

        LocalDate datePrevue = null;
        if (!StringUtils.hasText(saisie.livraisonPrevue())) {
            erreurs.add("La date de livraison prévue est obligatoire.");
        } else {
            try {
                datePrevue = LocalDate.parse(saisie.livraisonPrevue().trim());
            } catch (DateTimeParseException e) {
                erreurs.add("La date de livraison prévue est invalide.");
            }
        }
        if (datePrevue != null && datePrevue.getDayOfWeek() != DayOfWeek.THURSDAY) {
            erreurs.add("Les livraisons ont lieu le jeudi : choisissez un jeudi.");
        }
        if (datePrevue != null && !datePrevue.equals(dateActuelle) && datePrevue.isBefore(LocalDate.now(horloge))) {
            erreurs.add("La date de livraison prévue est déjà passée.");
        }

        if (!erreurs.isEmpty()) {
            throw new CommandeRefuseeException(erreurs);
        }
        return new SaisieValide(client, datePrevue);
    }

    private Commande trouver(int id) {
        return commandeRepository.findAvecClientById(id).orElseThrow(() -> new CommandeIntrouvableException(id));
    }

    /** Commande qui n'est pas encore partie en livraison, sinon CommandeRefuseeException. */
    private Commande trouverModifiable(int id, String action) {
        Commande commande = trouver(id);
        if (!commande.getEtat().estModifiable()) {
            throw new CommandeRefuseeException("La commande " + commande.getReference() + " est « "
                    + commande.getEtat().getLibelle().toLowerCase(FR) + " » : elle ne peut plus être " + action + ".");
        }
        return commande;
    }

    // ---------------------------------------------------------------- Conversion vers les vues

    private LigneCommande versLigne(Commande c, List<Exemplaire> exemplaires) {
        int fabriques = (int) exemplaires.stream().filter(e -> ETATS_FABRIQUES.contains(e.getEtat())).count();
        return new LigneCommande(c.getReference(), URL_LISTE + "/" + c.getId(), c.getClient().getNom(),
                c.getDatePrevue().format(FORMAT_AFFICHAGE), fabriques, exemplaires.size(), poids(poidsTotal(exemplaires)),
                c.getEtat().getLibelle(), c.getEtat().getTon());
    }

    /** Détail de la commande ; saisie (facultative) remplace les valeurs enregistrées dans le formulaire. */
    private CommandeVue versDetail(Commande c, SaisieCommande saisie) {
        String url = URL_LISTE + "/" + c.getId();
        String client = saisie != null ? saisie.client() : String.valueOf(c.getClient().getId());
        Formulaire formulaire = new Formulaire(optionsClients(), client,
                saisie != null ? adresseDuClient(client) : adresse(c.getClient()),
                saisie != null ? saisie.livraisonPrevue() : c.getDatePrevue().toString(),
                url, c.getEtat().estModifiable() ? url + "/suppression" : null);

        List<Exemplaire> exemplaires = exemplairesDe(List.of(c)).getOrDefault(c.getId(), List.of());
        List<LignePiece> lignes = exemplaires.stream()
                .map(e -> new LignePiece("P-%04d".formatted(e.getId()), e.getPiece().getDesignation(),
                        poids(e.getPiece().getPoids()), e.getEtat().getLibelle(), e.getEtat().getTon(),
                        e.getColis() == null ? null : "C-%04d".formatted(e.getColis().getId()), URL_PIECES))
                .toList();

        return new CommandeVue(c.getReference(), c.getEtat().getLibelle(), c.getEtat().getTon(), formulaire,
                new Pieces(poids(poidsTotal(exemplaires)), lignes,
                        c.getEtat().estModifiable() ? new Ajout(optionsCatalogue(), url + "/pieces") : null));
    }

    /** Exemplaires des commandes, rangés par commande (une seule requête pour la page). */
    private Map<Integer, List<Exemplaire>> exemplairesDe(List<Commande> commandes) {
        if (commandes.isEmpty()) {
            return Map.of();
        }
        List<Integer> ids = commandes.stream().map(Commande::getId).toList();
        return exemplaireRepository.findAvecPieceByCommandeIdIn(ids).stream()
                .collect(Collectors.groupingBy(e -> e.getCommande().getId()));
    }

    private static BigDecimal poidsTotal(List<Exemplaire> exemplaires) {
        return exemplaires.stream().map(e -> e.getPiece().getPoids()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Poids affiché à la française : « 210 kg », « 4,5 kg ». */
    private static String poids(BigDecimal kg) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(FR)).format(kg) + " kg";
    }

    private static String adresse(Client client) {
        return client.getAdresseNumeroVoie() + ", " + client.getAdresseCodePostal() + " " + client.getAdresseVille();
    }

    /** Adresse du client choisi dans la liste, ou null s'il n'existe pas. */
    private String adresseDuClient(String idClient) {
        Integer id = entier(idClient);
        return id == null ? null : clientRepository.findById(id).map(CommandeService::adresse).orElse(null);
    }

    private LocalDate prochainJeudi() {
        return LocalDate.now(horloge).with(TemporalAdjusters.next(DayOfWeek.THURSDAY));
    }

    private List<Option> optionsClients() {
        return clientRepository.findAllByOrderByNomAsc().stream()
                .map(cl -> new Option(String.valueOf(cl.getId()), cl.getNom()))
                .toList();
    }

    private static List<Option> optionsEtats() {
        return Arrays.stream(EtatCommande.values()).map(e -> new Option(e.name(), e.getLibelle())).toList();
    }

    /** URL d'une page de la liste, en conservant les filtres renseignés. */
    private static String urlListe(String client, String etat, String dateDebut, int page) {
        UriComponentsBuilder url = UriComponentsBuilder.fromPath(URL_LISTE);
        if (StringUtils.hasText(client)) {
            url.queryParam("client", client);
        }
        if (StringUtils.hasText(etat)) {
            url.queryParam("etat", etat);
        }
        if (dateDebut != null) {
            url.queryParam("dateDebut", dateDebut);
        }
        return url.queryParam("page", page).build().toUriString();
    }

    /** Entier saisi, ou null s'il est absent ou invalide. */
    private static Integer entier(String valeur) {
        if (!StringUtils.hasText(valeur)) {
            return null;
        }
        try {
            return Integer.valueOf(valeur.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** État de commande filtré, ou null (pas de filtre) si la valeur est absente ou inconnue. */
    private static EtatCommande etatCommande(String valeur) {
        return Arrays.stream(EtatCommande.values()).filter(e -> e.name().equals(valeur)).findFirst().orElse(null);
    }
}
