package com.tgv.tgv_workfloor.model.enums;

/** Calcul de l'ordre des arrêts d'une tournée, aligné sur la table de référence ALGORITHME (migration V5). */
public enum AlgorithmeTournee {
    // identifiant en base = position + 1 : ne jamais réordonner, ajouter à la fin
    MANUEL,
    EXACT_MAISON,
    EXACT_BIBLIOTHEQUE,
    APPROCHE
}
