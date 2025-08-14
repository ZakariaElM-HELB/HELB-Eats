package com.example.myapplication;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.Log;
import android.view.MotionEvent;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.Projection;
import org.osmdroid.views.overlay.Overlay;

import java.util.ArrayList;
import java.util.List;

public class DensityHeatmapOverlay extends Overlay {

    private List<GeoPoint> points;
    private Context context;
    private List<HeatZone> heatZones;
    private static final double INFLUENCE_RADIUS = 0.005; // 400m
    private static final int PIXEL_CLUSTER_RADIUS = 150; // Rayon pour fusionner visuellement les zones

    private int maxCount = 1;

    private static class HeatZone {
        GeoPoint centerGeo;
        Point center;
        float radius;
        int count;
    }

    public DensityHeatmapOverlay(@NonNull Context context, List<GeoPoint> points, double minLat, double minLon) {
        this.context = context;
        this.points = points;
        this.heatZones = new ArrayList<>();
    }

    private void computeHeatZones() {
        List<GeoPoint> ungroupedPoints = new ArrayList<>(points);

        while (!ungroupedPoints.isEmpty()) {
            GeoPoint seed = ungroupedPoints.remove(0);
            List<GeoPoint> cluster = new ArrayList<>();
            cluster.add(seed);

            for (int i = ungroupedPoints.size() - 1; i >= 0; i--) {
                GeoPoint candidate = ungroupedPoints.get(i);
                if (seed.distanceToAsDouble(candidate) <= INFLUENCE_RADIUS * 111000) {
                    cluster.add(candidate);
                    ungroupedPoints.remove(i);
                }
            }

            double avgLat = 0, avgLon = 0;
            for (GeoPoint p : cluster) {
                avgLat += p.getLatitude();
                avgLon += p.getLongitude();
            }
            avgLat /= cluster.size();
            avgLon /= cluster.size();

            HeatZone zone = new HeatZone();
            zone.centerGeo = new GeoPoint(avgLat, avgLon);
            zone.radius = 100 + cluster.size() * 50;
            zone.count = cluster.size();
            heatZones.add(zone);

            if (zone.count > maxCount) {
                maxCount = zone.count;
            }
        }
    }

    @Override
    public void draw(Canvas canvas, MapView mapView, boolean shadow) {

        if (shadow) return;
        Log.d("Heatmap", "Nombre de points reçus : " + points.size());

        Projection projection = mapView.getProjection();
        List<HeatZone> dynamicZones = new ArrayList<>();

        // Regrouper dynamiquement les points visibles
        for (GeoPoint point : points) {
            Point screenPoint = projection.toPixels(point, null);
            boolean added = false;

            for (HeatZone zone : dynamicZones) {
                float dx = zone.center.x - screenPoint.x;
                float dy = zone.center.y - screenPoint.y;
                float distance = (float) Math.hypot(dx, dy);

                if (distance <= PIXEL_CLUSTER_RADIUS) {
                    zone.count++;
                    zone.center.x = (zone.center.x + screenPoint.x) / 2;
                    zone.center.y = (zone.center.y + screenPoint.y) / 2;
                    added = true;
                    break;
                }
            }

            if (!added) {
                HeatZone newZone = new HeatZone();
                newZone.center = screenPoint;
                newZone.count = 1;
                newZone.radius = 100;
                dynamicZones.add(newZone);
            }
        }

        // Déterminer l’intensité maximale locale
        int maxLocalCount = 1;
        for (HeatZone z : dynamicZones) {
            if (z.count > maxLocalCount) maxLocalCount = z.count;
        }

        // Dessiner chaque zone avec couleur et rayon dynamiques
        for (HeatZone zone : dynamicZones) {
            float intensity = zone.count / (float) maxLocalCount;
            float baseRadius = zone.radius + zone.count * 10;
            float finalRadius = Math.min(baseRadius, 250f); // Limite de rayon visuel

            Paint paint = new Paint();
            paint.setAntiAlias(true);
            paint.setStyle(Paint.Style.FILL);

            RadialGradient gradient = new RadialGradient(
                    zone.center.x, zone.center.y,
                    finalRadius,
                    getColorForIntensity(intensity),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP);
            paint.setShader(gradient);

            canvas.drawCircle(zone.center.x, zone.center.y, finalRadius, paint);
        }

        // Met à jour heatZones pour onSingleTapConfirmed
        this.heatZones = dynamicZones;
    }


    private int getColorForIntensity(float intensity) {
        if (intensity >= 1.0f) {
            return Color.rgb(255, 0, 0); // Rouge
        } else if (intensity >= 0.6f) {
            return Color.rgb(255, 165, 0); // Orange
        } else if (intensity >= 0.3f) {
            return Color.rgb(255, 255, 0); // Jaune
        } else {
            return Color.rgb(0, 255, 0); // Vert
        }
    }

    @Override
    public boolean onSingleTapConfirmed(MotionEvent event, MapView mapView) {
        for (HeatZone zone : heatZones) {
            float dx = event.getX() - zone.center.x;
            float dy = event.getY() - zone.center.y;
            float distance = (float) Math.hypot(dx, dy);
            if (distance <= zone.radius) {
                Toast.makeText(context, zone.count + " utilisateur(s) ici", Toast.LENGTH_SHORT).show();
                return true;
            }
        }
        return super.onSingleTapConfirmed(event, mapView);
    }
}
