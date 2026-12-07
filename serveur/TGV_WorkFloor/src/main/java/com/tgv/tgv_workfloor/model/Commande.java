package com.tgv.tgv_workfloor.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.tgv.tgv_workfloor.model.enums.EtatCommande;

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

/** Commande d'un client (table COMMANDE, migrations V1 et V5). */
@Entity
@Table(name = "COMMANDE")
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_commande")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_client", nullable = false)
    private Client client;

    @Column(name = "date_saisie", nullable = false)
    private LocalDateTime dateSaisie;

    /** Date de livraison prévue (un jeudi). */
    @Column(name = "date_prevue", nullable = false)
    private LocalDate datePrevue;

    /** Remarque facultative pour la livraison (migration V5), ex. « Accès chantier par l'arrière du bâtiment. » */
    @Column(name = "remarque", length = 500)
    private String remarque;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat", nullable = false)
    private EtatCommande etat;

    /** Constructeur exigé par JPA. */
    protected Commande() {
    }

    /** Nouvelle commande (US03) : elle part en fabrication. */
    public Commande(Client client, LocalDateTime dateSaisie, LocalDate datePrevue, String remarque) {
        this.client = client;
        this.dateSaisie = dateSaisie;
        this.datePrevue = datePrevue;
        this.remarque = remarque;
        this.etat = EtatCommande.EN_FABRICATION;
    }

    /** Modification (US04) : client, livraison prévue et remarque ; la date de saisie et l'état ne changent pas. */
    public void modifier(Client client, LocalDate datePrevue, String remarque) {
        this.client = client;
        this.datePrevue = datePrevue;
        this.remarque = remarque;
    }

    public Integer getId() {
        return id;
    }

    public Client getClient() {
        return client;
    }

    public LocalDateTime getDateSaisie() {
        return dateSaisie;
    }

    public LocalDate getDatePrevue() {
        return datePrevue;
    }

    public String getRemarque() {
        return remarque;
    }

    public EtatCommande getEtat() {
        return etat;
    }

    /** Référence affichée, ex. « CMD-0191 ». */
    public String getReference() {
        return "CMD-%04d".formatted(id);
    }
}
