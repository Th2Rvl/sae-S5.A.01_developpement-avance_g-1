package com.tgv.tgv_workfloor.model.enums;

/** Résultat de la livraison d'un colis, aligné sur la table de référence STATUT_LIVRAISON (migration V5). */
public enum StatutLivraison {
    // identifiant en base = position + 1 : ne jamais réordonner, ajouter à la fin
    A_LIVRER,
    LIVRE,
    REFUSE,
    CLIENT_ABSENT
}
