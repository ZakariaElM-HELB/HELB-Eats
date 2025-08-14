plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services") // Ajouté pour Firebase
}

android {
    namespace = "com.example.myapplication"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.myapplication"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    implementation("org.osmdroid:osmdroid-android:6.1.14") // Vérifiez la dernière version sur Maven Central

    // Import du Firebase BoM pour gérer automatiquement les versions des dépendances Firebase
    implementation(platform("com.google.firebase:firebase-bom:33.9.0"))



    // Dépendances Firebase (sans spécifier de version pour laisser la BoM gérer)
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth") // Authentification Firebase
    implementation("com.google.firebase:firebase-firestore")

    implementation("com.google.android.gms:play-services-location:21.0.1")



    // ...
    implementation("androidx.work:work-runtime:2.8.1") // ou version plus récente
}
