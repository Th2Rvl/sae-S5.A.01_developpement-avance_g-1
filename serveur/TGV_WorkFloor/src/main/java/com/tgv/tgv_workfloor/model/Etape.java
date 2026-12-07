package com.tgv.tgv_workfloor.model;

import java.time.LocalDateTime;

import com.tgv.tgv_workfloor.model.enums.TypeEtape;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Arrêt d'une boucle : chez un client ou retour à un atelier (table ETAPE, migration V1). */
@Entity
@Table(name = "ETAPE")
public class Etape {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_etape")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tournee", nullable = false)
    private Tournee tournee;

    @Column(name = "ordre", nullable = false)
    private Integer ordre;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_etape", nullable = false)
    private TypeEtape type;

    /** Renseigné pour une étape CLIENT. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_client")
    private Client client;

    /** Renseigné pour une étape ATELIER. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_atelier")
    private Atelier atelier;

    /** Renseignée par l'application mobile au passage du livreur. */
    @Column(name = "heure_passage")
    private LocalDateTime heurePassage;

    /** Constructeur exigé par JPA. */
    protected Etape() {
    }

    public Integer getId() {
        return id;
    }

    public Tournee getTournee() {
        return tournee;
    }

    public Integer getOrdre() {
        return ordre;
    }

    public TypeEtape getType() {
        return type;
    }

    public Client getClient() {
        return client;
    }

    public Atelier getAtelier() {
        return atelier;
    }

    public LocalDateTime getHeurePassage() {
        return heurePassage;
    }
}
