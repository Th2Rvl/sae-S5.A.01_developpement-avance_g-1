package com.tgv.tgv_workfloor.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import com.tgv.tgv_workfloor.dto.CommandeVue;
import com.tgv.tgv_workfloor.dto.CommandeVue.Formulaire;
import com.tgv.tgv_workfloor.dto.CommandeVue.LignePiece;
import com.tgv.tgv_workfloor.dto.CommandeVue.Pieces;
import com.tgv.tgv_workfloor.dto.CommandesVue;
import com.tgv.tgv_workfloor.dto.CommandesVue.Filtres;
import com.tgv.tgv_workfloor.dto.CommandesVue.LigneCommande;
import com.tgv.tgv_workfloor.dto.Option;
import com.tgv.tgv_workfloor.dto.CommandesVue.Pagination;

/**
 * Prépare les données des pages Commandes (liste filtrée et détail d'une commande).
 * TODO : remplacer les données de la maquette par des requêtes sur les repositories
 * (commandes, clients, pièces, catalogue) quand les entités JPA seront créées.
 */
@Service
public class CommandeService {

    private static final DateTimeFormatter FORMAT_AFFICHAGE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int COMMANDES_PAR_PAGE = 9;

    /** État d'une commande tel qu'affiché : libellé du badge et ton associé. */
    private enum Etat {
        EN_PREPARATION("En préparation", "neutre"),
        PRETE("Prête", "info"),
        EN_LIVRAISON("En livraison", "attention"),
        LIVREE("Livrée", "succes");

        private final String libelle;
        private final String ton;

        Etat(String libelle, String ton) {
            this.libelle = libelle;
            this.ton = ton;
        }
    }

    private record Client(int id, String nom, String adresse) {
    }

    private record Commande(int id, int idClient, LocalDate livraisonPrevue,
                            int piecesFabriquees, int piecesTotal, int poidsKg, Etat etat) {

        String reference() {
            return "CMD-%04d".formatted(id);
        }
    }

    private static final List<Client> CLIENTS = List.of(
            new Client(1, "Ateliers du Lévézou", "Zone artisanale, 12100 Millau"),
            new Client(2, "SARL Vabre Agri", "Route de Séverac, 12000 Rodez"),
            new Client(3, "Chaudronnerie Puech", "Rue de l'Industrie, 12850 Onet-le-Château"),
            new Client(4, "Bâti-Rouergue", "Avenue de Rodez, 12510 Olemps"),
            new Client(5, "Scierie Marty", "Lieu-dit La Forêt, 12200 Villefranche-de-Rouergue"),
            new Client(6, "Hydro Aveyron", "Quai de l'Aveyron, 12000 Rodez"),
            new Client(7, "Métallerie Causse", "Chemin du Causse, 12310 Laissac"),
            new Client(8, "Garage Fabre PL", "Rue des Garages, 12000 Rodez"));

    private static final LocalDate JEUDI_PROCHAIN = LocalDate.of(2026, 10, 8);
    private static final LocalDate JEUDI_PRECEDENT = LocalDate.of(2026, 10, 1);

    private static final List<Commande> COMMANDES = List.of(
            new Commande(194, 1, JEUDI_PROCHAIN, 2, 4, 610, Etat.EN_PREPARATION),
            new Commande(193, 2, JEUDI_PROCHAIN, 2, 2, 380, Etat.PRETE),
            new Commande(192, 3, JEUDI_PROCHAIN, 0, 2, 540, Etat.EN_PREPARATION),
            new Commande(191, 4, JEUDI_PROCHAIN, 1, 3, 210, Etat.EN_PREPARATION),
            new Commande(190, 1, JEUDI_PRECEDENT, 3, 3, 580, Etat.EN_LIVRAISON),
            new Commande(189, 5, JEUDI_PRECEDENT, 3, 3, 385, Etat.EN_LIVRAISON),
            new Commande(188, 6, JEUDI_PRECEDENT, 4, 4, 291, Etat.LIVREE),
            new Commande(187, 7, JEUDI_PRECEDENT, 4, 4, 132, Etat.LIVREE),
            new Commande(186, 8, JEUDI_PRECEDENT, 4, 4, 45, Etat.LIVREE),
            new Commande(185, 2, JEUDI_PRECEDENT, 1, 1, 480, Etat.EN_LIVRAISON),
            new Commande(184, 4, JEUDI_PRECEDENT, 2, 2, 140, Etat.EN_LIVRAISON));

