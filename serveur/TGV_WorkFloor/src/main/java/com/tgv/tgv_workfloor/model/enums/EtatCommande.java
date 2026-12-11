package com.tgv.tgv_workfloor.model.enums;

/**
 * État d'une commande, aligné sur la table de référence ETAT_COMMANDE (migration V5).
 * L'ordre des constantes est figé : identifiant en base = position + 1 (voir IdentifiantEnumConverter),
 * ne jamais réordonner, ajouter à la fin.
 * <p>
 * Chaque état porte son affichage, commun à toutes les vues (liste A5, détail A6, tableau de bord A1) :
 * libellé du badge et ton du composant badge ('neutre', 'info', 'attention' ou 'succes').
 */
public enum EtatCommande {
    EN_FABRICATION("En préparation", "neutre"),
    PRETE_A_LIVRER("Prête", "info"),
    EN_COURS_LIVRAISON("En livraison", "attention"),
    LIVREE("Livrée", "succes"),
    PARTIELLEMENT_LIVREE("Partiellement livrée", "attention");

    private final String libelle;
    private final String ton;

    EtatCommande(String libelle, String ton) {
        this.libelle = libelle;
        this.ton = ton;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getTon() {
        return ton;
    }

    /** Une commande se modifie et se supprime tant qu'elle n'est pas partie en livraison. */
    public boolean estModifiable() {
        return this == EN_FABRICATION || this == PRETE_A_LIVRER;
    }
}
