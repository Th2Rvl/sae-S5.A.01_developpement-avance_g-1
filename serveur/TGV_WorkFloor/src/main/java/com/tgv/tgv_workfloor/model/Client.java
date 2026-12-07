package com.tgv.tgv_workfloor.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Client livré (table CLIENT, migrations V1 et V3). */
@Entity
@Table(name = "CLIENT")
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_client")
    private Integer id;

    @Column(name = "nom_client", nullable = false, length = 150)
    private String nom;

    @Column(name = "telephone", nullable = false, length = 20)
    private String telephone;

    /** Facultatif. */
    @Column(name = "email", length = 255)
    private String email;

    /** Numéro et voie, ou lieu-dit. */
    @Column(name = "adresse_numero_voie", nullable = false, length = 255)
    private String adresseNumeroVoie;

    @Column(name = "adresse_code_postal", nullable = false, length = 5)
    private String adresseCodePostal;

    @Column(name = "adresse_ville", nullable = false, length = 100)
    private String adresseVille;

    /** Calculée à partir de l'adresse (null tant qu'elle ne l'est pas). */
    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    /** Constructeur exigé par JPA. */
    protected Client() {
    }

    /** Nouveau client ; sa position (latitude, longitude) sera calculée à partir de l'adresse. */
    public Client(String nom, String telephone, String email,
                  String adresseNumeroVoie, String adresseCodePostal, String adresseVille) {
        modifier(nom, telephone, email, adresseNumeroVoie, adresseCodePostal, adresseVille);
    }

    /**
     * Met à jour les informations du client. Si l'adresse change, l'ancienne position n'y correspond plus :
     * latitude et longitude sont remises à null, en attendant d'être recalculées.
     */
    public final void modifier(String nom, String telephone, String email,
                               String adresseNumeroVoie, String adresseCodePostal, String adresseVille) {
        boolean adresseChangee = !adresseNumeroVoie.equals(this.adresseNumeroVoie)
                || !adresseCodePostal.equals(this.adresseCodePostal)
                || !adresseVille.equals(this.adresseVille);
        this.nom = nom;
        this.telephone = telephone;
        this.email = email;
        this.adresseNumeroVoie = adresseNumeroVoie;
        this.adresseCodePostal = adresseCodePostal;
        this.adresseVille = adresseVille;
        if (adresseChangee) {
            this.latitude = null;
            this.longitude = null;
        }
    }

    public Integer getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getTelephone() {
        return telephone;
    }

    public String getEmail() {
        return email;
    }

    public String getAdresseNumeroVoie() {
        return adresseNumeroVoie;
    }

    public String getAdresseCodePostal() {
        return adresseCodePostal;
    }

    public String getAdresseVille() {
        return adresseVille;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    /** Position calculée à partir de l'adresse (géocodage), arrondie à 6 décimales. */
    public void localiser(BigDecimal latitude, BigDecimal longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