    /**
     * Liste des commandes correspondant aux filtres (tous facultatifs).
     *
     * @param client    identifiant du client, ou null/vide pour tous
     * @param etat      nom de l'état (ex. PRETE), ou null/vide pour tous
     * @param dateDebut livraison prévue à partir de cette date (incluse), ou null
     * @param page      numéro de la page demandée (à partir de 1) ; ramené dans les bornes existantes
     */
    public CommandesVue lister(String client, String etat, LocalDate dateDebut, int page) {
        List<Commande> correspondantes = COMMANDES.stream()
                .filter(c -> !StringUtils.hasText(client) || String.valueOf(c.idClient()).equals(client))
                .filter(c -> !StringUtils.hasText(etat) || c.etat().name().equals(etat))
                .filter(c -> dateDebut == null || !c.livraisonPrevue().isBefore(dateDebut))
                .toList();

        PageDeListe<Commande> decoupage = PageDeListe.decouper(correspondantes, page, COMMANDES_PAR_PAGE);
        List<LigneCommande> lignes = decoupage.elements().stream().map(this::versLigne).toList();

        String dateTexte = dateDebut == null ? null : dateDebut.toString();
        Pagination pagination = new Pagination(decoupage.page(), decoupage.pages(), decoupage.total(),
                decoupage.aUnePagePrecedente() ? urlListe(client, etat, dateTexte, decoupage.page() - 1) : null,
                decoupage.aUnePageSuivante() ? urlListe(client, etat, dateTexte, decoupage.page() + 1) : null);

        return new CommandesVue(new Filtres(client, etat, dateTexte), optionsClients(), optionsEtats(),
                lignes, pagination);
    }

    /** URL d'une page de la liste, en conservant les filtres renseignés. */
    private String urlListe(String client, String etat, String dateDebut, int page) {
        UriComponentsBuilder url = UriComponentsBuilder.fromPath("/atelier/commandes");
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

    /** Détail d'une commande, ou vide si elle n'existe pas. */
    public Optional<CommandeVue> obtenir(int id) {
        return COMMANDES.stream()
                .filter(c -> c.id() == id)
                .findFirst()
                .map(this::versDetail);
    }

    /** Résumé d'une commande (référence, lien, client, livraison prévue…), ou vide si elle n'existe pas. */
    public Optional<LigneCommande> resume(int id) {
        return COMMANDES.stream()
                .filter(c -> c.id() == id)
                .findFirst()
                .map(this::versLigne);
    }

    /** Commande vide, pour la page de création (même vue que le détail, sans référence ni état). */
    public CommandeVue nouvelle() {
        Formulaire formulaire = new Formulaire(optionsClients(), null, null, null, null,
                "/atelier/commandes", null);
        return new CommandeVue(null, null, null, formulaire, new Pieces("0 kg", List.of()));
    }

    private LigneCommande versLigne(Commande c) {
        return new LigneCommande(c.reference(), "/atelier/commandes/" + c.id(), client(c).nom(),
                c.livraisonPrevue().format(FORMAT_AFFICHAGE), c.piecesFabriquees(), c.piecesTotal(),
                c.poidsKg() + " kg", c.etat().libelle, c.etat().ton);
    }

    private CommandeVue versDetail(Commande c) {
        String url = "/atelier/commandes/" + c.id();
        Formulaire formulaire = new Formulaire(optionsClients(), String.valueOf(c.idClient()),
                client(c).adresse(), c.livraisonPrevue().toString(),
                c.id() == 191 ? "Accès chantier par l'arrière du bâtiment." : null,
                url, url + "/suppression");

        // TODO : la liste des pièces (et le catalogue) est gérée par une autre partie du projet ;
        // à brancher ici quand elle sera disponible.
        List<LignePiece> lignes = List.of();
        Pieces pieces = new Pieces(c.poidsKg() + " kg", lignes);

        return new CommandeVue(c.reference(), c.etat().libelle, c.etat().ton, formulaire, pieces);
    }

    private Client client(Commande c) {
        return CLIENTS.stream().filter(cl -> cl.id() == c.idClient()).findFirst().orElseThrow();
    }

    private List<Option> optionsClients() {
        return CLIENTS.stream().map(cl -> new Option(String.valueOf(cl.id()), cl.nom())).toList();
    }

    private List<Option> optionsEtats() {
        return Arrays.stream(Etat.values()).map(e -> new Option(e.name(), e.libelle)).toList();
    }
}
