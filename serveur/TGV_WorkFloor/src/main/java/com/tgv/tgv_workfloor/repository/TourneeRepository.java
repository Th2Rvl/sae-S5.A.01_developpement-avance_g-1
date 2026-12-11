package com.tgv.tgv_workfloor.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tgv.tgv_workfloor.model.Tournee;
import com.tgv.tgv_workfloor.model.enums.StatutTournee;

/** Accès aux tournées de livraison. */
public interface TourneeRepository extends JpaRepository<Tournee, Integer> {

    /** Tournée la plus récente dans un statut, ex. EN_COURS. */
    Optional<Tournee> findFirstByStatutOrderByDateTourneeDescIdDesc(StatutTournee statut);

    /** Tournée prévue à une date (la dernière créée s'il y en a plusieurs). */
    Optional<Tournee> findFirstByDateTourneeOrderByIdDesc(LocalDate dateTournee);

    /** Toutes les tournées, de la plus récente à la plus ancienne. */
    List<Tournee> findAllByOrderByDateTourneeDescIdDesc();

    /** Tournée avec son atelier de départ (point de départ et de retour de la boucle). */
    @EntityGraph(attributePaths = "atelierDepart")
    Optional<Tournee> findAvecAtelierById(Integer id);
}
