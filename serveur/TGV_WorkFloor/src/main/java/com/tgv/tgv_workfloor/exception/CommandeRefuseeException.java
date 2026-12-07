package com.tgv.tgv_workfloor.exception;

import java.util.List;

/**
 * Enregistrement ou suppression d'une commande refusé : saisie invalide (client, date, remarque) ou commande
 * déjà partie en livraison. Les messages sont affichés tels quels dans le bandeau d'erreur de la page.
 */
public class CommandeRefuseeException extends RuntimeException {

    private final List<String> erreurs;

    public CommandeRefuseeException(List<String> erreurs) {
        super(String.join(" ", erreurs));
        this.erreurs = List.copyOf(erreurs);
    }

    public CommandeRefuseeException(String erreur) {
        this(List.of(erreur));
    }

    public List<String> getErreurs() {
        return erreurs;
    }
}
