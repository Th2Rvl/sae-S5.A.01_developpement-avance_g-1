package com.tgv.tgv_workfloor.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Aucune pièce du catalogue ne porte cet identifiant : la page répond 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class PieceIntrouvableException extends RuntimeException {

    public PieceIntrouvableException(Integer id) {
        super("Pièce introuvable : " + id);
    }
}
