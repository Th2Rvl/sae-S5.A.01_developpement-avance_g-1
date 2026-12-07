package com.tgv.tgv_workfloor.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Aucune pièce de commande (exemplaire) ne porte cet identifiant : la page répond 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class PieceCommandeIntrouvableException extends RuntimeException {

    public PieceCommandeIntrouvableException(Integer id) {
        super("Pièce de commande introuvable : " + id);
    }
}
