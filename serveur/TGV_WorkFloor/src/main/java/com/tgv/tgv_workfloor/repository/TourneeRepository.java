package com.tgv.tgv_workfloor.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tgv.tgv_workfloor.model.Tournee;
import com.tgv.tgv_workfloor.model.enums.StatutTournee;

/** Accès aux tournées de livraison. */
public interface TourneeRepository extends JpaRepository<Tournee, Integer> {

    /** Tournée la plus récente dans un statut, ex. EN_COURS. */
    Optional<Tournee> findFirstByStatutOrderByDateTourneeDescIdDesc(StatutTournee statut);

    /** Tournée prévue à une date (la dernière créée s'il y en a plusieurs). */
    Optional<Tournee> findFirstByDateTourneeOrderByIdDesc(LocalDate dateTournee);
}
