package com.tgv.tgv_workfloor.dto;

import java.util.List;

/**
 * Valeurs envoyées par le formulaire « Informations » d'une commande (formulaireCommande.html), telles que
 * saisies : client (identifiant), livraisonPrevue (AAAA-MM-JJ).
 * Elles sont vérifiées par CommandeService ; en cas d'erreur, elles sont réaffichées telles quelles.
 */
public record SaisieCommande(String client, String livraisonPrevue, List<Integer> pieces) {

    public SaisieCommande {
        pieces = pieces == null ? List.of() : List.copyOf(pieces);
    }

    /** Saisie sans pièce (modification d'une commande). */
    public SaisieCommande(String client, String livraisonPrevue) {
        this(client, livraisonPrevue, List.of());
    }
}
