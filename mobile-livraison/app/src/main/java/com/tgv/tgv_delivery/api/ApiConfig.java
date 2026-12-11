package com.tgv.tgv_delivery.api;

/** Adresse de l'API TGV WorkFloor (une seule constante pour toute l'application). */
public final class ApiConfig {

    /**
     * Racine de l'API. 10.0.2.2 est l'ordinateur hôte vu depuis l'émulateur Android ;
     * sur un téléphone réel, remplacer par l'adresse IP du PC (même réseau Wi-Fi) ou du serveur déployé.
     */
    public static final String URL_API = "http://10.0.2.2:8080/api";

    /** Délai d'attente d'une requête, en millisecondes. */
    public static final int DELAI_REQUETE_MS = 10_000;

    private ApiConfig() {
    }
}
