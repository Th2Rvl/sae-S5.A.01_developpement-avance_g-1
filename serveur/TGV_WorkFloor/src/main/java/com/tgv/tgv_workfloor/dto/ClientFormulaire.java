package com.tgv.tgv_workfloor.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Données du formulaire « Nouveau client » / « Modifier le client » (feature/clients/formulaire.html).
 * Les messages d'erreur sont ceux affichés sous les champs.
 * Champs alignés sur la table CLIENT (migration V3) : nom_client, telephone, email,
 * adresse_numero_voie, adresse_code_postal, adresse_ville.
 * La position GPS (latitude, longitude) n'est pas saisie : elle sera calculée à partir de l'adresse.
 */
public class ClientFormulaire {

    /** null pour un nouveau client. */
    private Integer id;

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 150, message = "150 caractères maximum.")
    private String nom;

    /** Adresse précise (numéro et voie, ou lieu-dit), colonne adresse_numero_voie : sert à placer le client sur la carte. */
    @NotBlank(message = "L'adresse de livraison est obligatoire.")
    @Size(max = 255, message = "255 caractères maximum.")
    private String adresseNumeroVoie;

    /* Les @Pattern acceptent un champ vide (« \\s*| ») : un champ vide n'affiche que le message de @NotBlank,
       au lieu de « obligatoire » et « invalide » l'un sous l'autre. */
    @NotBlank(message = "Le code postal est obligatoire.")
    @Pattern(regexp = "\\s*|\\d{5}", message = "Code postal invalide : 5 chiffres attendus.")
    private String codePostal;

    @NotBlank(message = "La ville est obligatoire.")
    @Size(max = 100, message = "100 caractères maximum.")
    private String ville;

    @NotBlank(message = "Le téléphone est obligatoire.")
    @Pattern(regexp = "\\s*|(\\d{2} ?){4}\\d{2}", message = "Numéro invalide : 10 chiffres attendus.")
    private String telephone;

    @Email(message = "Adresse e-mail invalide.")
    @Size(max = 255, message = "255 caractères maximum.")
    private String email;


    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getAdresseNumeroVoie() {
        return adresseNumeroVoie;
    }

    public void setAdresseNumeroVoie(String adresseNumeroVoie) {
        this.adresseNumeroVoie = adresseNumeroVoie;
    }

    public String getCodePostal() {
        return codePostal;
    }

    public void setCodePostal(String codePostal) {
        this.codePostal = codePostal;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

}
