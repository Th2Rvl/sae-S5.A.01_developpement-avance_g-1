package com.tgv.tgv_workfloor.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Camion de livraison (table CAMION, migration V1). */
@Entity
@Table(name = "CAMION")
public class Camion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_camion")
    private Integer id;

    @Column(name = "immatriculation", nullable = false, unique = true, length = 20)
    private String immatriculation;

    /** Kg. */
    @Column(name = "capacite_max_poids", nullable = false, precision = 10, scale = 2)
    private BigDecimal capaciteMaxPoids;

    @Column(name = "capacite_max_nb_colis", nullable = false)
    private Integer capaciteMaxNbColis;

    /** Constructeur exigé par JPA. */
    protected Camion() {
    }

    public Integer getId() {
        return id;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    public BigDecimal getCapaciteMaxPoids() {
        return capaciteMaxPoids;
    }

    public Integer getCapaciteMaxNbColis() {
        return capaciteMaxNbColis;
    }
}
