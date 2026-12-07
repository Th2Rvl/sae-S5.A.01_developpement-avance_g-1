package com.tgv.tgv_workfloor.repository;

/**
 * Nombre d'éléments rattachés à un identifiant, résultat des requêtes « group by » des repositories
 * (ex. nombre d'arrêts clients par tournée, nombre de colis par étape).
 */
public record NombreParIdentifiant(Integer id, Long nombre) {
}
