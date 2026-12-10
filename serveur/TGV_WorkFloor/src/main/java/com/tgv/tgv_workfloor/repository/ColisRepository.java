package com.tgv.tgv_workfloor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tgv.tgv_workfloor.model.Colis;

/** Accès aux colis et à leurs bons de livraison. */
public interface ColisRepository extends JpaRepository<Colis, Integer> {

    /** Trois derniers bons de livraison reçus par le serveur pour une tournée, du plus récent au plus ancien. */
    @EntityGraph(attributePaths = "commande.client")
    List<Colis> findTop3ByTourneeIdAndBonSynchroniseTrueOrderByDateBonDesc(Integer idTournee);

    /** Supprime les colis d'une commande (suppression d'une commande, US04). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)   // les entités déjà chargées sont oubliées
    @Query("delete from Colis x where x.commande.id = :idCommande")
    int supprimerDeLaCommande(@Param("idCommande") Integer idCommande);

    /** Nombre de colis d'une tournée (chargés dans le camion). */
    long countByTourneeId(Integer idTournee);

    /** Nombre de colis à livrer à chaque étape d'une tournée. */
    @Query("""
            select new com.tgv.tgv_workfloor.repository.NombreParIdentifiant(c.etape.id, count(c))
            from Colis c
            where c.tournee.id = :idTournee and c.etape is not null
            group by c.etape.id""")
    List<NombreParIdentifiant> compterParEtape(@Param("idTournee") Integer idTournee);
}
