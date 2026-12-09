package com.example.buggygo;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.buggygo.member3.CampusMapFragment;

/** Hosts the same campus map used in the planner, without inventing a journey. */
public final class CampusMapActivity extends AppCompatActivity implements CampusMapFragment.TimetableHost {
    @Override public void openTimetable(String stop) {
        startActivity(TimetableActivity.forStop(this, stop));
    }

    static Intent forStop(Context context, @Nullable String stop) {
        if (stop == null || stop.trim().isEmpty()) {
            stop = new FavouriteStopStore(context).getPreferred();
        }
        return new Intent(context, CampusMapActivity.class)
                .putExtra(CampusMapFragment.INITIAL_STOP, stop)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_campus_map);
        MemberNavigation.bind(this, R.id.nav_map, null);
        if (state == null) {
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.mapHost, CampusMapFragment.class, getIntent().getExtras())
                    .commit();
        }
    }
}
