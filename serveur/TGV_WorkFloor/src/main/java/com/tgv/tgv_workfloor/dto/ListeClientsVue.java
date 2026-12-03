package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Données de la liste des clients (feature/clients/liste.html).
 * page est numérotée à partir de 1 ; recherche vaut null sans recherche.
 */
public record ListeClientsVue(List<Ligne> clients, long total, int page, int pages, String recherche) {

    /** Ligne du tableau (ligneClient.html) ; ville = code postal + ville, ex. « 12510 Druelle ». */
    public record Ligne(Integer id, String nom, String adresse, String ville, String telephone, long commandes) {
    }
}
