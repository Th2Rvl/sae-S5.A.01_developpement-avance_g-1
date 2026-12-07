package com.tgv.tgv_workfloor.model;

import java.time.LocalDateTime;

import com.tgv.tgv_workfloor.model.converter.StatutLivraisonConverter;
import com.tgv.tgv_workfloor.model.enums.StatutLivraison;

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

/** Colis d'une commande ; il porte le bon de livraison (table COLIS, migration V1). */
@Entity
@Table(name = "COLIS")
public class Colis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_colis")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_commande", nullable = false)
    private Commande commande;

    /** Affecté lors de la préparation de la tournée. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tournee")
    private Tournee tournee;

    /** Affecté une fois la boucle validée. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_etape")
    private Etape etape;

    /** 1 = chargé en premier. */
    @Column(name = "ordre_chargement")
    private Integer ordreChargement;

    @Convert(converter = StatutLivraisonConverter.class)
    @Column(name = "id_statut_livraison", nullable = false)
    private StatutLivraison statutLivraison;

    /** Établissement du bon de livraison. */
    @Column(name = "date_bon")
    private LocalDateTime dateBon;

    /** Bon bien reçu par le serveur. */
    @Column(name = "bon_synchronise", nullable = false)
    private boolean bonSynchronise;

    /** Constructeur exigé par JPA. */
    protected Colis() {
    }

    public Integer getId() {
        return id;
    }

    public Commande getCommande() {
        return commande;
    }

    public Tournee getTournee() {
        return tournee;
    }

    public Etape getEtape() {
        return etape;
    }

    public Integer getOrdreChargement() {
        return ordreChargement;
    }

    public StatutLivraison getStatutLivraison() {
        return statutLivraison;
    }

    public LocalDateTime getDateBon() {
        return dateBon;
    }

    public boolean isBonSynchronise() {
        return bonSynchronise;
    }
}
