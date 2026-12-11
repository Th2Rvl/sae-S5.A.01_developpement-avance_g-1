package com.tgv.tgv_workfloor.model;

import java.time.LocalDate;

import com.tgv.tgv_workfloor.model.converter.EtatExemplaireConverter;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;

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

/** Exemplaire d'une pièce du catalogue fabriqué pour une commande (table EXEMPLAIRE, migration V1). */
@Entity
@Table(name = "EXEMPLAIRE")
public class Exemplaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_exemplaire")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_commande", nullable = false)
    private Commande commande;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_piece_catalogue", nullable = false)
    private PieceCatalogue piece;

    /** Null tant que l'exemplaire n'est pas emballé. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_colis")
    private Colis colis;

    @Convert(converter = EtatExemplaireConverter.class)
    @Column(name = "id_etat_exemplaire", nullable = false)
    private EtatExemplaire etat;

    @Column(name = "date_fabrication")
    private LocalDate dateFabrication;

    /** Constructeur exigé par JPA. */
    protected Exemplaire() {
    }

    /** Pièce ajoutée à une commande : à fabriquer, pas encore dans un colis. */
    public Exemplaire(Commande commande, PieceCatalogue piece) {
        this.commande = commande;
        this.piece = piece;
        this.etat = EtatExemplaire.A_FAIRE;
    }

    public Integer getId() {
        return id;
    }

    public Commande getCommande() {
        return commande;
    }

    public PieceCatalogue getPiece() {
        return piece;
    }

    public Colis getColis() {
        return colis;
    }

    public EtatExemplaire getEtat() {
        return etat;
    }

    public LocalDate getDateFabrication() {
        return dateFabrication;
    }
}
