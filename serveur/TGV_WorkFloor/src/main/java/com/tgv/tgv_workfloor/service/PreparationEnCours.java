package com.tgv.tgv_workfloor.service;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

/**
 * Préparation de la livraison en cours de l'opérateur connecté, gardée dans sa session :
 * commandes retenues et colis composés (pièces de chaque colis).
 *
 * <p>Utilisée tant que la préparation n'est pas enregistrée en base ; elle sera remplacée par les tables
 * COLIS et COMMANDE lors du branchement de l'API. Seul {@link PreparationLivraisonService} la modifie.
 * Les méthodes sont publiques : le bean de session est appelé à travers un proxy CGLIB, qui ne relaie
 * pas les méthodes package-private vers l'objet de la session.
 */
@Component
@SessionScope
public class PreparationEnCours implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private boolean initialisee;
    private final Set<Integer> retenues = new LinkedHashSet<>();
    private final List<ColisEnCours> colis = new ArrayList<>();
    private int prochainIdColis = 1;

    /** Colis composé : pièces (identifiants) d'une seule commande. */
    public static final class ColisEnCours implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private final int id;
        private final int commandeId;
        private final List<Integer> pieces = new ArrayList<>();

        ColisEnCours(int id, int commandeId) {
            this.id = id;
            this.commandeId = commandeId;
        }

        public int getId() {
            return id;
        }

        public int getCommandeId() {
            return commandeId;
        }

        public List<Integer> getPieces() {
            return pieces;
        }
    }

    public boolean estInitialisee() {
        return initialisee;
    }

    public void marquerInitialisee() {
        initialisee = true;
    }

    public Set<Integer> retenues() {
        return retenues;
    }

    public List<ColisEnCours> colis() {
        return colis;
    }

    /** Crée un colis vide pour la commande, placé en dernier. */
    public ColisEnCours nouveauColis(int commandeId) {
        ColisEnCours nouveau = new ColisEnCours(prochainIdColis++, commandeId);
        colis.add(nouveau);
        return nouveau;
    }

    public Optional<ColisEnCours> colisContenant(int pieceId) {
        return colis.stream().filter(c -> c.pieces.contains(pieceId)).findFirst();
    }

    /** Repart de zéro : la préparation d'exemple sera recréée au prochain affichage. */
    public void reinitialiser() {
        initialisee = false;
        retenues.clear();
        colis.clear();
        prochainIdColis = 1;
    }
}
