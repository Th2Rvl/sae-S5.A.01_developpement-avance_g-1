package com.tgv.tgv_workfloor.repository;

import com.tgv.tgv_workfloor.model.Utilisateur;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux utilisateurs (Spring Data génère l'implémentation). */
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer> {

    Optional<Utilisateur> findByLogin(String login);
}
