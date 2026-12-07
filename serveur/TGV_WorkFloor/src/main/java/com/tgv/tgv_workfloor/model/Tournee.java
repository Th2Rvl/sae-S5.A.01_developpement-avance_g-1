package com.tgv.tgv_workfloor.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.tgv.tgv_workfloor.model.converter.AlgorithmeTourneeConverter;
import com.tgv.tgv_workfloor.model.enums.AlgorithmeTournee;
import com.tgv.tgv_workfloor.model.converter.StatutTourneeConverter;
import com.tgv.tgv_workfloor.model.enums.StatutTournee;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Tournée de livraison (table TOURNEE, migration V1). */
@Entity
@Table(name = "TOURNEE")
public class Tournee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tournee")
    private Integer id;

    /** Utilisateur de rôle LIVREUR. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_livreur", nullable = false)
    private Utilisateur livreur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_camion", nullable = false)
    private Camion camion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_atelier_depart", nullable = false)
    private Atelier atelierDepart;

    @Column(name = "date_tournee", nullable = false)
    private LocalDate dateTournee;

    @Convert(converter = StatutTourneeConverter.class)
    @Column(name = "id_statut_tournee", nullable = false)
    private StatutTournee statut;

    /** Null tant que la boucle n'est pas calculée. */
    @Convert(converter = AlgorithmeTourneeConverter.class)
    @Column(name = "id_algorithme")
    private AlgorithmeTournee algorithme;

    @Column(name = "temps_calcul_ms")
    private Integer tempsCalculMs;

    @Column(name = "distance_km", precision = 8, scale = 2)
    private BigDecimal distanceKm;

    /** Constructeur exigé par JPA. */
    protected Tournee() {
    }

    public Integer getId() {
        return id;
    }

    public Utilisateur getLivreur() {
        return livreur;
    }

    public Camion getCamion() {
        return camion;
    }

    public Atelier getAtelierDepart() {
        return atelierDepart;
    }

    public LocalDate getDateTournee() {
        return dateTournee;
    }

    public StatutTournee getStatut() {
        return statut;
    }

    public AlgorithmeTournee getAlgorithme() {
        return algorithme;
    }

    public Integer getTempsCalculMs() {
        return tempsCalculMs;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }
}
