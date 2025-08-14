package com.example.myapplication;

import android.content.Context;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;

import org.json.JSONObject;
import org.osmdroid.util.GeoPoint;

import java.util.List;

public class RestaurantSelector {

    private Context context;
    private BottomSheetBehavior<View> bottomSheetBehavior;
    private RecyclerView restaurantRecyclerView;
    private List<JSONObject> restaurantsList;
    private GeoPoint userLocation;
    private RestaurantAdapter adapter;
    private OnRestaurantSelectedListener restaurantSelectedListener; // Ajout du callback

    // Interface pour notifier quand un restaurant est sélectionné
    public interface OnRestaurantSelectedListener {
        void onRestaurantSelected(GeoPoint restaurantLocation);
    }

    public RestaurantSelector(Context context, View bottomSheet, GeoPoint userLocation,
                              List<JSONObject> restaurantsList,
                              OnRestaurantSelectedListener listener) { // Ajout du listener
        this.context = context;
        this.userLocation = userLocation;
        this.restaurantsList = restaurantsList;
        this.restaurantSelectedListener = listener; // Stocke le callback

        // Initialisation du BottomSheet
        bottomSheetBehavior = BottomSheetBehavior.from(bottomSheet);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);

        restaurantRecyclerView = bottomSheet.findViewById(R.id.restaurantRecyclerView);

        if (restaurantRecyclerView != null) { // Vérification pour éviter un crash
            restaurantRecyclerView.setLayoutManager(new LinearLayoutManager(context));
            adapter = new RestaurantAdapter(restaurantsList, userLocation, this::showRestaurantDetails);
            restaurantRecyclerView.setAdapter(adapter);
        } else {
            Log.e("RestaurantSelector", "Erreur : RecyclerView non trouvé !");
        }
    }

    public void showRestaurantList() {
        if (restaurantsList == null || restaurantsList.isEmpty()) {
            Toast.makeText(context, "Aucun restaurant trouvé !", Toast.LENGTH_SHORT).show();
            Log.e("RestaurantSelector", "Aucun restaurant trouvé !");
            return;
        }

        // Rafraîchir la liste si de nouveaux restaurants sont ajoutés
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void showRestaurantDetails(JSONObject restaurant) {
        try {
            JSONObject tags = restaurant.optJSONObject("tags");
            if (tags == null) return;

            String name = tags.optString("name", "Nom inconnu");
            String cuisine = tags.optString("cuisine", "Cuisine inconnue");
            String openingHours = tags.optString("opening_hours", "Horaires inconnues");

            double lat = restaurant.getDouble("lat");
            double lon = restaurant.getDouble("lon");

            GeoPoint restaurantLocation = new GeoPoint(lat, lon);

            Log.d("RestaurantSelector", "Sélectionné : " + name + " - " + cuisine);

            // Notifier l'activité principale pour centrer la carte
            if (restaurantSelectedListener != null) {
                restaurantSelectedListener.onRestaurantSelected(restaurantLocation);
            }

            // Afficher un Toast pour indiquer la sélection
            Toast.makeText(context, "Sélectionné : " + name + "\nCuisine : " + cuisine, Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Log.e("RestaurantSelector", "Erreur affichage restaurant", e);
        }
    }
}
