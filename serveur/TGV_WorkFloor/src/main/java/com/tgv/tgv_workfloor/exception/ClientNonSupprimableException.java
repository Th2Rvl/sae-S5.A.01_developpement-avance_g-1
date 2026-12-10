package com.tgv.tgv_workfloor.exception;

/**
 * Suppression d'un client refusée : des commandes lui sont rattachées (clé étrangère ON DELETE RESTRICT).
 * Le message est celui affiché à l'utilisateur.
 */
public class ClientNonSupprimableException extends RuntimeException {

    public ClientNonSupprimableException(String message) {
        super(message);
    }
}
