package com.tgv.tgv_workfloor.model.enums;

/** Rôle d'un utilisateur, aligné sur la table de référence ROLE (migration V5). */
public enum Role {
    // identifiant en base = position + 1 : ne jamais réordonner, ajouter à la fin
    OPERATEUR,
    LIVREUR
}
