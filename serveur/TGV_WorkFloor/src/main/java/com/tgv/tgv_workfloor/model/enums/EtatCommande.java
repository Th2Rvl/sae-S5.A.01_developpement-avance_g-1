package com.tgv.tgv_workfloor.model.enums;

/** État d'une commande, aligné sur la table de référence ETAT_COMMANDE (migration V5). */
public enum EtatCommande {
    // identifiant en base = position + 1 : ne jamais réordonner, ajouter à la fin
    EN_FABRICATION,
    PRETE_A_LIVRER,
    EN_COURS_LIVRAISON,
    LIVREE,
    PARTIELLEMENT_LIVREE
}
