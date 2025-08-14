package com.example.myapplication;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private EditText emailField, passwordField;
    private Button btnRegister, btnLogin;
    private LocationHelper locationHelper;
    private boolean locationUpdated = false; // Vérifier si la localisation est mise à jour

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialiser Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialiser LocationHelper
        locationHelper = new LocationHelper(this);
        locationHelper.setLocationCallback(this::updateUserLocation);

        // Vérifier si l'utilisateur est déjà connecté
        if (isUserLoggedIn()) {
            locationHelper.requestLocationPermission();
        }

        // Récupérer les éléments de l'interface
        emailField = findViewById(R.id.email);
        passwordField = findViewById(R.id.password);
        btnRegister = findViewById(R.id.btnRegister);
        btnLogin = findViewById(R.id.btnLogin);

        // Gérer l'inscription
        btnRegister.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        });


        // Gérer la connexion
        btnLogin.setOnClickListener(v -> loginUser());

        // Demander la localisation au lancement
        locationHelper.requestLocationPermission();
    }

    private boolean isUserLoggedIn() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        SharedPreferences preferences = getSharedPreferences("user_prefs", MODE_PRIVATE);
        return currentUser != null && preferences.getBoolean("isLoggedIn", false);
    }

    private void loginUser() {
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            FirebaseFirestore db = FirebaseFirestore.getInstance();
                            db.collection("users").document(user.getUid())
                                    .get()
                                    .addOnSuccessListener(documentSnapshot -> {
                                        if (documentSnapshot.exists()) {
                                            String username = documentSnapshot.getString("username");
                                            Toast.makeText(MainActivity.this,
                                                    "Bienvenue " + (username != null ? username : user.getEmail()),
                                                    Toast.LENGTH_SHORT).show();
                                        } else {
                                            Toast.makeText(MainActivity.this,
                                                    "Bienvenue " + user.getEmail(),
                                                    Toast.LENGTH_SHORT).show();
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(MainActivity.this,
                                                "Bienvenue " + user.getEmail(),
                                                Toast.LENGTH_SHORT).show();
                                    });
                        }


                        // Sauvegarder l'état de connexion
                        SharedPreferences preferences = getSharedPreferences("user_prefs", MODE_PRIVATE);
                        SharedPreferences.Editor editor = preferences.edit();
                        editor.putBoolean("isLoggedIn", true);
                        editor.apply();

                        // Demander la localisation après connexion
                        locationHelper.requestLocationPermission();

                    } else {
                        Toast.makeText(MainActivity.this,
                                "Échec de connexion : " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void updateUserLocation(double latitude, double longitude) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Map<String, Object> data = new HashMap<>();
        data.put("email", user.getEmail());
        data.put("location", new GeoPoint(latitude, longitude));
        data.put("timestamp", System.currentTimeMillis());

        db.collection("userLocations")
                .document(user.getUid()) // Utilisation de l'UID pour identifier l'utilisateur
                .set(data)
                .addOnSuccessListener(aVoid -> {
                    Log.d("Location", "Position mise à jour !");
                    locationUpdated = true;
                    redirectToFullScreenMap(); // Aller vers la carte une fois la localisation mise à jour
                })
                .addOnFailureListener(e -> Log.e("Location", "Erreur mise à jour position", e));
    }

    private void redirectToFullScreenMap() {
        if (locationUpdated) { // Ne pas ouvrir la carte tant que la localisation n'est pas mise à jour
            Intent intent = new Intent(MainActivity.this, FullScreenMapActivity.class);
            startActivity(intent);
            finish();
        } else {
            Log.d("Redirect", "Attente de la mise à jour de la position...");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        locationHelper.handlePermissionResult(requestCode, grantResults);
    }
}
