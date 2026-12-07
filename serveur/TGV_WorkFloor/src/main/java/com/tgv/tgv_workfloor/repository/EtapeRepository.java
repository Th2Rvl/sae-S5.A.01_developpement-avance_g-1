package com.tgv.tgv_workfloor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tgv.tgv_workfloor.model.Etape;
import com.tgv.tgv_workfloor.model.enums.TypeEtape;

/** Accès aux étapes (arrêts) des boucles de livraison. */
public interface EtapeRepository extends JpaRepository<Etape, Integer> {

    /** Étapes d'un type (ex. CLIENT : les arrêts chez les clients) d'une tournée, dans l'ordre, avec le client. */
    @EntityGraph(attributePaths = "client")
    List<Etape> findByTourneeIdAndTypeOrderByOrdre(Integer idTournee, TypeEtape type);
}
