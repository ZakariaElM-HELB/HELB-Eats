package com.example.myapplication;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import org.json.JSONObject;
import org.osmdroid.util.GeoPoint;

import java.util.List;

public class RestaurantBottomSheet extends BottomSheetDialogFragment {

    private RecyclerView restaurantRecyclerView;
    private RestaurantAdapter adapter;
    private EditText searchRestaurant;
    private List<JSONObject> restaurantsList;
    private GeoPoint userLocation; // 🔥 Ajout de la position de l'utilisateur
    private RestaurantAdapter.OnRestaurantClickListener listener;

    // 🔥 Modifie le constructeur pour inclure `userLocation`
    public RestaurantBottomSheet(List<JSONObject> restaurantsList, GeoPoint userLocation, RestaurantAdapter.OnRestaurantClickListener listener) {
        this.restaurantsList = restaurantsList;
        this.userLocation = userLocation;
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_content, container, false);

        searchRestaurant = view.findViewById(R.id.searchRestaurant);
        restaurantRecyclerView = view.findViewById(R.id.restaurantRecyclerView);
        restaurantRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // 🔥 Passer `userLocation` à l'adaptateur
        adapter = new RestaurantAdapter(restaurantsList, userLocation, restaurant -> {
            listener.onRestaurantClick(restaurant);
            dismissBottomSheet();
        });

        restaurantRecyclerView.setAdapter(adapter);

        // 🔍 Ajout de la recherche en temps réel
        searchRestaurant.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        return view;
    }

    public void dismissBottomSheet() {
        if (getDialog() != null) {
            getDialog().dismiss();
        }
    }
}
