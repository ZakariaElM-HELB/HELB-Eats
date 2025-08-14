package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.infowindow.MarkerInfoWindow;

public class CustomInfoWindow extends MarkerInfoWindow {

    public CustomInfoWindow(MapView mapView) {
        super(R.layout.infowindow_layout, mapView);
    }

    @Override
    public void onOpen(Object item) {
        Marker marker = (Marker) item;
        View view = getView();

        // Récupérer les éléments UI
        TextView title = view.findViewById(R.id.info_title);
        TextView snippet = view.findViewById(R.id.info_snippet);

        // Définir les valeurs
        title.setText(marker.getTitle());
        snippet.setText(marker.getSnippet());
    }
}
