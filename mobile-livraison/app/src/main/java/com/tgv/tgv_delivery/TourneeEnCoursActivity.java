package com.tgv.tgv_delivery;

import android.content.Intent;
import android.os.Bundle;

import com.tgv.tgv_delivery.data.SessionStockage;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;

public class TourneeEnCoursActivity extends AppCompatActivity {
    private DrawerLayout drawerLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tournee_en_cours);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        drawerLayout = findViewById(R.id.drawer_layout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> {
                if (drawerLayout != null) {
                    drawerLayout.openDrawer(GravityCompat.START);
                }
            });
        }

        NavigationView navView = findViewById(R.id.nav_view);
        if (navView != null) {
            navView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_colis || id == R.id.nav_carte_tournee || id == R.id.nav_boucle) {
                    startActivity(new Intent(this, TourneeActivity.class));
                } else if (id == R.id.nav_ordre) {
                    startActivity(new Intent(this, OrdreChargementActivity.class));
                } else if (id == R.id.nav_tournee_en_cours) {
                    // Déjà sur cet écran
                } else if (id == R.id.nav_prochaine) {
                    startActivity(new Intent(this, CarteLivraisonActivity.class));
                } else if (id == R.id.nav_fin) {
                    startActivity(new Intent(this, FinTourneeActivity.class));
                } else if (id == R.id.nav_logout) {
                    new SessionStockage(this).deconnecter();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
                if (drawerLayout != null) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                }
                return true;
            });
        }
    }
}
