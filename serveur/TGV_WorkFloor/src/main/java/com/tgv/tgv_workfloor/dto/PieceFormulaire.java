package com.tgv.tgv_workfloor.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Données du formulaire « Nouvelle pièce » / « Modifier la pièce » (feature/catalogue/formulaire.html).
 * Champs alignés sur la table PIECE_CATALOGUE (migration V1) : reference (unique), designation,
 * poids (DECIMAL(10,2), &gt; 0, 50 kg maximum : paramètre POIDS_MAX_PIECE).
 * La matière (maquette A10) n'existe pas encore en base : facultative en attendant sa migration.
 */
public class PieceFormulaire {

    /** Poids maximum d'une pièce, en kg (maquette A10). TODO : lire le paramètre en base. */
    public static final String POIDS_MAX = "50";

    /** null pour une nouvelle pièce. */
    private Integer id;

    @NotBlank(message = "La référence est obligatoire.")
    @Size(max = 50, message = "50 caractères maximum.")
    private String reference;

    @NotBlank(message = "La désignation est obligatoire.")
    @Size(max = 150, message = "150 caractères maximum.")
    private String designation;

    @Size(max = 100, message = "100 caractères maximum.")
    private String matiere;

    @NotNull(message = "Le poids est obligatoire.")
    @DecimalMin(value = "0", inclusive = false, message = "Le poids doit être supérieur à 0 kg.")
    @DecimalMax(value = POIDS_MAX, message = "Poids maximum d’une pièce : " + POIDS_MAX + " kg.")
    @Digits(integer = 8, fraction = 2, message = "2 décimales maximum.")
    private BigDecimal poids;


    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getMatiere() {
        return matiere;
    }

    public void setMatiere(String matiere) {
        this.matiere = matiere;
    }

    public BigDecimal getPoids() {
        return poids;
    }

    public void setPoids(BigDecimal poids) {
        this.poids = poids;
    }

}
