package com.example.buggygo.member3;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.buggygo.R;
import com.example.buggygo.ReminderActivity;
import com.example.buggygo.TimetableActivity;

public final class JourneyPlannerActivity extends AppCompatActivity
        implements JourneyPlannerFragment.ReminderHost, CampusMapFragment.TimetableHost {

    @Override public void openTimetable(String stop) {
        startActivity(TimetableActivity.forStop(this, stop));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_journey_planner);

        View content = findViewById(android.R.id.content);
        content.setBackgroundColor(getColor(R.color.primary_tel));
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), content);
        bars.setAppearanceLightStatusBars(false);
        bars.setAppearanceLightNavigationBars(false);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(content);
    }

    @Override public void openReminder(BuggySchedule.Journey journey) {
        startActivity(reminderIntent(this, journey));
    }

    static Intent reminderIntent(Context context, BuggySchedule.Journey journey) {
        // The reminder is for pickup at the boarding stop, before the destination arrival.
        long pickup = journey.date.atTime(journey.boarding)
                .atZone(BuggySchedule.CAMPUS_ZONE).toInstant().toEpochMilli();
        return ReminderActivity.forTrip(context, journey.from, journey.trip, pickup);
    }
}
