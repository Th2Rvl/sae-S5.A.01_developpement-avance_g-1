package com.tgv.tgv_workfloor.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.tgv.tgv_workfloor.model.converter.EtatCommandeConverter;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;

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

/** Commande d'un client (table COMMANDE, migration V1). */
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

    @Convert(converter = EtatCommandeConverter.class)
    @Column(name = "id_etat_commande", nullable = false)
    private EtatCommande etat;

    /** Constructeur exigé par JPA. */
    protected Commande() {
    }

    /** Nouvelle commande (US03) : elle part en fabrication. */
    public Commande(Client client, LocalDateTime dateSaisie, LocalDate datePrevue) {
        this.client = client;
        this.dateSaisie = dateSaisie;
        this.datePrevue = datePrevue;
        this.etat = EtatCommande.EN_FABRICATION;
    }

    /** Modification (US04) : client et livraison prévue ; la date de saisie et l'état ne changent pas. */
    public void modifier(Client client, LocalDate datePrevue) {
        this.client = client;
        this.datePrevue = datePrevue;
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

    /** Une pièce à fabriquer vient d'être ajoutée : la commande n'est plus prête. */
    public void remettreEnFabrication() {
        this.etat = EtatCommande.EN_FABRICATION;
    }

    public EtatCommande getEtat() {
        return etat;
    }

    /** Référence affichée, ex. « CMD-0191 ». */
    public String getReference() {
        return reference(id);
    }

    /** Référence affichée d'une commande à partir de son identifiant, ex. « CMD-0191 ». */
    public static String reference(Integer id) {
        return "CMD-%04d".formatted(id);
    }
}
