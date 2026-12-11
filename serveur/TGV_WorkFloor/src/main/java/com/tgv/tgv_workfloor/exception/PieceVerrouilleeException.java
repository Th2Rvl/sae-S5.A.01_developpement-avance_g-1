package com.tgv.tgv_workfloor.exception;

/**
 * Modification d'une pièce refusée : elle figure sur une commande non encore livrée, elle ne doit plus changer.
 * Le message est celui affiché à l'utilisateur.
 */
public class PieceVerrouilleeException extends RuntimeException {

    public PieceVerrouilleeException(String message) {
        super(message);
    }
}
