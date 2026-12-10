package com.tgv.tgv_workfloor.model.enums;

/**
 * État d'un exemplaire (pièce fabriquée pour une commande), aligné sur la table de référence ETAT_EXEMPLAIRE
 * (migration V5). L'ordre des valeurs est celui du cycle de fabrication : une pièce ne revient jamais en arrière.
 * Il est aussi figé pour la base (identifiant = position + 1, voir IdentifiantEnumConverter) : ne jamais
 * réordonner, ajouter à la fin.
 * <p>
 * Chaque état porte son affichage, commun à toutes les vues (suivi des pièces A7, pièces d'une commande A6) :
 * libellé du badge et de la liste « Changer l'état », libellé au pluriel des onglets, et ton du composant
 * badge ('neutre', 'info', 'attention' ou 'succes') selon la maquette Figma.
 */
public enum EtatExemplaire {
    A_FAIRE("À faire", "À faire", "neutre"),
    EN_FABRICATION("En fabrication", "En fabrication", "attention"),
    FABRIQUEE("Fabriquée", "Fabriquées", "info"),
    LIVREE("Livrée", "Livrées", "succes"),
    NON_LIVREE("Non livrée", "Non livrées", "attention");

    private final String libelle;
    private final String libelleOnglet;
    private final String ton;

    EtatExemplaire(String libelle, String libelleOnglet, String ton) {
        this.libelle = libelle;
        this.libelleOnglet = libelleOnglet;
        this.ton = ton;
    }

    /** Libellé du badge et de la liste « Changer l'état », ex. « Fabriquée ». */
    public String getLibelle() {
        return libelle;
    }

    /** Libellé de l'onglet de filtre, au pluriel quand il le faut, ex. « Fabriquées ». */
    public String getLibelleOnglet() {
        return libelleOnglet;
    }

    /** Ton du composant badge associé à l'état. */
    public String getTon() {
        return ton;
    }
}
