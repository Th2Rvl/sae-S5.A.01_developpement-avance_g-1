package com.tgv.tgv_workfloor.model.enums;

/** État d'un exemplaire (pièce fabriquée pour une commande), aligné sur la table de référence ETAT_EXEMPLAIRE (migration V5). */
public enum EtatExemplaire {
    // identifiant en base = position + 1 : ne jamais réordonner, ajouter à la fin
    A_FAIRE,
    EN_FABRICATION,
    FABRIQUEE,
    LIVREE,
    NON_LIVREE
}
