package com.example.myapplication;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText usernameField, emailField, passwordField;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        usernameField = findViewById(R.id.editUsername);
        emailField = findViewById(R.id.editEmail);
        passwordField = findViewById(R.id.editPassword);
        Button createBtn = findViewById(R.id.btnCreateAccount);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        createBtn.setOnClickListener(v -> createAccount());
    }

    private void createAccount() {
        String username = usernameField.getText().toString().trim();
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString().trim();

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    String uid = mAuth.getCurrentUser().getUid();
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("username", username);
                    userMap.put("email", email);

                    db.collection("users").document(uid).set(userMap)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Inscription réussie", Toast.LENGTH_SHORT).show();

                                // 🔔 Notification immédiate de test
                                NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    NotificationChannel channel = new NotificationChannel(
                                            "dailyChannel", "Notifications", NotificationManager.IMPORTANCE_DEFAULT);
                                    manager.createNotificationChannel(channel);
                                }
                                NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "dailyChannel")
                                        .setSmallIcon(R.drawable.ic_notification) // mets ton icône ici
                                        .setContentTitle("Bienvenue !")
                                        .setContentText("Ton compte a bien été créé sur HELBEats 🍽️")
                                        .setPriority(NotificationCompat.PRIORITY_DEFAULT);

                                manager.notify(999, builder.build());

                                // Redirection vers l'accueil
                                startActivity(new Intent(RegisterActivity.this, MainActivity.class));
                                finish();
                            })

                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Erreur Firestore : " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Erreur Auth : " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
