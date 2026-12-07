package com.tgv.tgv_workfloor.service;

import java.util.List;

/**
 * Découpage d'une liste en pages, commun aux listes de l'interface Atelier (clients, catalogue, commandes,
 * suivi des pièces). La page demandée est ramenée dans les bornes ; une liste vide a une page.
 *
 * @param elements éléments de la page courante
 * @param page     numéro de la page courante, à partir de 1
 * @param pages    nombre de pages (au moins 1)
 * @param total    nombre d'éléments de la liste entière
 */
public record PageDeListe<T>(List<T> elements, int page, int pages, int total) {

    public static <T> PageDeListe<T> decouper(List<T> liste, int pageDemandee, int taillePage) {
        int pages = Math.max(1, (liste.size() + taillePage - 1) / taillePage);
        int page = Math.min(Math.max(pageDemandee, 1), pages);
        int debut = (page - 1) * taillePage;
        return new PageDeListe<>(liste.subList(debut, Math.min(debut + taillePage, liste.size())), page, pages,
                liste.size());
    }

    public boolean aUnePagePrecedente() {
        return page > 1;
    }

    public boolean aUnePageSuivante() {
        return page < pages;
    }
}
