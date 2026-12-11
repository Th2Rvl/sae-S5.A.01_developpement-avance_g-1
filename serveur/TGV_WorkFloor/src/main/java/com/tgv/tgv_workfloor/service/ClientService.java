package com.tgv.tgv_workfloor.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.ClientEnregistre;
import com.tgv.tgv_workfloor.dto.ClientFormulaire;
import com.tgv.tgv_workfloor.dto.ListeClientsVue;
import com.tgv.tgv_workfloor.exception.ClientIntrouvableException;
import com.tgv.tgv_workfloor.exception.ClientNonSupprimableException;
import com.tgv.tgv_workfloor.model.Client;
import com.tgv.tgv_workfloor.repository.ClientRepository;
import com.tgv.tgv_workfloor.repository.CommandeRepository;
import com.tgv.tgv_workfloor.repository.NombreDeCommandes;

/**
 * Pages Clients : liste (recherche, pagination), création, modification et suppression des clients (table CLIENT).
 */
@Service
@Transactional(readOnly = true)
public class ClientService {

    /** Clients par page : la liste tient à l'écran sans défilement (maquette A2, écran de 900px de haut). */
    static final int TAILLE_PAGE = 8;

    /** Ordre de la liste : par nom (insensible à la casse et aux accents avec la collation MySQL), puis par id. */
    private static final Sort TRI = Sort.by("nom", "id");

    private final ClientRepository clientRepository;
    private final CommandeRepository commandeRepository;
    private final GeocodageService geocodage;

    public ClientService(ClientRepository clientRepository, CommandeRepository commandeRepository,
                         GeocodageService geocodage) {
        this.clientRepository = clientRepository;
        this.commandeRepository = commandeRepository;
        this.geocodage = geocodage;
    }

    /**
     * Liste paginée des clients, filtrée par nom ou ville si recherche est renseignée.
     * @param page numéro de page à partir de 1 (ramené dans les bornes)
     */
    public ListeClientsVue lister(String recherche, int page) {
        String filtre = recherche == null ? "" : recherche.trim();
        String motif = filtre.isEmpty() ? null : motifLike(filtre);

        Page<Client> resultat = clientRepository.rechercher(motif, PageRequest.of(Math.max(page, 1) - 1, TAILLE_PAGE, TRI));
        if (resultat.getTotalPages() > 0 && resultat.getNumber() >= resultat.getTotalPages()) {
            // page demandée au-delà de la dernière : on affiche la dernière
            resultat = clientRepository.rechercher(motif, PageRequest.of(resultat.getTotalPages() - 1, TAILLE_PAGE, TRI));
        }

        Map<Integer, Long> commandes = nombreDeCommandes(resultat.getContent());
        List<ListeClientsVue.Ligne> lignes = resultat.getContent().stream()
                .map(c -> ligne(c, commandes.getOrDefault(c.getId(), 0L)))
                .toList();
        int pageAffichee = resultat.getTotalPages() == 0 ? 1 : resultat.getNumber() + 1;   // aucun client : page 1 sur 1
        return new ListeClientsVue(lignes, resultat.getTotalElements(), pageAffichee,
                Math.max(1, resultat.getTotalPages()), filtre.isEmpty() ? null : filtre);
    }

    /** Ligne du client (id, nom, nombre de commandes…), ou ClientIntrouvableException (404). */
    public ListeClientsVue.Ligne trouver(Integer id) {
        Client client = client(id);
        return ligne(client, commandeRepository.countByClientId(id));
    }

    /** Formulaire pré-rempli avec les informations du client. */
    public ClientFormulaire formulaire(Integer id) {
        Client c = client(id);
        ClientFormulaire formulaire = new ClientFormulaire();
        formulaire.setId(c.getId());
        formulaire.setNom(c.getNom());
        formulaire.setAdresseNumeroVoie(c.getAdresseNumeroVoie());
        formulaire.setCodePostal(c.getAdresseCodePostal());
        formulaire.setVille(c.getAdresseVille());
        formulaire.setTelephone(c.getTelephone());
        formulaire.setEmail(c.getEmail());
        return formulaire;
    }

