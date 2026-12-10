package com.tgv.tgv_delivery.model;

/** Session du chauffeur connecté : jeton JWT délivré par l'API et ses informations. */
public class Session {

    /** Seul rôle autorisé sur l'application mobile. */
    public static final String ROLE_LIVREUR = "LIVREUR";

    private final String identifiant;
    private final String jeton;
    private final long expireLeMs;
    private final String role;

    public Session(String identifiant, String jeton, long expireLeMs, String role) {
        this.identifiant = identifiant;
        this.jeton = jeton;
        this.expireLeMs = expireLeMs;
        this.role = role;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public String getJeton() {
        return jeton;
    }

    /** Date d'expiration du jeton, en millisecondes depuis le 1er janvier 1970. */
    public long getExpireLeMs() {
        return expireLeMs;
    }

    public String getRole() {
        return role;
    }

    public boolean estLivreur() {
        return ROLE_LIVREUR.equals(role);
    }

    /** @return true si le jeton est encore valable à l'instant donné (marge d'une minute) */
    public boolean estValide(long maintenantMs) {
        return jeton != null && !jeton.isEmpty() && expireLeMs - 60_000 > maintenantMs;
    }
}
