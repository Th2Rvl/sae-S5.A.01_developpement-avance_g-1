package com.tgv.tgv_workfloor.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Aucune boucle de livraison ne porte cet identifiant : la page répond 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class BoucleIntrouvableException extends RuntimeException {

    public BoucleIntrouvableException(Integer id) {
        super("Boucle de livraison introuvable : " + id);
    }
}
