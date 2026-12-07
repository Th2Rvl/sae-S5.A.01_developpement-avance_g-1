package com.tgv.tgv_workfloor.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Pièce que l'atelier sait fabriquer (table PIECE_CATALOGUE, migration V1). */
@Entity
@Table(name = "PIECE_CATALOGUE")
public class PieceCatalogue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_piece_catalogue")
    private Integer id;

    @Column(name = "reference", nullable = false, unique = true, length = 50)
    private String reference;

    @Column(name = "designation", nullable = false, length = 150)
    private String designation;

    /** Kg. */
    @Column(name = "poids", nullable = false, precision = 10, scale = 2)
    private BigDecimal poids;

    /** False : retirée du catalogue, conservée pour l'historique. */
    @Column(name = "actif", nullable = false)
    private boolean actif;

    /** Constructeur exigé par JPA. */
    protected PieceCatalogue() {
    }

    public Integer getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public String getDesignation() {
        return designation;
    }

    public BigDecimal getPoids() {
        return poids;
    }

    public boolean isActif() {
        return actif;
    }
}
