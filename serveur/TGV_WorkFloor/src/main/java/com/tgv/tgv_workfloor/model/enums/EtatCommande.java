package com.tgv.tgv_workfloor.model.enums;

/** État d'une commande, aligné sur l'ENUM de la colonne COMMANDE.etat. */
public enum EtatCommande {
    EN_FABRICATION,
    PRETE_A_LIVRER,
    EN_COURS_LIVRAISON,
    LIVREE,
    PARTIELLEMENT_LIVREE
}
