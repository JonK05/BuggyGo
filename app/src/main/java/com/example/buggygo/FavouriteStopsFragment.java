package com.example.buggygo;

import android.os.Bundle;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.annotation.Nullable;
import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class FavouriteStopsFragment  extends Fragment{

    private LinearLayout favouriteContainer;
    private TextView tvEmptyState;

    //Store favourite stops
    private final ArrayList<String> favouriteStops = new ArrayList<>();

    // Available buggy stops
    private final String[] allStops = {
            "Block B",
            "Block D",
            "East Gate",
            "Block F",
            "Block L",
            "Block N",
            "Sports Complex Car Park"
    };

    // Preferred Stop
    private String preferredStop = null;

    // Local Storage
    private SharedPreferences preferences;

    private static final String PREF_NAME = "Member4FavouriteData";
    private static final String KEY_FAVOURITES = "favouriteStops";
    private static final String KEY_PREFERRED = "preferredStop";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState){

        return inflater.inflate(
                R.layout.fragment_favourite_stops,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState){

        super.onViewCreated(view, savedInstanceState);

        favouriteContainer =
                view.findViewById(R.id.favouriteContainer);

        tvEmptyState = view.findViewById(R.id.tvEmptyState);
        Button btnAddStop = view.findViewById(R.id.btnAddStop);
        TextView btnBack = view.findViewById(R.id.btnBack);

        //initiallize SharedPreferences
        preferences = requireContext().getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        // Load saved data
        loadFavouriteStops();

        // Back Btn
        btnBack.setOnClickListener(v ->{

            if (getParentFragmentManager().getBackStackEntryCount() > 0){

                getParentFragmentManager().popBackStack();
            }else{
                requireActivity().finish();
            }
        });

        // Add Stop Button
        btnAddStop.setOnClickListener((v->{
            showAddStopDialog();
        }));

        //Display Favourtie Stops
        displayFavouriteStops();
    }

    // Load data from SharedPreferences
    private  void loadFavouriteStops(){

        favouriteStops.clear();

        Set<String> savedStops = preferences.getStringSet(
                KEY_FAVOURITES,
                new HashSet<>()
        );

        // Keep stops in a consistent order
        for (String stop : allStops) {

            if (savedStops.contains(stop)) {
                favouriteStops.add(stop);
            }
        }

        preferredStop = preferences.getString(
                KEY_PREFERRED,
                null
        );

        // Preferred stop must also be a favourite
        if (!favouriteStops.contains(preferredStop)) {
            preferredStop = null;
        }


    }

    // Save data to SharedPreferences
    private void saveFavouriteStops() {

        SharedPreferences.Editor editor =
                preferences.edit();

        editor.putStringSet(
                KEY_FAVOURITES,
                new HashSet<>(favouriteStops)
        );

        if (preferredStop == null) {

            editor.remove(KEY_PREFERRED);

        } else {

            editor.putString(
                    KEY_PREFERRED,
                    preferredStop
            );
        }

        editor.apply();
    }

    // Display all favourite stops
    private void displayFavouriteStops() {

        favouriteContainer.removeAllViews();

        // Empty State
        if (favouriteStops.isEmpty()) {

            tvEmptyState.setVisibility(View.VISIBLE);

        } else {

            tvEmptyState.setVisibility(View.GONE);
        }

        // Create Favourite Cards
        for (String stop : favouriteStops) {

            View card = getLayoutInflater().inflate(
                    R.layout.item_favourite_stop,
                    favouriteContainer,
                    false
            );

            TextView tvStopName =
                    card.findViewById(R.id.tvStopName);

            TextView tvPreferredBadge =
                    card.findViewById(R.id.tvPreferredBadge);

            Button btnSetPreferred =
                    card.findViewById(R.id.btnSetPreferred);

            Button btnRemove =
                    card.findViewById(R.id.btnRemove);

            // Display Stop Name
            tvStopName.setText(stop);

            // Check Preferred Stop
            boolean isPreferred = stop.equals(preferredStop);

            tvPreferredBadge.setVisibility(
                    isPreferred ? View.VISIBLE : View.GONE
            );

            // Update button
            btnSetPreferred.setText(
                    isPreferred ? "Preferred" : "Set Preferred"
            );

            btnSetPreferred.setEnabled(!isPreferred);

            // Set Preferred Stop
            btnSetPreferred.setOnClickListener(v -> {

                preferredStop = stop;

                saveFavouriteStops();

                displayFavouriteStops();

                Toast.makeText(
                        requireContext(),
                        "Preferred stop updated",
                        Toast.LENGTH_SHORT
                ).show();

            });

            // Remove Favourite Stop
            btnRemove.setOnClickListener(v -> {

                favouriteStops.remove(stop);

                // Clear preferred stop if removed
                if (stop.equals(preferredStop)) {

                    preferredStop = null;
                }

                saveFavouriteStops();

                displayFavouriteStops();

                Toast.makeText(
                        requireContext(),
                        "Favourite stop removed",
                        Toast.LENGTH_SHORT
                ).show();

            });

            favouriteContainer.addView(card);
        }
    }

    // Add Favourite Stop
    private void showAddStopDialog() {

        ArrayList<String> availableStops =
                new ArrayList<>();

        // Prevent duplicate favourites
        for (String stop : allStops) {

            if (!favouriteStops.contains(stop)) {

                availableStops.add(stop);
            }
        }

        // Check if all stops are saved
        if (availableStops.isEmpty()) {

            Toast.makeText(
                    requireContext(),
                    "All stops are already saved",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String[] options =
                availableStops.toArray(new String[0]);

        // Show Dialog
        new AlertDialog.Builder(requireContext())
                .setTitle("Add Favourite Stop")
                .setItems(options, (dialog, which) -> {

                    String selectedStop = options[which];

                    favouriteStops.add(selectedStop);

                    saveFavouriteStops();

                    displayFavouriteStops();

                    Toast.makeText(
                            requireContext(),
                            selectedStop + " added",
                            Toast.LENGTH_SHORT
                    ).show();

                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        favouriteContainer = null;
        tvEmptyState = null;
    }

}
