package com.tgv.tgv_workfloor.dto;

/**
 * Choix d'une liste déroulante (composant select : 'valeur' et 'libelle').
 * Commun à toutes les vues : clients et états des commandes, états des pièces…
 */
public record Option(String valeur, String libelle) {
}
