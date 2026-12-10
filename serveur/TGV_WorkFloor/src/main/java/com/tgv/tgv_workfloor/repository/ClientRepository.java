package com.tgv.tgv_workfloor.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tgv.tgv_workfloor.model.Client;

/** Accès aux clients. */
public interface ClientRepository extends JpaRepository<Client, Integer> {

    /** Clients par ordre alphabétique (liste déroulante « Client » des commandes). */
    List<Client> findAllByOrderByNomAsc();

    /**
     * Clients dont le nom ou la ville contient le motif (insensible à la casse), page par page.
     * @param motif motif LIKE en minuscules, ex. « %rodez% », avec « ! » pour échapper %, _ et ! ;
     *              null : tous les clients
     */
    @Query("""
            select c from Client c
            where :motif is null
               or lower(c.nom) like :motif escape '!'
               or lower(c.adresseVille) like :motif escape '!'""")
    Page<Client> rechercher(@Param("motif") String motif, Pageable pageable);
}
