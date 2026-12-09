package com.example.buggygo;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.example.buggygo.database.BuggyDatabase;
import com.example.buggygo.database.CampusStops;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;

/** Local favourite stops, ordered by the campus stop list. */
final class FavouriteStopStore {
    private static final String PREF_NAME = "Member4FavouriteData";
    private static final String KEY_FAVOURITES = "favouriteStops";
    private static final String KEY_PREFERRED = "preferredStop";

    private final SharedPreferences preferences;
    private final Map<String, String> catalogue = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private static final Comparator<String> ROUTE_ORDER = Comparator
            .comparingInt((String stop) -> {
                int index = CampusStops.ROUTE_ORDER.indexOf(CampusStops.canonicalName(stop));
                return index < 0 ? Integer.MAX_VALUE : index;
            }).thenComparing(String.CASE_INSENSITIVE_ORDER);

    FavouriteStopStore(Context context) {
        this(context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE));
    }

    FavouriteStopStore(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    @WorkerThread
    static List<String> readTimetableStops(BuggyDatabase database) {
        database.ensureTimetable();
        return database.buggyTripDao().getAllStops();
    }

    boolean setAvailableStops(List<String> stops) {
        catalogue.clear();
        for (String stop : stops) {
            if (stop != null && !stop.trim().isEmpty()) {
                String name = stop.trim();
                String canonical = CampusStops.canonicalName(name);
                // Prefer the current spelling if Room contains both it and a legacy alias.
                if (name.equals(canonical) || !catalogue.containsKey(canonical)) {
                    catalogue.put(canonical, name);
                }
            }
        }
        if (catalogue.isEmpty()) return false;

        // Migrate aliases only after Room is available. Keep stops missing from this timetable.
        List<String> saved = getFavourites();
        String preferred = getPreferred();
        if (!new HashSet<>(saved).equals(preferences.getStringSet(KEY_FAVOURITES, Collections.emptySet()))
                || !Objects.equals(preferred, preferences.getString(KEY_PREFERRED, null))) {
            save(saved, preferred);
        }
        return true;
    }

    private String displayName(String stop) {
        String canonical = CampusStops.canonicalName(stop);
        return catalogue.getOrDefault(canonical, canonical);
    }

    List<String> getFavourites() {
        TreeSet<String> saved = new TreeSet<>(ROUTE_ORDER);
        for (String stop : preferences.getStringSet(KEY_FAVOURITES, Collections.emptySet())) {
            if (stop != null && !stop.trim().isEmpty()) saved.add(displayName(stop));
        }
        return new ArrayList<>(saved);
    }

    List<String> getAvailableStops() {
        List<String> available = new ArrayList<>(catalogue.values());
        available.removeAll(getFavourites());
        available.sort(ROUTE_ORDER);
        return available;
    }

    @Nullable
    String getPreferred() {
        String preferred = preferences.getString(KEY_PREFERRED, null);
        if (preferred == null) return null;
        String name = displayName(preferred);
        for (String stop : getFavourites()) {
            if (stop.equalsIgnoreCase(name)) return stop;
        }
        return null;
    }

    boolean add(String stop) {
        if (stop == null) return false;
        String name = catalogue.get(CampusStops.canonicalName(stop));
        List<String> saved = getFavourites();
        if (name == null || saved.contains(name)) {
            return false;
        }
        // Validate against the old list so adding a stop cannot revive a stale preference.
        String preferred = getPreferred();
        saved.add(name);
        save(saved, preferred);
        return true;
    }

    void remove(String stop) {
        List<String> saved = getFavourites();
        if (saved.remove(displayName(stop))) {
            String preferred = getPreferred();
            save(saved, saved.contains(preferred) ? preferred : null);
        }
    }

    // An explicit choice in Home saves the favourite and its preferred flag together.
    void chooseFromHome(String stop) {
        String name = catalogue.get(CampusStops.canonicalName(stop));
        if (name == null) return;
        List<String> saved = getFavourites();
        if (!saved.contains(name)) saved.add(name);
        save(saved, name);
    }

    void setPreferred(String stop) {
        String name = displayName(stop);
        if (getFavourites().contains(name)) {
            preferences.edit().putString(KEY_PREFERRED, name).apply();
        }
    }

    private void save(List<String> saved, @Nullable String preferred) {
        SharedPreferences.Editor editor = preferences.edit()
                .putStringSet(KEY_FAVOURITES, new HashSet<>(saved));
        if (preferred == null) {
            editor.remove(KEY_PREFERRED);
        } else {
            editor.putString(KEY_PREFERRED, preferred);
        }
        editor.apply();
    }
}
