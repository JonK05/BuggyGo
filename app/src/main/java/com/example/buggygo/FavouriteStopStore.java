package com.example.buggygo;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** Local favourite stops, ordered by the campus stop list. */
final class FavouriteStopStore {
    private static final String PREF_NAME = "Member4FavouriteData";
    private static final String KEY_FAVOURITES = "favouriteStops";
    private static final String KEY_PREFERRED = "preferredStop";

    private static final List<String> STOPS = Arrays.asList(
            "Block B", "Block D", "East Gate", "Block F", "Block L", "Block N",
            "Sports Complex Car Park"
    );

    private final SharedPreferences preferences;

    FavouriteStopStore(Context context) {
        this(context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE));
    }

    FavouriteStopStore(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    List<String> getFavourites() {
        List<String> saved = new ArrayList<>(STOPS);
        saved.retainAll(preferences.getStringSet(KEY_FAVOURITES, Collections.emptySet()));
        return saved;
    }

    List<String> getAvailableStops() {
        List<String> available = new ArrayList<>(STOPS);
        available.removeAll(getFavourites());
        return available;
    }

    @Nullable
    String getPreferred() {
        String preferred = preferences.getString(KEY_PREFERRED, null);
        return getFavourites().contains(preferred) ? preferred : null;
    }

    boolean add(String stop) {
        List<String> saved = getFavourites();
        if (!STOPS.contains(stop) || saved.contains(stop)) {
            return false;
        }
        // Validate against the old list so adding a stop cannot revive a stale preference.
        String preferred = getPreferred();
        saved.add(stop);
        save(saved, preferred);
        return true;
    }

    void remove(String stop) {
        List<String> saved = getFavourites();
        if (saved.remove(stop)) {
            String preferred = getPreferred();
            save(saved, saved.contains(preferred) ? preferred : null);
        }
    }

    void setPreferred(String stop) {
        if (getFavourites().contains(stop)) {
            preferences.edit().putString(KEY_PREFERRED, stop).apply();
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
