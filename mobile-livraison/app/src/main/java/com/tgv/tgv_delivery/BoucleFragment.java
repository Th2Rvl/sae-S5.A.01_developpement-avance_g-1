package com.tgv.tgv_delivery;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;

/**
 * Fragment gérant l'affichage de la boucle de livraison.
 */
public class BoucleFragment extends Fragment {

    public static BoucleFragment newInstance() {
        return new BoucleFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View vueDuFragment = inflater.inflate(R.layout.fragment_boucle, container, false);

        View btnOrdreManuel = vueDuFragment.findViewById(R.id.btn_ordre_manuel);
        if (btnOrdreManuel != null) {
            btnOrdreManuel.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), OrdreManuelActivity.class);
                startActivity(intent);
            });
        }

        return vueDuFragment;
    }
}
