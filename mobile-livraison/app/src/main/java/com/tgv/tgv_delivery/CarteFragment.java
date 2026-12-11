package com.tgv.tgv_delivery;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;

/**
 * Fragment affichant la carte OpenStreetMap de la tournée.
 */
public class CarteFragment extends Fragment implements View.OnClickListener {

    private MapView mapView;

    public static CarteFragment newInstance() {
        return new CarteFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        if (getContext() != null) {
            Configuration.getInstance().setUserAgentValue(getContext().getPackageName());
        }
        View vueDuFragment = inflater.inflate(R.layout.fragment_carte, container, false);

        mapView = vueDuFragment.findViewById(R.id.map_view);

        if (mapView != null) {
            mapView.setTileSource(TileSourceFactory.MAPNIK);
            mapView.setMultiTouchControls(true);

            // Centrer la carte sur Rodez (correspondant aux adresses de la tournée)
            IMapController mapController = mapView.getController();
            mapController.setZoom(14.0);
            GeoPoint rodez = new GeoPoint(44.3508, 2.5786);
            mapController.setCenter(rodez);
        }

        return vueDuFragment;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    public void onClick(View v) {
        // Non utilisé pour le moment
    }
}
