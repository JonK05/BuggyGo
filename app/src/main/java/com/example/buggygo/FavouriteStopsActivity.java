package com.example.buggygo;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

/** Standalone host. The fragment can also be embedded in the team's shared navigation. */
public final class FavouriteStopsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favourite_stops);
        MemberNavigation.bind(this, R.id.nav_favourites, null);
    }
}
