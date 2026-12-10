package com.tgv.tgv_delivery;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.tgv.tgv_delivery.api.AuthApi;
import com.tgv.tgv_delivery.api.RappelApi;
import com.tgv.tgv_delivery.data.SessionStockage;
import com.tgv.tgv_delivery.model.Session;

/** Écran 01 · Connexion du chauffeur auprès de l'API (POST /api/connexion). */
public class LoginActivity extends AppCompatActivity {

    private static final String ETAT_ERREUR = "erreur";

    private TextInputEditText champIdentifiant;
    private TextInputEditText champMotDePasse;
    private CheckBox caseMemoriser;
    private MaterialButton boutonConnecter;
    private View chargement;
    private TextView texteErreur;

    private SessionStockage sessionStockage;
    private AuthApi authApi;

    /** Android 17 et plus : demande de l'accès au réseau local, puis connexion si l'utilisateur l'accorde. */
    private final ActivityResultLauncher<String> demandeReseauLocal =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), accordee -> {
                if (accordee) {
                    connecter();
                } else {
                    afficherErreur(getString(R.string.erreur_connexion_reseau_local));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionStockage = new SessionStockage(this);

        // Session mémorisée encore valable : pas besoin de se reconnecter.
        if (savedInstanceState == null && sessionStockage.lireValide() != null) {
            ouvrirTournee();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        authApi = new AuthApi(this);
        champIdentifiant = findViewById(R.id.et_identifiant);
        champMotDePasse = findViewById(R.id.et_mot_de_passe);
        caseMemoriser = findViewById(R.id.cb_memoriser);
        boutonConnecter = findViewById(R.id.btn_se_connecter);
        chargement = findViewById(R.id.pb_connexion);
        texteErreur = findViewById(R.id.tv_erreur_connexion);

        if (savedInstanceState == null) {
            champIdentifiant.setText(sessionStockage.identifiantMemorise());
            caseMemoriser.setChecked(sessionStockage.memoriser());
        } else {
            afficherErreur(savedInstanceState.getString(ETAT_ERREUR));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        super.onSaveInstanceState(etat);
        if (texteErreur != null && texteErreur.getVisibility() == View.VISIBLE) {
            etat.putString(ETAT_ERREUR, texteErreur.getText().toString());
        }
    }

    public void clicConnecter(View button) {
        if (reseauLocalABesoinDAutorisation()) {
            demandeReseauLocal.launch(PERMISSION_RESEAU_LOCAL);
            return;
        }
        connecter();
    }

    /** Permission ACCESS_LOCAL_NETWORK (Android 17, SDK 37). */
    private static final String PERMISSION_RESEAU_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK";

    /** Android 17 bloque par défaut le réseau local (dont l'API sur le PC) aux applications qui le ciblent. */
    private boolean reseauLocalABesoinDAutorisation() {
        return Build.VERSION.SDK_INT >= 37
                && checkSelfPermission(PERMISSION_RESEAU_LOCAL) != PackageManager.PERMISSION_GRANTED;
    }

    private void connecter() {
        String identifiant = texte(champIdentifiant.getText()).trim();
        String motDePasse = texte(champMotDePasse.getText());
        if (identifiant.isEmpty() || motDePasse.isEmpty()) {
            afficherErreur(getString(R.string.erreur_connexion_champs));
            return;
        }

        afficherErreur(null);
        attendre(true);
        authApi.connecter(identifiant, motDePasse, new RappelApi<Session>() {
            @Override
            public void onSucces(Session session) {
                sessionStockage.enregistrer(session, caseMemoriser.isChecked());
                ouvrirTournee();
            }

            @Override
            public void onErreur(String message) {
                attendre(false);
                champMotDePasse.setText("");
                afficherErreur(message);
            }
        });
    }

    private void ouvrirTournee() {
        startActivity(new Intent(this, TourneeActivity.class));
        finish();   // pas de retour sur l'écran de connexion avec le bouton « Retour »
    }

    /** Bouton désactivé et indicateur de chargement pendant l'appel à l'API. */
    private void attendre(boolean enCours) {
        boutonConnecter.setEnabled(!enCours);
        champIdentifiant.setEnabled(!enCours);
        champMotDePasse.setEnabled(!enCours);
        chargement.setVisibility(enCours ? View.VISIBLE : View.GONE);
    }

    private void afficherErreur(String message) {
        texteErreur.setText(message);
        texteErreur.setVisibility(message == null || message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private static String texte(Editable saisie) {
        return saisie == null ? "" : saisie.toString();
    }
}
