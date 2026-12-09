package com.example.buggygo;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.buggygo.database.BuggyDatabase;

import java.util.Collections;
import java.util.List;

public class FavouriteStopsFragment extends Fragment {
    private FavouriteStopStore store;
    private AlertDialog addDialog;
    private final Handler main = new Handler(Looper.getMainLooper());
    private int loadGeneration;

    public FavouriteStopsFragment() {
        super(R.layout.fragment_favourite_stops);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        store = new FavouriteStopStore(requireContext());
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        displayFavouriteStops();
        loadStops();
    }

    private void loadStops() {
        int generation = ++loadGeneration;
        Button add = requireView().findViewById(R.id.btnAddStop);
        add.setEnabled(false);
        add.setText(R.string.favourite_loading);
        requireView().findViewById(R.id.favouriteLoadError).setVisibility(View.GONE);

        try {
            BuggyDatabase database = BuggyDatabase.getInstance(requireContext());
            database.getQueryExecutor().execute(() -> {
                try {
                    List<String> stops = FavouriteStopStore.readTimetableStops(database);
                    main.post(() -> finishLoading(generation, stops));
                } catch (RuntimeException error) {
                    Log.w("FavouriteStops", "Could not read timetable stops", error);
                    main.post(() -> finishLoading(generation, Collections.emptyList()));
                }
            });
        } catch (RuntimeException error) {
            Log.w("FavouriteStops", "Could not open the timetable database", error);
            finishLoading(generation, Collections.emptyList());
        }
    }

    private void finishLoading(int generation, List<String> stops) {
        if (generation != loadGeneration || getView() == null) return;
        boolean empty = !store.setAvailableStops(stops);
        requireView().findViewById(R.id.favouriteLoadError)
                .setVisibility(empty ? View.VISIBLE : View.GONE);
        Button add = requireView().findViewById(R.id.btnAddStop);
        add.setEnabled(true);
        add.setText(empty ? R.string.favourite_retry : R.string.favourite_add);
        add.setOnClickListener(v -> {
            if (empty) loadStops();
            else showAddStopDialog();
        });
        displayFavouriteStops();
    }

    private void displayFavouriteStops() {
        View view = requireView();
        LinearLayout container = view.findViewById(R.id.favouriteContainer);
        List<String> favourites = store.getFavourites();
        String preferred = store.getPreferred();

        container.removeAllViews();
        view.findViewById(R.id.favouriteEmptyPanel)
                .setVisibility(favourites.isEmpty() ? View.VISIBLE : View.GONE);

        for (String stop : favourites) {
            View card = getLayoutInflater().inflate(R.layout.item_favourite_stop, container, false);
            TextView name = card.findViewById(R.id.tvStopName);
            Button prefer = card.findViewById(R.id.btnSetPreferred);
            Button remove = card.findViewById(R.id.btnRemove);
            boolean isPreferred = stop.equals(preferred);

            name.setText(stop);
            card.findViewById(R.id.tvPreferredBadge)
                    .setVisibility(isPreferred ? View.VISIBLE : View.GONE);
            prefer.setText(isPreferred ? R.string.favourite_preferred : R.string.favourite_set_preferred);
            prefer.setEnabled(!isPreferred);
            if (!isPreferred) {
                prefer.setContentDescription(getString(R.string.favourite_set_description, stop));
            }
            prefer.setOnClickListener(v -> {
                store.setPreferred(stop);
                displayFavouriteStops();
                Toast.makeText(requireContext(), R.string.favourite_preferred_updated,
                        Toast.LENGTH_SHORT).show();
            });

            remove.setContentDescription(getString(R.string.favourite_remove_description, stop));
            remove.setOnClickListener(v -> {
                store.remove(stop);
                displayFavouriteStops();
                Toast.makeText(requireContext(), R.string.favourite_removed, Toast.LENGTH_SHORT).show();
            });
            container.addView(card);
        }
    }

    private void showAddStopDialog() {
        if (addDialog != null && addDialog.isShowing()) {
            return;
        }
        String[] options = store.getAvailableStops().toArray(new String[0]);
        if (options.length == 0) {
            Toast.makeText(requireContext(), R.string.favourite_all_saved, Toast.LENGTH_SHORT).show();
            return;
        }

        addDialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.favourite_dialog_title)
                .setItems(options, (dialog, which) -> {
                    String stop = options[which];
                    if (store.add(stop)) {
                        displayFavouriteStops();
                        Toast.makeText(requireContext(), getString(R.string.favourite_added, stop),
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        ++loadGeneration;
        main.removeCallbacksAndMessages(null);
        if (addDialog != null) {
            addDialog.dismiss();
            addDialog = null;
        }
        super.onDestroyView();
    }
}
