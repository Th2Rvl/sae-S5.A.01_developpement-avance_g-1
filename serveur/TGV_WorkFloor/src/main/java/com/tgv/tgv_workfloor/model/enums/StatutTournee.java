package com.tgv.tgv_workfloor.model.enums;

/** Statut d'une tournée, aligné sur la table de référence STATUT_TOURNEE (migration V5). */
public enum StatutTournee {
    // identifiant en base = position + 1 : ne jamais réordonner, ajouter à la fin
    EN_PREPARATION,
    BOUCLE_VALIDEE,
    EN_COURS,
    TERMINEE
}
