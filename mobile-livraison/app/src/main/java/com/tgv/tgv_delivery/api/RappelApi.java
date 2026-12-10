package com.tgv.tgv_delivery.api;

/**
 * Résultat d'un appel à l'API, appelé sur le thread UI.
 * @param <T> objet du modèle renvoyé en cas de succès
 */
public interface RappelApi<T> {

    void onSucces(T resultat);

    /** @param message message prêt à afficher à l'utilisateur */
    void onErreur(String message);
}
