package com.tgv.tgv_workfloor.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Aucun client ne porte cet identifiant : la page répond 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ClientIntrouvableException extends RuntimeException {

    public ClientIntrouvableException(Integer id) {
        super("Client introuvable : " + id);
    }
}
