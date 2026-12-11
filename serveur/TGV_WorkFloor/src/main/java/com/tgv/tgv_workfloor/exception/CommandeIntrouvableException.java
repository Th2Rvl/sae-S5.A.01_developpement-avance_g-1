package com.tgv.tgv_workfloor.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Aucune commande ne porte cet identifiant : la page répond 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class CommandeIntrouvableException extends RuntimeException {

    public CommandeIntrouvableException(Integer id) {
        super("Commande introuvable : " + id);
    }
}
