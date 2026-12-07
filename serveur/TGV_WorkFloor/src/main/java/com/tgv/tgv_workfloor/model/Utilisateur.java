package com.tgv.tgv_workfloor.model;

import com.tgv.tgv_workfloor.model.converter.RoleConverter;
import com.tgv.tgv_workfloor.model.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Utilisateur de l'application (table UTILISATEUR, migration V1). */
@Entity
@Table(name = "UTILISATEUR")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_utilisateur")
    private Integer id;

    @Column(name = "login", nullable = false, unique = true, length = 50)
    private String login;

    @Column(name = "mot_de_passe", nullable = false)
    private String motDePasse;   // hash BCrypt, jamais en clair

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    @Convert(converter = RoleConverter.class)
    @Column(name = "id_role", nullable = false)
    private Role role;

    @Column(name = "actif", nullable = false)
    private boolean actif;

    /** Constructeur exigé par JPA. */
    protected Utilisateur() {
    }

    public Integer getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActif() {
        return actif;
    }
}
