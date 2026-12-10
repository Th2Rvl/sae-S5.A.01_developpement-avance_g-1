package com.tgv.tgv_delivery.api;

import android.content.Context;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

/** File de requêtes Volley unique pour toute l'application (créée sur le contexte de l'application). */
public final class RequeteQueue {

    private static RequeteQueue instance;

    private final RequestQueue file;

    private RequeteQueue(Context context) {
        file = Volley.newRequestQueue(context.getApplicationContext());
    }

    public static synchronized RequeteQueue getInstance(Context context) {
        if (instance == null) {
            instance = new RequeteQueue(context);
        }
        return instance;
    }

    public <T> void ajouter(Request<T> requete) {
        file.add(requete);
    }
}
