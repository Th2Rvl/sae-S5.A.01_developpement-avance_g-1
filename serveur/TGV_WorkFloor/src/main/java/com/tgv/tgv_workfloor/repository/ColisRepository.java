package com.tgv.tgv_workfloor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tgv.tgv_workfloor.model.Colis;

/** Accès aux colis et à leurs bons de livraison. */
public interface ColisRepository extends JpaRepository<Colis, Integer> {

    /** Trois derniers bons de livraison reçus par le serveur pour une tournée, du plus récent au plus ancien. */
    @EntityGraph(attributePaths = "commande.client")
    List<Colis> findTop3ByTourneeIdAndBonSynchroniseTrueOrderByDateBonDesc(Integer idTournee);
}
