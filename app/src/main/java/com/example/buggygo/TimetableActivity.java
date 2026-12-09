package com.example.buggygo;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.buggygo.database.BuggyDatabase;
import com.example.buggygo.database.BuggyTrip;
import com.example.buggygo.database.CampusStops;
import com.example.buggygo.member3.BuggySchedule;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TimetableActivity extends AppCompatActivity {
    private static final String STOP = "timetableStop";
    private Spinner stopPicker, dayPicker;
    private ArrayAdapter<String> rows;
    private TextView status;
    private int requestNumber;

    public static Intent forStop(Context context, String stop) {
        return new Intent(context, TimetableActivity.class).putExtra(STOP, stop);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_timetable);
        MemberNavigation.bind(this, R.id.nav_timetable, null);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        stopPicker = findViewById(R.id.timetableStop);
        dayPicker = findViewById(R.id.timetableDay);
        status = findViewById(R.id.timetableStatus);
        ListView list = findViewById(R.id.timetableRows);
        rows = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        list.setAdapter(rows);
        list.setEmptyView(status);

        List<String> days = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            days.add(day.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        }
        setChoices(stopPicker, CampusStops.ROUTE_ORDER);
        setChoices(dayPicker, days);
        String initialStop = CampusStops.canonicalName(getIntent().getStringExtra(STOP));
        stopPicker.setSelection(Math.max(0, CampusStops.ROUTE_ORDER.indexOf(initialStop)));
        dayPicker.setSelection(LocalDate.now(BuggySchedule.CAMPUS_ZONE).getDayOfWeek().ordinal());

        AdapterView.OnItemSelectedListener changed = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadTrips();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        stopPicker.setOnItemSelectedListener(changed);
        dayPicker.setOnItemSelectedListener(changed);
    }

    private void setChoices(Spinner picker, List<String> choices) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, choices);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        picker.setAdapter(adapter);
    }

    private void loadTrips() {
        String stop = stopPicker.getSelectedItem().toString();
        String day = dayPicker.getSelectedItem().toString();
        int request = ++requestNumber;
        rows.clear();
        status.setText(R.string.tt_loading);
        BuggyDatabase database = BuggyDatabase.getInstance(this);
        database.getQueryExecutor().execute(() -> {
            List<String> results = new ArrayList<>();
            int message = R.string.tt_empty;
            try {
                database.ensureTimetable();
                for (BuggyTrip trip : database.buggyTripDao().getTripsForStopDay(stop, day)) {
                    results.add(getString(R.string.tt_trip_time, trip.tripNumber, trip.getFormattedTime()));
                }
            } catch (RuntimeException error) {
                Log.e("Timetable", "Could not read trips", error);
                message = R.string.home_load_error;
            }
            final int statusMessage = message;
            runOnUiThread(() -> {
                // A slower query must not overwrite a newer stop or day selection.
                if (isDestroyed() || isFinishing() || request != requestNumber) return;
                status.setText(statusMessage);
                rows.addAll(results);
            });
        });
    }
}
