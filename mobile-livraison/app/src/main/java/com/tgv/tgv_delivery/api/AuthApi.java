package com.tgv.tgv_delivery.api;

import android.content.Context;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkResponse;
import com.android.volley.NoConnectionError;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.tgv.tgv_delivery.R;
import com.tgv.tgv_delivery.model.Session;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/** Connexion du chauffeur : POST /api/connexion, qui renvoie un jeton JWT. */
public class AuthApi {

    private static final String TAG = "AuthApi";

    static final String URL_CONNEXION = ApiConfig.URL_API + "/connexion";

    private final Context context;

    public AuthApi(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Envoie les identifiants à l'API.
     * Succès : la session (jeton, expiration, rôle). Échec : un message à afficher
     * (identifiants refusés, serveur injoignable, compte qui n'est pas un compte chauffeur…).
     */
    public void connecter(String identifiant, String motDePasse, RappelApi<Session> rappel) {
        JSONObject corps = new JSONObject();
        try {
            corps.put("identifiant", identifiant);
            corps.put("motDePasse", motDePasse);
        } catch (JSONException e) {
            rappel.onErreur(context.getString(R.string.erreur_connexion_inattendue));
            return;
        }

        JsonObjectRequest requete = new JsonObjectRequest(com.android.volley.Request.Method.POST, URL_CONNEXION, corps,
                reponse -> {
                    Session session;
                    try {
                        session = lireSession(identifiant, reponse);
                    } catch (JSONException | DateTimeParseException e) {
                        rappel.onErreur(context.getString(R.string.erreur_connexion_inattendue));
                        return;
                    }
                    if (!session.estLivreur()) {
                        rappel.onErreur(context.getString(R.string.erreur_connexion_role));
                        return;
                    }
                    rappel.onSucces(session);
                },
                erreur -> {
                    Log.w(TAG, "Échec de POST " + URL_CONNEXION, erreur);
                    rappel.onErreur(context.getString(messageErreur(erreur)));
                });
        requete.setRetryPolicy(new DefaultRetryPolicy(ApiConfig.DELAI_REQUETE_MS, 0, 1f));
        requete.setShouldCache(false);
        RequeteQueue.getInstance(context).ajouter(requete);
    }

    /**
     * Convertit la réponse de l'API en session.
     * Réponse attendue : {"jeton": "...", "expireLe": "2026-12-09T22:00:00Z", "role": "LIVREUR"}.
     */
    static Session lireSession(String identifiant, JSONObject reponse) throws JSONException {
        String jeton = reponse.getString("jeton");
        long expireLe = Instant.parse(reponse.getString("expireLe")).toEpochMilli();
        String role = reponse.optString("role", "");
        return new Session(identifiant, jeton, expireLe, role);
    }

    /** Message (ressource) correspondant à l'erreur Volley. */
    static int messageErreur(VolleyError erreur) {
        // 401 : HttpURLConnection lève parfois une IOException (« No authentication challenges found »)
        if (erreur instanceof AuthFailureError || causeContient(erreur, "authentication challenge")) {
            return R.string.erreur_connexion_identifiants;
        }
        if (erreur instanceof TimeoutError || erreur instanceof NoConnectionError) {
            return R.string.erreur_connexion_serveur;
        }
        NetworkResponse reponse = erreur.networkResponse;
        if (reponse == null) {
            return R.string.erreur_connexion_serveur;
        }
        return messageErreur(reponse.statusCode);
    }

    private static boolean causeContient(Throwable erreur, String texte) {
        for (Throwable t = erreur; t != null; t = t.getCause()) {
            if (t.getMessage() != null && t.getMessage().contains(texte)) {
                return true;
            }
        }
        return false;
    }

    /** Message (ressource) correspondant au code HTTP renvoyé par l'API. */
    static int messageErreur(int codeHttp) {
        switch (codeHttp) {
            case 401:
            case 403:
                return R.string.erreur_connexion_identifiants;
            case 400:
            case 422:
                return R.string.erreur_connexion_champs;
            default:
                return R.string.erreur_connexion_inattendue;
        }
    }
}
