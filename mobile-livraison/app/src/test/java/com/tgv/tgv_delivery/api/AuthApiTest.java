package com.tgv.tgv_delivery.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.tgv.tgv_delivery.R;
import com.tgv.tgv_delivery.model.Session;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

/** Lecture de la réponse de POST /api/connexion et choix des messages d'erreur. */
public class AuthApiTest {

    @Test
    public void lireSession_reponseDeLApi() throws JSONException {
        JSONObject reponse = new JSONObject()
                .put("jeton", "eyJhbGciOiJIUzI1NiJ9.abc.def")
                .put("expireLe", "2026-12-09T22:00:00Z")
                .put("role", "LIVREUR");

        Session session = AuthApi.lireSession("lmartin", reponse);

        assertEquals("lmartin", session.getIdentifiant());
        assertEquals("eyJhbGciOiJIUzI1NiJ9.abc.def", session.getJeton());
        assertEquals(1_796_853_600_000L, session.getExpireLeMs());
        assertTrue(session.estLivreur());
    }

    @Test
    public void lireSession_compteOperateur_nEstPasLivreur() throws JSONException {
        JSONObject reponse = new JSONObject()
                .put("jeton", "x").put("expireLe", "2026-12-09T22:00:00Z").put("role", "OPERATEUR");

        assertFalse(AuthApi.lireSession("jbompa", reponse).estLivreur());
    }

    @Test(expected = JSONException.class)
    public void lireSession_sansJeton_erreur() throws JSONException {
        AuthApi.lireSession("lmartin", new JSONObject().put("expireLe", "2026-12-09T22:00:00Z"));
    }

    @Test
    public void messageErreur_selonLeCodeHttp() {
        assertEquals(R.string.erreur_connexion_identifiants, AuthApi.messageErreur(401));
        assertEquals(R.string.erreur_connexion_champs, AuthApi.messageErreur(422));
        assertEquals(R.string.erreur_connexion_inattendue, AuthApi.messageErreur(500));
    }

    @Test
    public void session_estValide_avecUneMargeDUneMinute() {
        Session session = new Session("lmartin", "x", 1_000_000L, "LIVREUR");

        assertTrue(session.estValide(1_000_000L - 120_000));
        assertFalse(session.estValide(1_000_000L - 30_000));
        assertFalse(new Session("lmartin", "", 1_000_000L, "LIVREUR").estValide(0));
    }
}
