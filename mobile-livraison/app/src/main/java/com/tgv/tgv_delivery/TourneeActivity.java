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
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class TourneeActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tournee);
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
        ViewPager2 pager = findViewById(R.id.activity_main_viewpager);
        TabLayout gestionnaireOnglet = findViewById(R.id.tab_layout);

        if (navView != null) {
            navView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_colis) {
                    pager.setCurrentItem(0);
                } else if (id == R.id.nav_carte_tournee) {
                    pager.setCurrentItem(1);
                } else if (id == R.id.nav_boucle) {
                    pager.setCurrentItem(2);
                } else if (id == R.id.nav_ordre) {
                    startActivity(new Intent(this, OrdreChargementActivity.class));
                } else if (id == R.id.nav_tournee_en_cours) {
                    startActivity(new Intent(this, TourneeEnCoursActivity.class));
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

        // viewpager défini dans la vue
        pager.setAdapter(new TourneeFragmentAdapter(this));

        String[] titreOnglet = {getString(R.string.onglet_colis),
                getString(R.string.onglet_carte), getString(R.string.onglet_boucle)};

        new TabLayoutMediator(gestionnaireOnglet, pager,
                (tab, position) -> tab.setText(titreOnglet[position])).attach();

        gestionnaireOnglet.addOnTabSelectedListener(
                new TabLayout.OnTabSelectedListener() {
                    public void onTabSelected(TabLayout.Tab tab) {
                        int numFragCourant = pager.getCurrentItem();
                        Fragment courant =
                                getSupportFragmentManager().findFragmentByTag("f" + numFragCourant);
                    }
                    @Override
                    public void onTabUnselected(TabLayout.Tab tab) {
                        // rien
                    }
                    @Override
                    public void onTabReselected(TabLayout.Tab tab) {
                        // rien
                    }
                }
        );
    }
}
