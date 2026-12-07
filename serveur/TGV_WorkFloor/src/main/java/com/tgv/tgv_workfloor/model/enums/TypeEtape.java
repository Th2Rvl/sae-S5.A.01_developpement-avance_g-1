package com.tgv.tgv_workfloor.model.enums;

/** Type d'arrêt d'une boucle (chez un client ou retour à un atelier), aligné sur la table de référence TYPE_ETAPE (migration V5). */
public enum TypeEtape {
    // identifiant en base = position + 1 : ne jamais réordonner, ajouter à la fin
    CLIENT,
    ATELIER
}
