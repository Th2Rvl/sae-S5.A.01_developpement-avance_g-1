package com.tgv.tgv_workfloor.dto;

/**
 * Issue d'une action sur la préparation de la livraison (PreparationLivraisonService#traiter).
 * @param message     message à afficher après la redirection, ou null
 * @param redirection page vers laquelle rediriger (ex. « /atelier/commandes/preparation »)
 */
public record ResultatPreparation(MessageFlash message, String redirection) {
}
