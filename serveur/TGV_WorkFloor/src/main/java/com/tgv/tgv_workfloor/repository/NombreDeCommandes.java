package com.tgv.tgv_workfloor.repository;

/** Nombre de commandes d'un client (résultat de CommandeRepository#compterParClient). */
public record NombreDeCommandes(Integer idClient, Long nombre) {
}
