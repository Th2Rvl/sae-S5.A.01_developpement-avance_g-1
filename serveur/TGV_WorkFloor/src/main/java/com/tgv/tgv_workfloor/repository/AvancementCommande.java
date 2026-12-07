package com.tgv.tgv_workfloor.repository;

/**
 * Avancement de la fabrication d'une commande (résultat de ExemplaireRepository#avancementDesCommandes) :
 * nombre d'exemplaires commandés et nombre d'exemplaires déjà fabriqués (fabriqués ou livrés).
 */
public record AvancementCommande(Integer idCommande, Long exemplaires, Long fabriques) {
}
