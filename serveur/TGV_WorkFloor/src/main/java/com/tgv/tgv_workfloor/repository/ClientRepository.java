package com.tgv.tgv_workfloor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tgv.tgv_workfloor.model.Client;

/** Accès aux clients. */
public interface ClientRepository extends JpaRepository<Client, Integer> {

    /** Clients par ordre alphabétique (liste déroulante « Client » des commandes). */
    List<Client> findAllByOrderByNomAsc();
}
