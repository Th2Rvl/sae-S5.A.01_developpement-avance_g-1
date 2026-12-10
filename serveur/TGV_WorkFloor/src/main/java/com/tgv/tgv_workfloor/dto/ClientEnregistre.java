package com.tgv.tgv_workfloor.dto;

/**
 * Résultat de l'enregistrement d'un client (ClientService#enregistrer).
 * @param nom      nom enregistré (nettoyé)
 * @param localise true si le client a une position (latitude, longitude) : il apparaît sur la carte des boucles
 */
public record ClientEnregistre(String nom, boolean localise) {
}
