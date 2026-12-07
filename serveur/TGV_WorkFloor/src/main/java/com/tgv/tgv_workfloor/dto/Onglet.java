package com.tgv.tgv_workfloor.dto;

/**
 * Onglet de filtre d'une liste (composant ongletsFiltre) : libellé, nombre d'éléments (null = pas de nombre
 * affiché), url de la liste filtrée et onglet actif.
 * Commun aux listes à onglets (catalogue des pièces A10, suivi des pièces A7) : le service construit les onglets,
 * le template se contente de les passer au composant.
 */
public record Onglet(String libelle, Long nombre, String url, boolean actif) {
}
