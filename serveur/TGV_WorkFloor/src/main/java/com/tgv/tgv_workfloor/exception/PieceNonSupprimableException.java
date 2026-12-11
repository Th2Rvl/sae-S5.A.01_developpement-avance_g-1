package com.tgv.tgv_workfloor.exception;

/**
 * Retrait d'une pièce refusé : elle figure sur une commande non encore livrée, elle ne doit plus changer.
 * Le message est celui affiché à l'utilisateur.
 */
public class PieceNonSupprimableException extends RuntimeException {

    public PieceNonSupprimableException(String message) {
        super(message);
    }
}
