package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Données de la liste du catalogue des pièces (feature/catalogue/liste.html, maquette A10).
 * page est numérotée à partir de 1 ; recherche vaut null sans recherche ;
 * filtre : « toutes », « modifiables » ou « commande » (sur une commande non livrée).
 * total : pièces affichées après recherche et filtre ; onglets : « Toutes », « Modifiables »,
 * « Sur commande en cours » avec leur nombre de pièces (après recherche), construits par CatalogueService.
 */
public record ListeCatalogueVue(List<Ligne> pieces, long total, int page, int pages, String recherche, String filtre,
                                List<Onglet> onglets) {

    /**
     * Ligne du tableau (lignePiece.html).
     * poids : texte affiché, ex. « 4,5 kg » ; commande : référence de la commande non livrée (ex. « CMD-0191 »)
     * ou null ; verrouillee = la pièce figure sur une commande non livrée : ni modifiable ni supprimable.
     */
    public record Ligne(Integer id, String reference, String designation, String matiere, String poids,
                        String commande, Integer commandeId) {

        public boolean verrouillee() {
            return commande != null;
        }
    }
}