    /**
     * Crée le client (id null) ou met à jour le client existant, à partir d'un formulaire déjà validé.
     * Les textes sont nettoyés (espaces en trop), le téléphone est mis au format « 05 65 42 18 90 »,
     * un e-mail vide devient null.
     * Un client sans position (nouveau, ou dont l'adresse vient de changer) est localisé à partir de son adresse
     * (OpenStreetMap, GeocodageService) ; s'il ne peut pas l'être, il est enregistré quand même, sans position.
     * @return le nom enregistré et si le client est localisé
     */
    @Transactional
    public ClientEnregistre enregistrer(ClientFormulaire formulaire) {
        String nom = nettoyer(formulaire.getNom());
        String telephone = formaterTelephone(formulaire.getTelephone());
        String email = formulaire.getEmail() == null || formulaire.getEmail().isBlank() ? null : formulaire.getEmail().trim();
        String voie = nettoyer(formulaire.getAdresseNumeroVoie());
        String codePostal = formulaire.getCodePostal().trim();
        String ville = nettoyer(formulaire.getVille());

        Client client;
        if (formulaire.getId() == null) {
            client = clientRepository.save(new Client(nom, telephone, email, voie, codePostal, ville));
        } else {
            client = client(formulaire.getId());
            client.modifier(nom, telephone, email, voie, codePostal, ville);
        }
        if (client.getLatitude() == null || client.getLongitude() == null) {
            geocodage.localiser(voie, codePostal, ville)
                    .ifPresent(position -> client.localiser(position.latitude(), position.longitude()));
        }
        return new ClientEnregistre(nom, client.getLatitude() != null);
    }

    /**
     * Supprime le client.
     * @return le nom du client supprimé
     * @throws ClientIntrouvableException si le client n'existe pas
     * @throws ClientNonSupprimableException si des commandes lui sont rattachées (ou s'il figure encore dans une boucle)
     */
    @Transactional
    public String supprimer(Integer id) {
        ListeClientsVue.Ligne ligne = trouver(id);
        if (ligne.commandes() > 0) {
            throw new ClientNonSupprimableException(messageNonSupprimable(ligne));
        }
        try {
            clientRepository.deleteById(id);
            clientRepository.flush();             // contrôle des clés étrangères maintenant, pas au commit
        } catch (DataIntegrityViolationException e) {
            throw new ClientNonSupprimableException(
                    "Impossible de supprimer « " + ligne.nom() + " » : il figure encore dans une boucle de livraison.");
        }
        return ligne.nom();
    }

    /** Message affiché quand un client a encore des commandes (sa suppression serait refusée par la base). */
    public String messageNonSupprimable(ListeClientsVue.Ligne client) {
        return "Impossible de supprimer « " + client.nom() + " » : "
                + (client.commandes() == 1 ? "1 commande lui est rattachée."
                                           : client.commandes() + " commandes lui sont rattachées.");
    }

    private Client client(Integer id) {
        return clientRepository.findById(id).orElseThrow(() -> new ClientIntrouvableException(id));
    }

    private Map<Integer, Long> nombreDeCommandes(List<Client> clients) {
        if (clients.isEmpty()) {
            return Map.of();
        }
        return commandeRepository.compterParClient(clients.stream().map(Client::getId).toList()).stream()
                .collect(Collectors.toMap(NombreDeCommandes::idClient, NombreDeCommandes::nombre));
    }

    private static ListeClientsVue.Ligne ligne(Client c, long commandes) {
        return new ListeClientsVue.Ligne(c.getId(), c.getNom(), c.getAdresseNumeroVoie(),
                c.getAdresseCodePostal() + " " + c.getAdresseVille(), c.getTelephone(), commandes);
    }

    /** Motif LIKE en minuscules : « ro » → « %ro% » ; %, _ et ! (caractère d'échappement) sont recherchés tels quels. */
    static String motifLike(String recherche) {
        String echappe = recherche.toLowerCase(Locale.FRENCH)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + echappe + "%";
    }

    /** Espaces en trop retirés : « Scierie   Marty » → « Scierie Marty ». */
    private static String nettoyer(String texte) {
        return texte.trim().replaceAll("\\s+", " ");
    }

    /** « 0565421890 » ou « 05 65 42 18 90 » → « 05 65 42 18 90 » (le formulaire n'accepte que 10 chiffres). */
    static String formaterTelephone(String telephone) {
        String chiffres = telephone.replaceAll("\\D", "");
        if (chiffres.length() != 10) {
            return telephone.trim();
        }
        return chiffres.replaceAll("(\\d{2})(?=\\d)", "$1 ");
    }
}
