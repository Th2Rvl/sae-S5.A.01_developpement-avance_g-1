package com.tgv.tgv_workfloor.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tgv.tgv_workfloor.model.Etape;
import com.tgv.tgv_workfloor.model.enums.TypeEtape;

/** Accès aux étapes (arrêts) des boucles de livraison. */
public interface EtapeRepository extends JpaRepository<Etape, Integer> {

    /** Étapes d'un type (ex. CLIENT : les arrêts chez les clients) d'une tournée, dans l'ordre, avec le client. */
    @EntityGraph(attributePaths = "client")
    List<Etape> findByTourneeIdAndTypeOrderByOrdre(Integer idTournee, TypeEtape type);

    /** Toutes les étapes d'une tournée dans l'ordre (arrêts clients et passages à l'atelier), avec client et atelier. */
    @EntityGraph(attributePaths = {"client", "atelier"})
    List<Etape> findByTourneeIdOrderByOrdre(Integer idTournee);

    /** Nombre d'étapes d'un type (ex. CLIENT : les arrêts) de chacune des tournées. */
    @Query("""
            select new com.tgv.tgv_workfloor.repository.NombreParIdentifiant(e.tournee.id, count(e))
            from Etape e
            where e.tournee.id in :idsTournees and e.type = :type
            group by e.tournee.id""")
    List<NombreParIdentifiant> compterParTournee(@Param("idsTournees") Collection<Integer> idsTournees,
                                                 @Param("type") TypeEtape type);
}
