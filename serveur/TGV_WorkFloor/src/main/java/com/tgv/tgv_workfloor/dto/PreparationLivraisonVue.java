package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Page A11 « Préparer la livraison » (feature/commandes/preparation.html).
 *
 * <p>L'opérateur choisit les commandes prêtes à livrer le jeudi et répartit leurs pièces en colis
 * (annexe du cahier des charges, § 2.2 « Préparation des commandes »). L'application vérifie
 * le nombre maximum de colis du camion et le poids maximum d'un colis.
 *
 * @param dateLivraison   jeudi de la livraison, ex. « Jeudi 8 octobre 2026 »
 * @param colisMax        nombre maximum de colis sur le camion
 * @param poidsMaxColis   poids maximum d'un colis, en kg
 * @param commandes       commandes prêtes à livrer, les plus anciennes en stock d'abord
 * @param retenues        nombre de commandes retenues pour jeudi
 * @param colis           colis déjà composés
 * @param nombreColis     nombre de colis composés
 * @param poidsEmballe    poids total des colis, ex. « 228 kg »
 * @param piecesAEmballer pièces des commandes retenues qui ne sont dans aucun colis
 * @param erreurs         règles non respectées (vide si la préparation peut être validée)
 * @param validable       true si aucune règle n'est enfreinte
 */
public record PreparationLivraisonVue(
        String dateLivraison,
        int colisMax,
        int poidsMaxColis,
        List<CommandePrete> commandes,
        int retenues,
        List<Colis> colis,
        int nombreColis,
        String poidsEmballe,
        List<PieceAEmballer> piecesAEmballer,
        List<String> erreurs,
        boolean validable) {

    /**
     * Commande prête à être livrée.
     * @param enStockDepuis date de fabrication de sa pièce la plus ancienne, ex. « 10/09 »
     * @param anciennete    durée en stock quand elle dépasse une semaine, ex. « 4 sem. » ; null sinon
     * @param retenue       true si l'opérateur l'a retenue pour jeudi
     */
    public record CommandePrete(int id, String reference, String url, String client, int pieces, String poids,
                                String enStockDepuis, String anciennete, boolean retenue) {
    }

    /**
     * Colis composé par l'opérateur : pièces d'une seule commande.
     * @param id      identifiant du colis (valeur des listes « Mettre dans le colis »)
     * @param numero  numéro affiché, dans l'ordre des colis (« Colis 3 »)
     * @param poids   poids du colis, en kg
     * @param depasse true si le poids dépasse le maximum autorisé
     */
    public record Colis(int id, int numero, String commande, String client, List<PieceColis> pieces, int poids,
                        boolean depasse) {
    }

    /** Pièce emballée dans un colis (id : pour le bouton « Retirer »). */
    public record PieceColis(int id, String reference, String designation, String poids) {
    }

    /**
     * Pièce à emballer.
     * @param options      colis de la même commande où la mettre, puis « Nouveau colis » (valeur « nouveau »)
     * @param colisPropose choix présélectionné : premier colis de la commande où la pièce tient sous le poids
     *                     maximum, sinon « nouveau »
     */
    public record PieceAEmballer(int id, String reference, String designation, String poids, String commande,
                                 List<Option> options, String colisPropose) {
    }
}
