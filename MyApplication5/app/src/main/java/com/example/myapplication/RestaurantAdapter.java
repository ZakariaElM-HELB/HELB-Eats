package com.example.myapplication;

import android.location.Location;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;
import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RestaurantAdapter extends RecyclerView.Adapter<RestaurantAdapter.ViewHolder> implements Filterable {

    private List<JSONObject> restaurantsList;
    private GeoPoint userLocation; // Position actuelle de l'utilisateur
    private OnRestaurantClickListener listener;

    private List<JSONObject> restaurantsListFull; // Liste complète pour la recherche






    public RestaurantAdapter(List<JSONObject> restaurantsList, GeoPoint userLocation, OnRestaurantClickListener listener) {
        this.restaurantsList = new ArrayList<>(restaurantsList);
        this.restaurantsListFull = new ArrayList<>(restaurantsList); // ✅ Copie complète pour la recherche
        this.userLocation = userLocation;
        this.listener = listener;
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_restaurant, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JSONObject restaurant = restaurantsList.get(position);
        JSONObject tags = restaurant.optJSONObject("tags");

        // 🌟 Ajout des émojis
        String name = "🍽️ " + (tags != null ? tags.optString("name", "Nom inconnu") : "Nom inconnu");
        String cuisine = "🍜 Cuisine : " + (tags != null ? tags.optString("cuisine", "Cuisine inconnue") : "Cuisine inconnue");

        holder.restaurantName.setText(name);
        holder.restaurantCuisine.setText(cuisine);

        // 📍 Calcul de la distance entre l'utilisateur et le restaurant
        double lat = restaurant.optDouble("lat", 0.0);
        double lon = restaurant.optDouble("lon", 0.0);
        double distance = calculateDistance(userLocation, new GeoPoint(lat, lon));

        // 🛠️ Vérification de la distance
        if (distance == -1) {
            holder.restaurantDistance.setText("📍 Distance : N/A");
        } else {
            String distanceText = distance < 1000 ?
                    String.format(Locale.getDefault(), "📍 %.0f m", distance) :
                    String.format(Locale.getDefault(), "📍 %.2f km", distance / 1000);

            holder.restaurantDistance.setText(distanceText);
        }

        // 🎯 Ajout du clic pour zoomer sur le restaurant
        holder.itemView.setOnClickListener(v -> listener.onRestaurantClick(restaurant));
    }


    @Override
    public int getItemCount() {
        return restaurantsList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView restaurantName, restaurantCuisine, restaurantDistance;

        public ViewHolder(View itemView) {
            super(itemView);
            restaurantName = itemView.findViewById(R.id.restaurantItemName);
            restaurantCuisine = itemView.findViewById(R.id.restaurantItemCuisine);
            restaurantDistance = itemView.findViewById(R.id.restaurantItemDistance); // Ajout du champ distance
        }
    }

    // 🔥 Fonction pour calculer la distance entre deux points
    private double calculateDistance(GeoPoint start, GeoPoint end) {
        float[] results = new float[1];
        Location.distanceBetween(start.getLatitude(), start.getLongitude(), end.getLatitude(), end.getLongitude(), results);
        return results[0]; // Distance en mètres
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                List<JSONObject> filteredList = new ArrayList<>();
                if (constraint == null || constraint.length() == 0) {
                    filteredList.addAll(restaurantsListFull); // ✅ Utiliser la liste complète
                } else {
                    String filterPattern = constraint.toString().toLowerCase().trim();
                    for (JSONObject restaurant : restaurantsListFull) {
                        JSONObject tags = restaurant.optJSONObject("tags");
                        if (tags != null) {
                            String name = tags.optString("name", "").toLowerCase();
                            if (name.contains(filterPattern)) {
                                filteredList.add(restaurant);
                            }
                        }
                    }
                }
                FilterResults results = new FilterResults();
                results.values = filteredList;
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                restaurantsList.clear();
                restaurantsList.addAll((List<JSONObject>) results.values);
                notifyDataSetChanged();
            }
        };
    }


    public interface OnRestaurantClickListener {
        void onRestaurantClick(JSONObject restaurant);
    }
}
