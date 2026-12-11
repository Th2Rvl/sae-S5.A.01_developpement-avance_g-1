package com.tgv.tgv_workfloor.exception;

/**
 * Référence de pièce déjà utilisée par une autre pièce du catalogue (contrainte d'unicité de PIECE_CATALOGUE).
 * Le message est celui affiché sous le champ « Référence » du formulaire.
 */
public class ReferenceDejaUtiliseeException extends RuntimeException {

    public ReferenceDejaUtiliseeException(String message) {
        super(message);
    }
}
