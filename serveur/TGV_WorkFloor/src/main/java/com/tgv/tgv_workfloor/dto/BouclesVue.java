package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Données de la page Boucles de livraison (feature/bouclesDeLivraison/liste.html, maquette A9) :
 * la liste des boucles (colonne de gauche) et le détail de la boucle choisie (carte de droite).
 */
public record BouclesVue(List<Resume> boucles, Detail boucle) {

    /**
     * Boucle dans la liste de gauche (elementBoucle.html).
     * date : « Jeudi 1 octobre 2026 » ; distance : « 72,1 km » ; methode : « Approchée — algorithme maison ».
     */
    public record Resume(Integer id, String date, Statut statut, String distance, int nbArrets, String methode,
                         boolean selectionnee) {
    }

    /**
     * Boucle choisie (detailBoucle.html).
     * titre : « Boucle du jeudi 1 octobre 2026 » ; poids : « 2 053 kg » ;
     * precision / outil : « Approchée » / « algorithme maison » (calcul de l'ordre des arrêts) ;
     * retour : dernier trajet, de l'arrêt au départ.
     */
    public record Detail(Integer id, String titre, Statut statut, String distance, int nbArrets, int nbColis,
                         String poids, String precision, String outil, Point atelier, List<Arret> arrets,
                         Arret retour) {
    }

    /** Arrêt de la boucle, ou retour à l'atelier (numero = 0, colis = 0). Trajet et cumul : « 5,4 km ». */
    public record Arret(int numero, String libelle, String ville, String trajet, String cumul, int colis,
                        double lat, double lon) {
    }

    /** Point de départ et d'arrivée de la boucle (l'atelier). */
    public record Point(String libelle, double lat, double lon) {
    }

    /** Statut d'une boucle : libellé et ton du badge (component/utils/badge). */
    public record Statut(String libelle, String ton) {
    }
}
