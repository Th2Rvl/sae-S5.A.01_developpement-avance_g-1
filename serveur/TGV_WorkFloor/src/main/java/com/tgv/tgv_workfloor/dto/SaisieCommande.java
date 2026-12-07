package com.tgv.tgv_workfloor.dto;

/**
 * Valeurs envoyées par le formulaire « Informations » d'une commande (formulaireCommande.html), telles que
 * saisies : client (identifiant), livraisonPrevue (AAAA-MM-JJ) et remarque (facultative).
 * Elles sont vérifiées par CommandeService ; en cas d'erreur, elles sont réaffichées telles quelles.
 */
public record SaisieCommande(String client, String livraisonPrevue, String remarque) {
}
