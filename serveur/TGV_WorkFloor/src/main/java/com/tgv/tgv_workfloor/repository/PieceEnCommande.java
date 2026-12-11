package com.tgv.tgv_workfloor.repository;

/**
 * Commande non livrée qui contient une pièce du catalogue (projection de EXEMPLAIRE).
 * Plusieurs commandes peuvent contenir la même pièce ; elles sont triées par identifiant croissant.
 */
public record PieceEnCommande(Integer idPiece, Integer idCommande) {
}
