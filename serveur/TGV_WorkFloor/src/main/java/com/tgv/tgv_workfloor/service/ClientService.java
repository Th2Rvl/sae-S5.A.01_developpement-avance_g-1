package com.tgv.tgv_workfloor.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.tgv.tgv_workfloor.dto.ClientFormulaire;
import com.tgv.tgv_workfloor.dto.ListeClientsVue;
import com.tgv.tgv_workfloor.exception.ClientIntrouvableException;

/**
 * Données des pages Clients.
 * TODO : remplacer ces données par l'entité Client et son repository
 * (colonnes de la migration V3__client_adresse_detaillee_et_contact).
 */
@Service
public class ClientService {

    /** Clients par page : la liste tient à l'écran sans défilement (maquette A2, écran de 900px de haut). */
    static final int TAILLE_PAGE = 8;

    /**
     * Clients de la maquette A2, triés par nom, avec les champs de la table CLIENT (migration V3) :
     * adresse précise (numéro et voie, ou lieu-dit), code postal, ville, téléphone, e-mail facultatif.
     */
    private static final List<ClientExemple> CLIENTS = List.of(
            new ClientExemple(1, "Ateliers du Lévézou", "2 route de Millau", "12450", "Flavin", "05 65 61 20 14", "contact@ateliers-levezou.fr", 2),
            new ClientExemple(2, "Bâti-Rouergue", "45 avenue de Rodez", "12510", "Olemps", "05 65 42 33 07", "accueil@bati-rouergue.fr", 2),
            new ClientExemple(3, "Chaudronnerie Puech", "8 ZA du Causse", "12340", "Bozouls", "05 65 48 71 92", null, 1),
            new ClientExemple(4, "Garage Fabre PL", "17 route d'Espalion", "12740", "Sébazac-Concourès", "05 65 74 12 58", "atelier@garage-fabre.fr", 1),
            new ClientExemple(5, "Hydro Aveyron", "14 rue de Cantaranne", "12000", "Rodez", "05 65 68 90 31", "contact@hydro-aveyron.fr", 1),
            new ClientExemple(6, "Menuiserie Andrieu", "4 avenue du Ségala", "12160", "Baraqueville", "05 65 69 05 66", null, 0),
            new ClientExemple(7, "Métallerie Causse", "12 rue des Forges", "12850", "Onet-le-Château", "05 65 77 44 20", "metallerie.causse@orange.fr", 1),
            new ClientExemple(9, "SARL Vabre Agri", "6 ZA de Bel Air", "12450", "Luc-la-Primaube", "05 65 71 38 49", null, 2),
            new ClientExemple(8, "Scierie Marty", "Lieu-dit La Roque", "12510", "Druelle", "05 65 42 18 90", "contact@scierie-marty.fr", 1));

    /**
     * Liste paginée des clients, filtrée par nom ou ville si recherche est renseignée.
     * @param page numéro de page à partir de 1 (ramené dans les bornes)
     */
    public ListeClientsVue lister(String recherche, int page) {
        String filtre = recherche == null ? "" : recherche.trim();
        String filtreMinuscule = filtre.toLowerCase(Locale.FRENCH);
        List<ClientExemple> resultat = CLIENTS.stream()
                .filter(c -> filtre.isEmpty()
                        || c.nom().toLowerCase(Locale.FRENCH).contains(filtreMinuscule)
                        || c.ville().toLowerCase(Locale.FRENCH).contains(filtreMinuscule))
                .toList();

        int pages = Math.max(1, (resultat.size() + TAILLE_PAGE - 1) / TAILLE_PAGE);
        int pageCourante = Math.min(Math.max(page, 1), pages);
        List<ListeClientsVue.Ligne> lignes = resultat.stream()
                .skip((long) (pageCourante - 1) * TAILLE_PAGE)
                .limit(TAILLE_PAGE)
                .map(c -> new ListeClientsVue.Ligne(c.id(), c.nom(), c.adresseNumeroVoie(),
                        c.codePostal() + " " + c.ville(), c.telephone(), c.commandes()))
                .toList();

        return new ListeClientsVue(lignes, resultat.size(), pageCourante, pages, filtre.isEmpty() ? null : filtre);
    }

    /** Ligne du client (id, nom…), ou ClientIntrouvableException (404). */
    public ListeClientsVue.Ligne trouver(Integer id) {
        ClientExemple c = exemple(id);
        return new ListeClientsVue.Ligne(c.id(), c.nom(), c.adresseNumeroVoie(), c.codePostal() + " " + c.ville(),
                c.telephone(), c.commandes());
    }

    /** Formulaire pré-rempli avec les informations du client. */
    public ClientFormulaire formulaire(Integer id) {
        ClientExemple c = exemple(id);
        ClientFormulaire formulaire = new ClientFormulaire();
        formulaire.setId(c.id());
        formulaire.setNom(c.nom());
        formulaire.setAdresseNumeroVoie(c.adresseNumeroVoie());
        formulaire.setCodePostal(c.codePostal());
        formulaire.setVille(c.ville());
        formulaire.setTelephone(c.telephone());
        formulaire.setEmail(c.email());
        return formulaire;
    }

    /** Message affiché quand un client a encore des commandes (sa suppression sera refusée par la base). */
    public String messageNonSupprimable(ListeClientsVue.Ligne client) {
        return "Impossible de supprimer « " + client.nom() + " » : "
                + (client.commandes() == 1 ? "1 commande lui est rattachée."
                                           : client.commandes() + " commandes lui sont rattachées.");
    }

    private ClientExemple exemple(Integer id) {
        return CLIENTS.stream().filter(c -> c.id().equals(id)).findFirst()
                .orElseThrow(() -> new ClientIntrouvableException(id));
    }

    /** Client de démonstration (données de la maquette). */
    private record ClientExemple(Integer id, String nom, String adresseNumeroVoie, String codePostal, String ville,
                                 String telephone, String email, long commandes) {
    }
}
