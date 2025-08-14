package com.example.myapplication;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;


import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.Projection;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.infowindow.InfoWindow;

import org.osmdroid.api.IMapController;

import com.google.android.material.bottomsheet.BottomSheetBehavior;


import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class FullScreenMapActivity extends AppCompatActivity {


    private boolean isHeatmapVisible = false;
    private DensityHeatmapOverlay heatmapOverlay;
    private android.os.Handler heatmapRefreshHandler = new android.os.Handler();
    private static final int HEATMAP_REFRESH_INTERVAL = 60 * 1000; // 60 secondes

    private MapView fullScreenMapView;
    private Button btnLogout;

    private GeoPoint userLocation; // 🔥 Stocke la position actuelle de l'utilisateur


    private RestaurantSelector restaurantSelector;

    private List<JSONObject> restaurantsList = new ArrayList<>();


    private static final Map<String, String> cuisineTranslations = new HashMap<>();

    static {
        cuisineTranslations.put("italian", "Italienne");
        cuisineTranslations.put("chinese", "Chinoise");
        cuisineTranslations.put("japanese", "Japonaise");
        cuisineTranslations.put("mexican", "Mexicaine");
        cuisineTranslations.put("indian", "Indienne");
        cuisineTranslations.put("french", "Française");
        cuisineTranslations.put("american", "Américaine");
        cuisineTranslations.put("thai", "Thaïlandaise");
        cuisineTranslations.put("vietnamese", "Vietnamienne");
        cuisineTranslations.put("greek", "Grecque");
        cuisineTranslations.put("spanish", "Espagnole");
        cuisineTranslations.put("korean", "Coréenne");
    }

    private String translateCuisine(String cuisine) {
        return cuisineTranslations.getOrDefault(cuisine.toLowerCase(), cuisine);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_full_screen_map);

        // Initialisation de la carte OSM
        Configuration.getInstance().setUserAgentValue(getApplicationContext().getPackageName());
        fullScreenMapView = findViewById(R.id.mapview);
        fullScreenMapView.setTileSource(TileSourceFactory.MAPNIK);
        fullScreenMapView.setBuiltInZoomControls(true);
        fullScreenMapView.setMultiTouchControls(true);

        // Initialiser LocationHelper pour récupérer la position GPS
        LocationHelper locationHelper = new LocationHelper(this);
        locationHelper.setLocationCallback(this::centerMapOnUserLocation);
        locationHelper.requestLocationPermission(); // Demander la permission GPS

        FloatingActionButton btnSearch = findViewById(R.id.btnSearch);
        btnSearch.setOnClickListener(v -> showRestaurantList());
        // 🔥 Instancier le bouton de menu
        ImageButton btnMenu = findViewById(R.id.btnMenu);
        btnMenu.setOnClickListener(v -> showPopupMenu(v));

        // 🔥 Instancier le bouton de toggle de la heatmap
        FloatingActionButton btnToggleHeatmap = findViewById(R.id.btnToggleHeatmap);
        btnToggleHeatmap.setOnClickListener(v -> toggleHeatmap());




        // Vérifier la connexion Internet avant de charger les données
        if (isNetworkAvailable()) {
            loadRestaurantsAndFastFood();
        } else {
            Toast.makeText(this, "Aucune connexion Internet", Toast.LENGTH_LONG).show();
        }

        // Charger la heatmap au démarrage
        fetchCombinedHeatmapPoints();
        // Démarrer la boucle d'actualisation de la heatmap
        startHeatmapAutoRefresh();
    }
    private void startHeatmapAutoRefresh() {
        heatmapRefreshHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                fetchCombinedHeatmapPoints(); // Recharge les données depuis Firestore
                if (isHeatmapVisible) {
                    addHeatmapOverlay(); // Redessine si heatmap visible
                }
                heatmapRefreshHandler.postDelayed(this, HEATMAP_REFRESH_INTERVAL); // boucle
            }
        }, HEATMAP_REFRESH_INTERVAL);
    }

    // 🔥 Fonction pour afficher le PopupMenu
    private void showPopupMenu(View view) {
        PopupMenu popupMenu = new PopupMenu(this, view);
        popupMenu.getMenuInflater().inflate(R.menu.menu_main, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_profile) {
                Toast.makeText(this, "👤 Ouverture du profil", Toast.LENGTH_SHORT).show();
                return true;
            } else if (item.getItemId() == R.id.action_logout) {
                logoutUser();
                return true;
            }
            return false;
        });

        popupMenu.show();
    }

    private void centerMapOnRestaurant(JSONObject restaurant) {
        try {
            double lat = 0.0, lon = 0.0;

            if (restaurant.has("lat") && restaurant.has("lon")) {
                lat = restaurant.getDouble("lat");
                lon = restaurant.getDouble("lon");
            } else {
                JSONObject tags = restaurant.optJSONObject("tags");
                if (tags != null && tags.has("lat") && tags.has("lon")) {
                    lat = tags.getDouble("lat");
                    lon = tags.getDouble("lon");
                }
            }

            if (lat != 0.0 && lon != 0.0) {
                GeoPoint restaurantLocation = new GeoPoint(lat, lon);

                // 🔁 1. Réinitialiser tous les markers (restaurant ou fast_food)
                for (Overlay overlay : fullScreenMapView.getOverlays()) {
                    if (overlay instanceof Marker) {
                        Marker marker = (Marker) overlay;
                        if (marker.getTitle() != null) {
                            String type = marker.getSnippet() != null && marker.getSnippet().contains("Cuisine") ? "restaurant" : "fast_food";

                            Drawable icon = type.equals("fast_food") ?
                                    ContextCompat.getDrawable(this, R.drawable.ic_fastfood) :
                                    ContextCompat.getDrawable(this, R.drawable.ic_restaurant);

                            if (icon instanceof BitmapDrawable) {
                                icon = resizeDrawable(icon, 30, 30);
                                marker.setIcon(icon);
                            }
                        }
                    }
                }

                // 2. Zoomer sur la position
                IMapController mapController = fullScreenMapView.getController();
                mapController.setZoom(19.0);
                mapController.setCenter(restaurantLocation);

                // 3. Appliquer l'icône de sélection au bon marker
                for (Overlay overlay : fullScreenMapView.getOverlays()) {
                    if (overlay instanceof Marker) {
                        Marker marker = (Marker) overlay;
                        if (marker.getPosition().distanceToAsDouble(restaurantLocation) < 1.0) {
                            Drawable icon = getResources().getDrawable(R.drawable.ic_selected_restaurant);
                            Bitmap bitmap = ((BitmapDrawable) icon).getBitmap();
                            Drawable resizedIcon = new BitmapDrawable(getResources(), Bitmap.createScaledBitmap(bitmap, 60, 60, true));
                            marker.setIcon(resizedIcon);
                            break;
                        }
                    }
                }

                fullScreenMapView.invalidate();
            }

        } catch (Exception e) {
            Log.e("FullScreenMap", "❌ Erreur lors du centrage sur le restaurant", e);
        }
    }



    private void showRestaurantList() {
        if (!restaurantsList.isEmpty() && userLocation != null) {
            RestaurantBottomSheet bottomSheet = new RestaurantBottomSheet(restaurantsList, userLocation, this::centerMapOnRestaurant);
            bottomSheet.show(getSupportFragmentManager(), "RestaurantBottomSheet");
        } else {
            Toast.makeText(this, "Aucun restaurant trouvé ou localisation non disponible", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId(); // Récupérer l'ID de l'élément du menu

        if (id == R.id.action_profile) { // 👤 Profil
            Toast.makeText(this, "👤 Ouverture du profil", Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_logout) { // 🚪 Déconnexion
            logoutUser();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void centerMapOnUserLocation(double latitude, double longitude) {
        if (fullScreenMapView != null) {
            userLocation = new GeoPoint(latitude, longitude); // ✅ Stocke la position

            IMapController mapController = fullScreenMapView.getController();
            mapController.setZoom(18.0);
            mapController.setCenter(userLocation);

            // Supprimer les anciens marqueurs si nécessaire
            fullScreenMapView.getOverlays().removeIf(overlay -> overlay instanceof Marker);

            // Créer un marqueur personnalisé pour la position de l'utilisateur
            Marker userMarker = new Marker(fullScreenMapView);
            userMarker.setPosition(userLocation);
            userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            userMarker.setTitle("Votre Position");

            Drawable icon = getResources().getDrawable(R.drawable.user_marker_icon);
            Bitmap bitmap = ((BitmapDrawable) icon).getBitmap();
            Drawable resizedIcon = new BitmapDrawable(getResources(), Bitmap.createScaledBitmap(bitmap, 60, 60, true));
            userMarker.setIcon(resizedIcon);

            // Ajouter un effet de halo autour du marqueur (cercle bleu)
            userMarker.setInfoWindow(null); // Désactiver l'info-bulle

            // Ajouter le marqueur sur la carte
            fullScreenMapView.getOverlays().add(userMarker);
            fullScreenMapView.invalidate();

            Log.d("MapCenter", "Carte centrée sur : " + latitude + ", " + longitude);
        }
    }

    private void addMarker(GeoPoint point, String name, String cuisine, String openingHours, String type) {
        // Fermer toutes les info windows avant d'afficher une nouvelle
        InfoWindow.closeAllInfoWindowsOn(fullScreenMapView);

        scheduleDailyNotification(); // Planifie la notification quotidienne

        Marker marker = new Marker(fullScreenMapView);
        marker.setPosition(point);
        marker.setTitle(name);
        marker.setSnippet("Cuisine: " + cuisine + "\nHeures: " + openingHours);
        marker.setInfoWindow(new CustomInfoWindow(fullScreenMapView));

        // Charger l'icône et la redimensionner
        Drawable icon = null;
        if (type.equals("fast_food")) {
            icon = ContextCompat.getDrawable(this, R.drawable.ic_fastfood);
        } else {
            icon = ContextCompat.getDrawable(this, R.drawable.ic_restaurant);
        }

        if (icon != null && icon instanceof BitmapDrawable) {
            icon = resizeDrawable(icon, 30, 30); // Ajuster la taille ici
            marker.setIcon(icon);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        }

        fullScreenMapView.getOverlays().add(marker);
        fullScreenMapView.invalidate();
    }

    private Drawable resizeDrawable(Drawable image, int width, int height) {
        if (image == null || !(image instanceof BitmapDrawable)) return image;
        Bitmap bitmap = ((BitmapDrawable) image).getBitmap();
        Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, width, height, false);
        return new BitmapDrawable(getResources(), resizedBitmap);
    }

    private void loadRestaurantsAndFastFood() {
        // Définition d’une bounding box pour Ixelles, Etterbeek, Auderghem, Watermael...
        String urlString =
                "https://overpass-api.de/api/interpreter?data=[out:json];"
                        + "(node[\"amenity\"=\"restaurant\"](50.80,4.36,50.84,4.42);"
                        + " node[\"amenity\"=\"fast_food\"](50.80,4.36,50.84,4.42););"
                        + "out;";



        new Thread(() -> {
            try {
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("User-Agent", "MyAndroidApp/1.0");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(result.toString());
                JSONArray elements = json.getJSONArray("elements");

                runOnUiThread(() -> {
                    restaurantsList.clear(); // Évite d'ajouter les restaurants en double

                    List<Marker> bufferedMarkers = new ArrayList<>();

                    for (int i = 0; i < elements.length(); i++) {
                        try {
                            JSONObject obj = elements.getJSONObject(i);
                            double lat = obj.getDouble("lat");
                            double lon = obj.getDouble("lon");
                            JSONObject tags = obj.optJSONObject("tags");
                            if (tags == null) continue;

                            restaurantsList.add(obj);

                            String name = tags.optString("name", "Nom inconnu");
                            String cuisineRaw = tags.optString("cuisine", "Cuisine inconnue");
                            String cuisine = translateCuisine(cuisineRaw);
                            String openingHours = tags.optString("opening_hours", "Horaires inconnues");
                            String type = tags.optString("amenity", "restaurant");

                            Marker marker = new Marker(fullScreenMapView);
                            marker.setPosition(new GeoPoint(lat, lon));
                            marker.setTitle(name);
                            marker.setSnippet("Cuisine: " + cuisine + "\nHeures: " + openingHours);
                            marker.setInfoWindow(new CustomInfoWindow(fullScreenMapView));

                            Drawable icon = type.equals("fast_food") ?
                                    ContextCompat.getDrawable(this, R.drawable.ic_fastfood) :
                                    ContextCompat.getDrawable(this, R.drawable.ic_restaurant);

                            if (icon instanceof BitmapDrawable) {
                                icon = resizeDrawable(icon, 30, 30);
                                marker.setIcon(icon);
                                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                            }

                            bufferedMarkers.add(marker);

                        } catch (Exception e) {
                            Log.e("JSON_ERROR", "Erreur parsing JSON: " + e.getMessage(), e);
                        }
                    }

// Ajout groupé
                    fullScreenMapView.getOverlays().addAll(bufferedMarkers);
                    fullScreenMapView.invalidate();


                    // Attendre que les restaurants soient chargés avant d'afficher le plus proche
                    if (!restaurantsList.isEmpty() && restaurantSelector != null) {
                        restaurantSelector.showRestaurantList();
                    } else {
                        Log.e("DEBUG", "Aucun restaurant trouvé, vérifiez la requête Overpass !");
                    }
                });


            } catch (Exception e) {
                Log.e("ERROR", "Erreur chargement restaurants et fast-foods", e);
                runOnUiThread(() -> Toast.makeText(this, "Erreur de connexion", Toast.LENGTH_LONG).show());
            }
        }).start();
    }



    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetwork = connectivityManager.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected();
        }
        return false;
    }

    private void logoutUser() {
        FirebaseAuth.getInstance().signOut();

        SharedPreferences preferences = getSharedPreferences("user_prefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean("isLoggedIn", false);
        editor.apply();

        Intent intent = new Intent(FullScreenMapActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void scheduleDailyNotification() {
        Intent intent = new Intent(this, NotificationReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            // Définir l'heure de déclenchement (11h30)
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, 11);
            calendar.set(Calendar.MINUTE, 30);
            calendar.set(Calendar.SECOND, 0);

            // Si l'heure est déjà passée aujourd'hui, programmer pour demain
            if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }

            // Définir l'alarme quotidienne
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
            );
        }
    }

    private void showImmediateNotification() {
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "dailyChannel", "Notifications", NotificationManager.IMPORTANCE_DEFAULT);
            notificationManager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "dailyChannel")
                .setSmallIcon(R.drawable.ic_notification) // mets ton icône ici
                .setContentTitle("Bienvenue !")
                .setContentText("Ton compte a bien été créé. On t’attend sur HELBEats 🍽️")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        notificationManager.notify(999, builder.build());
    }


    // ------------------------------------------------------------------------------------
    //                            CODE AJOUTÉ POUR LA HEATMAP
    // ------------------------------------------------------------------------------------

    // Liste qui contiendra les points Firestore à représenter
    private List<GeoPoint> heatmapPoints = new ArrayList<>();

    private void toggleHeatmap() {
        if (isHeatmapVisible) {
            // Masquer la heatmap
            fullScreenMapView.getOverlays().remove(heatmapOverlay);
            Toast.makeText(this, "Heatmap masquée", Toast.LENGTH_SHORT).show();
        } else {
            // Afficher la heatmap
            addHeatmapOverlay();
            Toast.makeText(this, "Heatmap affichée", Toast.LENGTH_SHORT).show();
        }
        isHeatmapVisible = !isHeatmapVisible;
        fullScreenMapView.invalidate(); // Rafraîchir la carte
    }


    private void addHeatmapOverlay() {
        if (heatmapOverlay != null) {
            fullScreenMapView.getOverlays().remove(heatmapOverlay); // Supprime l'ancienne heatmap si nécessaire
        }

        double minLat = 50.810;      // Coin sud-ouest de ta zone
        double minLon = 4.360;

        heatmapOverlay = new DensityHeatmapOverlay(this, heatmapPoints, minLat, minLon);
        fullScreenMapView.getOverlays().add(heatmapOverlay);

        fullScreenMapView.invalidate();
    }

    private void fetchCombinedHeatmapPoints() {
        Set<String> uniqueCoordinates = new HashSet<>();
        Set<String> usedTitles = new HashSet<>();
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        heatmapPoints = new ArrayList<>();

        // Étape 1 : demoPositions
        db.collection("demoPositions").get().addOnSuccessListener(demoSnapshots -> {
            for (DocumentSnapshot doc : demoSnapshots) {
                com.google.firebase.firestore.GeoPoint geo = doc.getGeoPoint("location");
                if (geo != null) {
                    double lat = geo.getLatitude();
                    double lon = geo.getLongitude();
                    double roundedLat = Math.round(lat * 10000.0) / 10000.0;
                    double roundedLon = Math.round(lon * 10000.0) / 10000.0;
                    String key = roundedLat + "," + roundedLon;
                    String title = doc.getString("title");

                    if (title != null && usedTitles.add(title) && uniqueCoordinates.add(key)) {
                        heatmapPoints.add(new GeoPoint(roundedLat, roundedLon));
                    }

                }
            }

            // Étape 2 : userLocations
            db.collection("userLocations").get().addOnSuccessListener(userSnapshots -> {
                for (DocumentSnapshot doc : userSnapshots) {
                    com.google.firebase.firestore.GeoPoint geo = doc.getGeoPoint("location");
                    String email = doc.getString("email");

                    if (geo != null && email != null &&
                            (currentUser == null || !email.equals(currentUser.getEmail()))) {
                        double lat = geo.getLatitude();
                        double lon = geo.getLongitude();
                        double roundedLat = Math.round(lat * 10000.0) / 10000.0;
                        double roundedLon = Math.round(lon * 10000.0) / 10000.0;
                        String key = roundedLat + "," + roundedLon;

                        if (uniqueCoordinates.add(key)) {
                            heatmapPoints.add(new GeoPoint(roundedLat, roundedLon));
                        }
                    }
                }

                TextView txtUserCount = findViewById(R.id.txtUserCount);
                runOnUiThread(() -> txtUserCount.setText("🔥 " + heatmapPoints.size() + " utilisateur(s)"));


                // Rafraîchir la heatmap si visible
                if (isHeatmapVisible) {
                    addHeatmapOverlay();
                }

            }).addOnFailureListener(e -> Log.e("Firestore", "Erreur userLocations", e));

        }).addOnFailureListener(e -> Log.e("Firestore", "Erreur demoPositions", e));
    }


}
