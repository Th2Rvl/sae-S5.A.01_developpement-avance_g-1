package com.tgv.tgv_delivery.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.tgv.tgv_delivery.model.Session;

/**
 * Session du chauffeur dans les préférences de l'application.
 * Le mot de passe n'est jamais enregistré : seulement l'identifiant et le jeton (avec sa date d'expiration).
 */
public class SessionStockage {

    private static final String FICHIER = "session";
    private static final String CLE_IDENTIFIANT = "identifiant";
    private static final String CLE_JETON = "jeton";
    private static final String CLE_EXPIRE_LE = "expire_le";
    private static final String CLE_ROLE = "role";
    private static final String CLE_MEMORISER = "memoriser";

    /** Session de l'exécution en cours (même si l'utilisateur n'a pas demandé à être mémorisé). */
    private static Session sessionCourante;

    private final SharedPreferences preferences;

    public SessionStockage(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(FICHIER, Context.MODE_PRIVATE);
    }

    /**
     * Ouvre la session. Si memoriser est vrai, elle est gardée après la fermeture de l'application
     * (connexion automatique tant que le jeton est valable) ; sinon seul l'identifiant est oublié aussi.
     */
    public void enregistrer(Session session, boolean memoriser) {
        sessionCourante = session;
        SharedPreferences.Editor edition = preferences.edit().clear().putBoolean(CLE_MEMORISER, memoriser);
        if (memoriser) {
            edition.putString(CLE_IDENTIFIANT, session.getIdentifiant())
                    .putString(CLE_JETON, session.getJeton())
                    .putLong(CLE_EXPIRE_LE, session.getExpireLeMs())
                    .putString(CLE_ROLE, session.getRole());
        }
        edition.apply();
    }

    /** @return la session ouverte (en mémoire, sinon mémorisée), ou null s'il n'y en a pas */
    public Session lire() {
        if (sessionCourante != null) {
            return sessionCourante;
        }
        String jeton = preferences.getString(CLE_JETON, null);
        if (jeton == null) {
            return null;
        }
        sessionCourante = new Session(preferences.getString(CLE_IDENTIFIANT, ""), jeton,
                preferences.getLong(CLE_EXPIRE_LE, 0), preferences.getString(CLE_ROLE, ""));
        return sessionCourante;
    }

    /** @return la session si son jeton est encore valable, sinon null */
    public Session lireValide() {
        Session session = lire();
        return session != null && session.estValide(System.currentTimeMillis()) ? session : null;
    }

    /** Identifiant à pré-remplir sur l'écran de connexion (vide si rien n'est mémorisé). */
    public String identifiantMemorise() {
        return preferences.getString(CLE_IDENTIFIANT, "");
    }

    /** Dernier choix de la case « Mémoriser » (cochée par défaut). */
    public boolean memoriser() {
        return preferences.getBoolean(CLE_MEMORISER, true);
    }

    /** Ferme la session : le jeton est oublié, l'identifiant mémorisé est conservé. */
    public void deconnecter() {
        sessionCourante = null;
        preferences.edit().remove(CLE_JETON).remove(CLE_EXPIRE_LE).remove(CLE_ROLE).apply();
    }
}
